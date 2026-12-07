package cl.orbitagames.controller;

import cl.orbitagames.dto.*;
import cl.orbitagames.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal")
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto reserve(@Valid @RequestBody ReservationRequest request) {
        return inventoryService.reserve(request);
    }

    @PutMapping("/reservations/{reservationId}")
    public ReservationDto update(@PathVariable String reservationId,
            @RequestHeader("X-Member-Sub") String memberSub,
            @Valid @RequestBody ReservationQuantityRequest request) {
        return inventoryService.updateReservation(reservationId, memberSub, request.quantity());
    }

    @DeleteMapping("/reservations/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable String reservationId, @RequestHeader("X-Member-Sub") String memberSub) {
        inventoryService.release(reservationId, memberSub);
    }

    @PostMapping("/claims")
    public ClaimDto claim(@Valid @RequestBody ClaimRequest request) {
        return inventoryService.claim(request);
    }

    @GetMapping("/claims/{operationId}")
    public ClaimDto operation(@PathVariable String operationId) {
        return inventoryService.operation(operationId);
    }

    @PostMapping("/claims/{operationId}/confirm")
    public ClaimDto confirm(@PathVariable String operationId) {
        return inventoryService.confirm(operationId);
    }

    @PostMapping("/claims/{operationId}/compensate")
    public ClaimDto compensate(@PathVariable String operationId) {
        return inventoryService.compensate(operationId);
    }
}
