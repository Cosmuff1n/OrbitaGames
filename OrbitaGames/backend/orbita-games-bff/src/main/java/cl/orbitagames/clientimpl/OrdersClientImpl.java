package cl.orbitagames.clientimpl;

import cl.orbitagames.client.OrdersClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class OrdersClientImpl implements OrdersClient {

    private final InternalHttpGateway gateway;

    public OrdersClientImpl(@Value("${orders.service.url}") String baseUrl,
            @Value("${internal.orders.key}") String internalKey) {
        this.gateway = new InternalHttpGateway(baseUrl, internalKey);
    }

    @Override
    public ResponseEntity<String> execute(HttpMethod method, String path, Object payload, String memberSub) {
        return gateway.execute(method, path, payload, memberSub);
    }
}
