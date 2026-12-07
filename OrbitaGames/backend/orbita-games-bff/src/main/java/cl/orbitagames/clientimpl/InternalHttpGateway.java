package cl.orbitagames.clientimpl;

import cl.orbitagames.exception.DownstreamUnavailableException;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * HTTP transport only. Does not implement business rules or parse downstream
 * domain DTOs.
 */
public final class InternalHttpGateway {

    private final RestClient client;

    public InternalHttpGateway(String serviceUrl, String internalKey) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(serviceUrl)
                .defaultHeader("X-Internal-Key", internalKey)
                .requestFactory(requestFactory)
                .build();
    }

    public ResponseEntity<String> execute(HttpMethod method, String path, Object payload, String memberSub) {
        try {
            RestClient.RequestBodySpec request = client.method(method).uri(path)
                    .accept(MediaType.APPLICATION_JSON);
            if (memberSub != null) {
                request.header("X-Member-Sub", memberSub);
            }
            if (payload != null) {
                request.contentType(MediaType.APPLICATION_JSON).body(payload);
            }
            return request.exchange((httpRequest, httpResponse) -> {
                byte[] body = httpResponse.getBody().readAllBytes();
                return ResponseEntity.status(httpResponse.getStatusCode())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body.length == 0 ? null : new String(body, StandardCharsets.UTF_8));
            });
        } catch (ResourceAccessException caughtException) {
            throw new DownstreamUnavailableException();
        }
    }
}
