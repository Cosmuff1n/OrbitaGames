package cl.orbitagames.clientimpl;

import cl.orbitagames.client.CatalogClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class CatalogClientImpl implements CatalogClient {

    private final InternalHttpGateway gateway;

    public CatalogClientImpl(@Value("${catalog.service.url}") String baseUrl,
            @Value("${internal.catalog.key}") String internalKey) {
        this.gateway = new InternalHttpGateway(baseUrl, internalKey);
    }

    @Override
    public ResponseEntity<String> execute(HttpMethod method, String path, Object payload, String memberSub) {
        return gateway.execute(method, path, payload, memberSub);
    }
}
