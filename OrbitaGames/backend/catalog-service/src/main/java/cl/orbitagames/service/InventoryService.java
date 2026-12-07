package cl.orbitagames.service;

import cl.orbitagames.dto.*;

public interface InventoryService {

    ReservationDto reserve(ReservationRequest request);

    ReservationDto updateReservation(String reservationId, String memberSub, int quantity);

    void release(String reservationId, String memberSub);

    ClaimDto claim(ClaimRequest request);

    ClaimDto operation(String operationId);

    ClaimDto confirm(String operationId);

    ClaimDto compensate(String operationId);

    int expireOverdueReservations();
}
