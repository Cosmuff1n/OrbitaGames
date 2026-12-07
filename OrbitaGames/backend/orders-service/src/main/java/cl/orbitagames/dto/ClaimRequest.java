package cl.orbitagames.dto;

import cl.orbitagames.dto.CheckoutRequest.OrderLine;
import java.util.List;

public record ClaimRequest(

        String operationId,

        String memberSub,

        List<OrderLine> lines

) {}
