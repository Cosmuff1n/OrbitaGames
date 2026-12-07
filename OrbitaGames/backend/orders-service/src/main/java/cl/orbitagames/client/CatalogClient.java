package cl.orbitagames.client;

import cl.orbitagames.dto.*;

public interface CatalogClient {

    ClaimDto claim(ClaimRequest request);

    ClaimDto operation(String operationId);

    ClaimDto confirm(String operationId);

    ClaimDto compensate(String operationId);
}
