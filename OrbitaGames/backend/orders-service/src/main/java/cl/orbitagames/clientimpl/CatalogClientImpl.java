package cl.orbitagames.clientimpl;

import cl.orbitagames.client.CatalogClient;
import cl.orbitagames.dto.*;
import cl.orbitagames.exception.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Supplier;

@Component
public class CatalogClientImpl implements CatalogClient {

    private final RestClient restClient;

    public CatalogClientImpl(@Value("${catalog.service.url}") String serviceUrl,
            @Value("${internal.orders.key}") String internalKey) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        this.restClient = RestClient.builder().baseUrl(serviceUrl)
                .defaultHeader("X-Internal-Key", internalKey)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public ClaimDto claim(ClaimRequest request) {
        return exchange(() -> restClient.post().uri("/internal/claims")
                .body(request).retrieve().body(ClaimDto.class));
    }

    @Override
    public ClaimDto operation(String operationId) {
        return exchange(() -> restClient.get().uri("/internal/claims/{operationId}", operationId)
                .retrieve().body(ClaimDto.class));
    }

    @Override
    public ClaimDto confirm(String operationId) {
        return exchange(() -> restClient.post().uri("/internal/claims/{operationId}/confirm", operationId)
                .retrieve().body(ClaimDto.class));
    }

    @Override
    public ClaimDto compensate(String operationId) {
        return exchange(() -> restClient.post().uri("/internal/claims/{operationId}/compensate", operationId)
                .retrieve().body(ClaimDto.class));
    }

    private ClaimDto exchange(Supplier<ClaimDto> operation) {
        try {
            ClaimDto result = operation.get();
            if (result == null) {
                throw new DomainException(HttpStatus.BAD_GATEWAY, "EMPTY_RESPONSE", "Catalog no respondió.");
            }
            return result;
        } catch (RestClientResponseException caughtException) {
            HttpStatus status = HttpStatus.resolve(caughtException.getStatusCode().value());
            Matcher codeMatcher = Pattern.compile("\"code\"\\s*:\\s*\"([A-Z0-9_]+)\"")
                    .matcher(caughtException.getResponseBodyAsString());
            String code = codeMatcher.find() ? codeMatcher.group(1) : "CATALOG_OPERATION_FAILED";
            String message = status == HttpStatus.CONFLICT ? "Stock o reserva no disponible."
                    : "Catalog rechazó la operación solicitada.";
            throw new DomainException(status == null ? HttpStatus.BAD_GATEWAY : status, code, message);
        } catch (ResourceAccessException caughtException) {
            throw new DomainException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOG_UNAVAILABLE", "Catalog no está disponible.");
        }
    }
}
