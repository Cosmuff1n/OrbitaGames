package cl.orbitagames.serviceimpl;

import cl.orbitagames.dto.*;
import cl.orbitagames.dto.ClaimRequest.ClaimLine;
import cl.orbitagames.dto.ClaimDto.ClaimedLine;
import cl.orbitagames.exception.DomainException;
import cl.orbitagames.model.*;
import cl.orbitagames.repository.*;
import cl.orbitagames.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final ProductRepository productRepository;
    private final StockReservationRepository reservationRepository;
    private final InventoryOperationRepository operationRepository;

    @Value("${inventory.reservation.duration-seconds:30}")
    private int reservationDurationSeconds;

    @Override
    @Transactional
    public ReservationDto reserve(ReservationRequest request) {
        expireOverdueReservations();
        ProductEntity product = findProduct(request.productId());
        if (request.memberSub().isBlank()) {
            throw badRequest("MEMBER_REQUIRED", "Identidad de miembro requerida.");
        }
        reserveQuantity(product.getId(), request.quantity());

        StockReservationEntity reservation = new StockReservationEntity();
        reservation.setId(UUID.randomUUID().toString());
        reservation.setProduct(product);
        reservation.setQuantity(request.quantity());
        reservation.setMemberSub(request.memberSub());
        reservation.setStatus(ReservationStatus.ACTIVE);
        reservation.setCreatedAt(Instant.now());
        reservation.setExpiresAt(Instant.now().plusSeconds(reservationDurationSeconds));
        reservationRepository.save(reservation);
        return toReservationDto(reservation);
    }

    @Override
    @Transactional
    public ReservationDto updateReservation(String reservationId, String memberSub, int quantity) {
        StockReservationEntity reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> notFound("RESERVATION_NOT_FOUND", "Reserva inexistente."));
        if (!Objects.equals(reservation.getMemberSub(), memberSub)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_RESERVATION_OWNER", "Reserva de otro miembro.");
        }
        if (reservation.getStatus() != ReservationStatus.ACTIVE || !reservation.getExpiresAt().isAfter(Instant.now())) {
            throw conflict("RESERVATION_EXPIRED", "No es posible ajustar una reserva vencida o en proceso.");
        }
        if (quantity < 1) {
            throw badRequest("INVALID_QUANTITY", "La cantidad debe ser positiva.");
        }
        int difference = quantity - reservation.getQuantity();
        if (difference > 0) {
            reserveQuantity(reservation.getProduct().getId(), difference);
        } else if (difference < 0) {
            if (productRepository.restoreStock(reservation.getProduct().getId(), -difference) != 1) {
                throw conflict("RESTORE_FAILED", "No pudo actualizarse el inventario.");
            }
        }
        reservation.setQuantity(quantity);
        reservationRepository.save(reservation);
        return toReservationDto(reservation);
    }

    @Override
    @Transactional
    public void release(String reservationId, String memberSub) {
        StockReservationEntity reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> notFound("RESERVATION_NOT_FOUND", "Reserva inexistente."));
        if (!Objects.equals(reservation.getMemberSub(), memberSub)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_RESERVATION_OWNER", "Reserva de otro miembro.");
        }
        if (reservation.getStatus() == ReservationStatus.RELEASED || reservation.getStatus() == ReservationStatus.EXPIRED) {
            return;
        }
        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            throw conflict("RESERVATION_IN_PROCESS", "No puede liberarse una reserva en confirmación o ya vendida.");
        }
        reservation.setStatus(ReservationStatus.RELEASED);
        reservationRepository.save(reservation);
        restoreQuantity(reservation);
    }

    @Override
    @Transactional
    public ClaimDto claim(ClaimRequest request) {
        if (request.lines() == null || request.lines().isEmpty() || request.operationId() == null
                || request.operationId().isBlank() || request.operationId().length() > 40) {
            throw badRequest("INVALID_CLAIM", "La operación debe indicar su identificador y líneas.");
        }
        if (request.lines().stream().map(ClaimLine::productId).distinct().count() != request.lines().size()) {
            throw badRequest("DUPLICATE_PRODUCT", "El producto aparece repetido en la operación.");
        }
        if (request.memberSub() != null && request.memberSub().isBlank()) {
            throw badRequest("INVALID_MEMBER", "Identidad de miembro inválida.");
        }
        String requestHash = hash(request);
        Optional<InventoryOperationEntity> previous = operationRepository.findById(request.operationId());
        if (previous.isPresent()) {
            if (!previous.get().getRequestHash().equals(requestHash)) {
                throw conflict("IDEMPOTENCY_CONFLICT", "La misma operación contiene líneas diferentes.");
            }
            return toClaimDto(previous.get());
        }

        expireOverdueReservations();
        InventoryOperationEntity operation = new InventoryOperationEntity();
        operation.setId(request.operationId());
        operation.setRequestHash(requestHash);
        operation.setStatus("PROCESSING");
        operation.setCreatedAt(Instant.now());
        operationRepository.saveAndFlush(operation);

        for (ClaimLine line : request.lines()) {
            if (line.productId() == null || line.quantity() <= 0) {
                throw badRequest("INVALID_LINE", "La cantidad de compra es inválida.");
            }
            ProductEntity product = findProduct(line.productId());
            StockReservationEntity reservation;
            if (request.memberSub() == null) {
                if (line.reservationId() != null) {
                    throw badRequest("GUEST_RESERVATION_FORBIDDEN", "Un invitado no puede confirmar reservas.");
                }
                reserveQuantity(product.getId(), line.quantity());
                reservation = new StockReservationEntity();
                reservation.setId(UUID.randomUUID().toString());
                reservation.setProduct(product);
                reservation.setQuantity(line.quantity());
                reservation.setCreatedAt(Instant.now());
                reservation.setExpiresAt(Instant.now());
            } else {
                if (line.reservationId() == null) {
                    throw conflict("RESERVATION_REQUIRED", "El miembro debe reservar antes del checkout.");
                }
                reservation = reservationRepository.findById(line.reservationId())
                        .orElseThrow(() -> conflict("RESERVATION_NOT_FOUND", "Reserva no encontrada."));
                if (!Objects.equals(reservation.getMemberSub(), request.memberSub())
                        || !reservation.getProduct().getId().equals(product.getId())
                        || reservation.getQuantity() != line.quantity()) {
                    throw conflict("RESERVATION_MISMATCH", "La reserva no corresponde a este carrito.");
                }
                if (reservation.getStatus() != ReservationStatus.ACTIVE || !reservation.getExpiresAt().isAfter(Instant.now())) {
                    throw conflict("RESERVATION_EXPIRED", "La reserva ya no está vigente.");
                }
            }
            reservation.setOperationId(operation.getId());
            reservation.setStatus(ReservationStatus.PROCESSING);
            reservation.setProductNameSnapshot(product.getName());
            reservation.setFinalUnitPriceSnapshot(discountedPrice(product));
            reservationRepository.save(reservation);
        }
        return toClaimDto(operation);
    }

    @Override
    @Transactional(readOnly = true)
    public ClaimDto operation(String operationId) {
        return toClaimDto(findOperation(operationId));
    }

    @Override
    @Transactional
    public ClaimDto confirm(String operationId) {
        InventoryOperationEntity operation = findOperation(operationId);
        if (operation.getStatus().equals("CONFIRMED")) {
            return toClaimDto(operation);
        }
        if (!operation.getStatus().equals("PROCESSING")) {
            throw conflict("OPERATION_ALREADY_CLOSED", "No se puede confirmar esta operación.");
        }
        for (StockReservationEntity reservation : operationLines(operationId)) {
            if (reservation.getStatus() != ReservationStatus.PROCESSING) {
                throw conflict("INVALID_RESERVATION_STATE", "El inventario cambió durante la compra.");
            }
            reservation.setStatus(ReservationStatus.CONFIRMED);
            reservationRepository.save(reservation);
        }
        operation.setStatus("CONFIRMED");
        operationRepository.save(operation);
        return toClaimDto(operation);
    }

    @Override
    @Transactional
    public ClaimDto compensate(String operationId) {
        InventoryOperationEntity operation = findOperation(operationId);
        if (operation.getStatus().equals("RELEASED")) {
            return toClaimDto(operation);
        }
        if (operation.getStatus().equals("CONFIRMED")) {
            throw conflict("ALREADY_SOLD", "No se libera una venta ya confirmada sin un proceso de devolución.");
        }
        if (!operation.getStatus().equals("PROCESSING")) {
            throw conflict("INVALID_OPERATION_STATE", "La operación no puede compensarse.");
        }
        for (StockReservationEntity reservation : operationLines(operationId)) {
            if (reservation.getStatus() != ReservationStatus.PROCESSING) {
                throw conflict("INVALID_RESERVATION_STATE", "El inventario cambió durante la compensación.");
            }
            reservation.setStatus(ReservationStatus.RELEASED);
            reservationRepository.save(reservation);
            restoreQuantity(reservation);
        }
        operation.setStatus("RELEASED");
        operationRepository.save(operation);
        return toClaimDto(operation);
    }

    @Override
    @Transactional
    @Scheduled(fixedDelayString = "${inventory.expiration.delay-ms:5000}")
    public int expireOverdueReservations() {
        List<StockReservationEntity> expired = reservationRepository.findAllByStatusAndExpiresAtBefore(
                ReservationStatus.ACTIVE, Instant.now());
        for (StockReservationEntity reservation : expired) {
            if (reservation.getStatus() == ReservationStatus.ACTIVE) {
                reservation.setStatus(ReservationStatus.EXPIRED);
                reservationRepository.save(reservation);
                restoreQuantity(reservation);
            }
        }
        return expired.size();
    }

    private ProductEntity findProduct(Long productId) {
        return productRepository.findById(productId)
                .filter(product -> Boolean.TRUE.equals(product.getActive()))
                .orElseThrow(() -> notFound("PRODUCT_NOT_FOUND", "Producto inexistente."));
    }

    private InventoryOperationEntity findOperation(String operationId) {
        return operationRepository.findById(operationId)
                .orElseThrow(() -> notFound("OPERATION_NOT_FOUND", "Operación no encontrada."));
    }

    private void reserveQuantity(Long productId, int quantity) {
        if (quantity <= 0 || productRepository.reserveStock(productId, quantity) != 1) {
            throw conflict("STOCK_UNAVAILABLE", "Stock insuficiente para esta operación.");
        }
    }

    private void restoreQuantity(StockReservationEntity reservation) {
        if (productRepository.restoreStock(reservation.getProduct().getId(), reservation.getQuantity()) != 1) {
            throw conflict("RESTORE_FAILED", "No se pudo restaurar el inventario.");
        }
    }

    private int discountedPrice(ProductEntity product) {
        int basePrice = product.getPriceTier().getAmount();
        long adjusted = Math.multiplyExact((long) basePrice, 100 - product.getDiscount());
        return Math.toIntExact((adjusted + 50) / 100);
    }

    private List<StockReservationEntity> operationLines(String operationId) {
        List<StockReservationEntity> lines = reservationRepository.findAllByOperationIdOrderByIdAsc(operationId);
        if (lines.isEmpty()) {
            throw conflict("INCOMPLETE_OPERATION", "No hay líneas asociadas a la compra.");
        }
        return lines;
    }

    private ClaimDto toClaimDto(InventoryOperationEntity operation) {
        List<ClaimedLine> lines = operationLines(operation.getId()).stream()
                .map(reservation -> new ClaimedLine(
                        reservation.getProduct().getId(),
                        reservation.getProductNameSnapshot(),
                        reservation.getQuantity(),
                        reservation.getFinalUnitPriceSnapshot()))
                .toList();
        return new ClaimDto(operation.getId(), operation.getStatus(), lines);
    }

    private ReservationDto toReservationDto(StockReservationEntity reservation) {
        return new ReservationDto(reservation.getId(), reservation.getProduct().getId(),
                reservation.getQuantity(), reservation.getStatus().name(), reservation.getExpiresAt());
    }

    private String hash(ClaimRequest request) {
        StringBuilder canonical = new StringBuilder(String.valueOf(request.memberSub())).append('|');
        request.lines().stream().sorted(Comparator.comparing(ClaimLine::productId)).forEach(line
                -> canonical.append(line.productId()).append(':').append(line.quantity())
                        .append(':').append(line.reservationId()).append(';'));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException caughtException) {
            throw new IllegalStateException(caughtException);
        }
    }

    private DomainException notFound(String code, String message) {
        return new DomainException(HttpStatus.NOT_FOUND, code, message);
    }

    private DomainException conflict(String code, String message) {
        return new DomainException(HttpStatus.CONFLICT, code, message);
    }

    private DomainException badRequest(String code, String message) {
        return new DomainException(HttpStatus.BAD_REQUEST, code, message);
    }
}
