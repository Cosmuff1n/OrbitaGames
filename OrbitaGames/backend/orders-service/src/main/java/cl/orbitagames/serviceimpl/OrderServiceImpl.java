package cl.orbitagames.serviceimpl;

import cl.orbitagames.client.CatalogClient;
import cl.orbitagames.dto.*;
import cl.orbitagames.dto.ClaimDto.ClaimedLine;
import cl.orbitagames.exception.DomainException;
import cl.orbitagames.model.*;
import cl.orbitagames.repository.OrderRepository;
import cl.orbitagames.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CatalogClient catalogClient;
    private final TransactionTemplate transactions;

    @Override
    public OrderDto checkout(CheckoutRequest request) {
        validateRequest(request);
        String requestHash = hash(request);
        OrderEntity order = transactions.execute(transaction -> loadOrCreate(request, requestHash));
        if (order == null) {
            throw new IllegalStateException("No se pudo guardar el pedido.");
        }
        if (finished(order.getStatus())) {
            return toDto(order);
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            return reconcile(order.getId());
        }

        Long orderId = order.getId();
        try {
            ClaimRequest claimRequest = new ClaimRequest(
                    request.idempotencyKey(),
                    request.memberSub(),
                    request.lines()
            );
            ClaimDto claimed = catalogClient.claim(claimRequest);
            if (!"PROCESSING".equals(claimed.status())) {
                return reconcile(orderId);
            }

            transactions.executeWithoutResult(transaction -> saveSnapshots(orderId, claimed));

            if (request.simulateFailure()) {
                catalogClient.compensate(request.idempotencyKey());
                transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.REJECTED));
            } else {
                ClaimDto confirmed = catalogClient.confirm(request.idempotencyKey());
                if (!"CONFIRMED".equals(confirmed.status())) {
                    return markUncertain(orderId);
                }
                transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.CONFIRMED));
            }
            return toDto(findOrder(orderId));
        } catch (DomainException caughtException) {
            // Errores definitivos de validación/stock pueden cerrar un pedido aún PENDING.
            if (findOrder(orderId).getStatus() == OrderStatus.PENDING
                    && (caughtException.getStatus() == HttpStatus.BAD_REQUEST
                    || caughtException.getStatus() == HttpStatus.NOT_FOUND
                    || caughtException.getStatus() == HttpStatus.CONFLICT
                    || caughtException.getStatus() == HttpStatus.FORBIDDEN)) {
                transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.REJECTED));
                throw caughtException;
            }
            // En PROCESSING no se asume rollback remoto ante cualquier fallo.
            return markUncertain(orderId);
        } catch (RuntimeException caughtException) {
            return markUncertain(orderId);
        }
    }

    @Override
    public List<OrderDto> mine(String memberSub) {
        requireMember(memberSub);
        return orderRepository.findAllByMemberSubOrderByCreatedAtDesc(memberSub)
                .stream().map(this::toDto).toList();
    }

    @Override
    public List<OrderDto> all() {
        return orderRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public OrderDto memberOrder(Long orderId, String memberSub) {
        requireMember(memberSub);
        OrderEntity order = findOrder(orderId);
        if (!memberSub.equals(order.getMemberSub())) {
            throw new DomainException(HttpStatus.FORBIDDEN, "NOT_ORDER_OWNER", "Este pedido pertenece a otro usuario.");
        }
        return toDto(order);
    }

    @Override
    public OrderDto adminOrder(Long orderId) {
        return toDto(findOrder(orderId));
    }

    private void validateRequest(CheckoutRequest request) {
        if (request.idempotencyKey() == null || request.idempotencyKey().length() > 40) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY", "La clave de compra es inválida.");
        }
        if (request.customer() == null || request.lines() == null || request.lines().isEmpty()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "EMPTY_CART", "El carrito está vacío.");
        }
        if (request.lines().stream().map(CheckoutRequest.OrderLine::productId).distinct().count() != request.lines().size()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "DUPLICATE_PRODUCT", "Un producto no puede repetirse en el checkout.");
        }
        boolean member = request.memberSub() != null;
        for (CheckoutRequest.OrderLine line : request.lines()) {
            if (line.productId() == null || line.quantity() < 1) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_LINE", "Producto o cantidad inválida.");
            }
            if (member != (line.reservationId() != null && !line.reservationId().isBlank())) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "RESERVATION_MISMATCH", "La reserva no corresponde al tipo de comprador.");
            }
        }
    }

    private OrderEntity loadOrCreate(CheckoutRequest request, String requestHash) {
        Optional<OrderEntity> existing = orderRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            if (!requestHash.equals(existing.get().getRequestHash())) {
                throw new DomainException(HttpStatus.CONFLICT, "IDEMPOTENCY_CONFLICT", "La clave de compra ya se utilizó con otros datos.");
            }
            return existing.get();
        }
        OrderEntity order = new OrderEntity();
        order.setIdempotencyKey(request.idempotencyKey());
        order.setRequestHash(requestHash);
        order.setMemberSub(request.memberSub());
        order.setCustomerType(request.memberSub() == null ? "CUSTOMER" : "MEMBER");
        order.setContactName(request.customer().name().trim());
        order.setContactLastName(request.customer().lastName().trim());
        order.setEmail(request.customer().email().trim());
        order.setStreet(request.customer().street().trim());
        order.setCity(request.customer().city().trim());
        order.setRegion(request.customer().region().trim());
        order.setDelivery(request.customer().delivery());
        order.setNotes(request.customer().notes());
        order.setCreatedAt(Instant.now());
        order.setSimulateFailure(request.simulateFailure());
        order.setStatus(OrderStatus.PENDING);
        return orderRepository.saveAndFlush(order);
    }

    private void saveSnapshots(Long orderId, ClaimDto claim) {
        OrderEntity order = findOrder(orderId);
        if (!order.getItems().isEmpty()) {
            return;
        }
        int total = 0;
        for (ClaimedLine claimedLine : claim.lines()) {
            int lineTotal = Math.multiplyExact(claimedLine.finalUnitPrice(), claimedLine.quantity());
            OrderItemEntity item = new OrderItemEntity();
            item.setOrder(order);
            item.setProductId(claimedLine.productId());
            item.setProductNameSnapshot(claimedLine.productName());
            item.setQuantity(claimedLine.quantity());
            item.setFinalUnitPriceSnapshot(claimedLine.finalUnitPrice());
            item.setLineTotal(lineTotal);
            order.getItems().add(item);
            total = Math.addExact(total, lineTotal);
        }
        order.setTotalAmount(total);
        order.setStatus(OrderStatus.PROCESSING);
        orderRepository.save(order);
    }

    private OrderDto markUncertain(Long orderId) {
        transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.RECONCILIATION_REQUIRED));
        return toDto(findOrder(orderId));
    }

    private OrderDto reconcile(Long orderId) {
        OrderEntity order = findOrder(orderId);
        if (finished(order.getStatus())) {
            return toDto(order);
        }
        try {
            ClaimDto claim = catalogClient.operation(order.getIdempotencyKey());
            if ("CONFIRMED".equals(claim.status())) {
                transactions.executeWithoutResult(transaction -> {
                    saveSnapshots(orderId, claim);
                    updateStatus(orderId, OrderStatus.CONFIRMED);
                });
            } else if ("RELEASED".equals(claim.status())) {
                transactions.executeWithoutResult(transaction -> updateStatus(orderId,
                        order.getSimulateFailure() ? OrderStatus.REJECTED : OrderStatus.CANCELLED));
            } else if ("PROCESSING".equals(claim.status())) {
                transactions.executeWithoutResult(transaction -> saveSnapshots(orderId, claim));
                if (order.getSimulateFailure()) {
                    catalogClient.compensate(order.getIdempotencyKey());
                    transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.REJECTED));
                } else {
                    ClaimDto confirmed = catalogClient.confirm(order.getIdempotencyKey());
                    if ("CONFIRMED".equals(confirmed.status())) {
                        transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.CONFIRMED));
                    }
                }
            }
        } catch (DomainException caughtException) {
            if ("OPERATION_NOT_FOUND".equals(caughtException.getCode())
                    && Duration.between(order.getCreatedAt(), Instant.now()).toSeconds() > 45) {
                transactions.executeWithoutResult(transaction -> updateStatus(orderId, OrderStatus.CANCELLED));
            } else {
                return markUncertain(orderId);
            }
        } catch (RuntimeException caughtException) {
            return markUncertain(orderId);
        }
        return toDto(findOrder(orderId));
    }

    @Scheduled(fixedDelayString = "${orders.reconciliation.delay-ms:15000}")
    public void reconcilePending() {
        List<OrderStatus> recoverable = List.of(OrderStatus.PENDING, OrderStatus.PROCESSING,
                OrderStatus.RECONCILIATION_REQUIRED);
        for (OrderEntity order : orderRepository.findAllByStatusIn(recoverable)) {
            try {
                reconcile(order.getId());
            } catch (RuntimeException ignoredException) {
                // Se conserva el estado para la próxima ejecución; nunca duplicar una compra.
            }
        }
    }

    private void updateStatus(Long orderId, OrderStatus status) {
        OrderEntity order = findOrder(orderId);
        order.setStatus(status);
        orderRepository.save(order);
    }

    private boolean finished(OrderStatus status) {
        return status == OrderStatus.CONFIRMED || status == OrderStatus.REJECTED || status == OrderStatus.CANCELLED;
    }

    private OrderEntity findOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(()
                -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Pedido inexistente."));
    }

    private void requireMember(String memberSub) {
        if (memberSub == null || memberSub.isBlank()) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "MEMBER_REQUIRED", "Se requiere una sesión de miembro.");
        }
    }

    private OrderDto toDto(OrderEntity order) {
        String status = switch (order.getStatus()) {
            case CONFIRMED ->
                "pagado";
            case REJECTED, CANCELLED ->
                "rechazado";
            default ->
                "pendiente";
        };
        ContactDto customer = new ContactDto(order.getContactName(), order.getContactLastName(),
                order.getEmail(), order.getStreet(), order.getCity(), order.getRegion(),
                order.getDelivery(), order.getNotes());
        List<OrderDto.OrderLine> items = order.getItems().stream()
                .map(item -> new OrderDto.OrderLine(item.getProductId(), item.getProductNameSnapshot(),
                        item.getQuantity(), item.getFinalUnitPriceSnapshot(), item.getLineTotal()))
                .toList();
        String message = status.equals("pendiente")
                ? "Verificando la compra. Reintenta con la misma clave, nunca con una nueva."
                : "Resultado de compra simulada.";
        return new OrderDto(order.getId(), "OG-" + String.format("%06d", order.getId()),
                status, order.getStatus().name(), order.getCreatedAt(), customer,
                items, order.getTotalAmount(), message);
    }

    private String hash(CheckoutRequest request) {
        String canonical = request.memberSub() + "|" + request.customer() + "|"
                + request.lines() + "|" + request.simulateFailure();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException caughtException) {
            throw new IllegalStateException(caughtException);
        }
    }
}
