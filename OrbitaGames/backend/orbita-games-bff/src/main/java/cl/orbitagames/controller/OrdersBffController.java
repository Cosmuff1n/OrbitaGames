package cl.orbitagames.controller;

import cl.orbitagames.client.OrdersClient;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class OrdersBffController {

    private final OrdersClient client;

    @PostMapping("/api/orders/guest")
    public ResponseEntity<String> guest(@RequestBody Map<String, Object> request) {
        return client.execute(HttpMethod.POST, "/internal/orders",
                TrustedPayloadAdapter.checkout(request, null), null);
    }

    @PostMapping("/api/orders")
    public ResponseEntity<String> member(@AuthenticationPrincipal Jwt token,
            @RequestBody Map<String, Object> request) {
        return client.execute(HttpMethod.POST, "/internal/orders",
                TrustedPayloadAdapter.checkout(request, token.getSubject()), null);
    }

    @GetMapping("/api/orders/mine")
    public ResponseEntity<String> mine(@AuthenticationPrincipal Jwt token) {
        return client.execute(HttpMethod.GET, "/internal/orders/mine", null, token.getSubject());
    }

    @GetMapping("/api/orders/{orderId}")
    public ResponseEntity<String> one(@AuthenticationPrincipal Jwt token, @PathVariable Long orderId) {
        return client.execute(HttpMethod.GET, "/internal/orders/mine/" + orderId, null, token.getSubject());
    }

    @GetMapping("/api/admin/orders")
    public ResponseEntity<String> admin() {
        return client.execute(HttpMethod.GET, "/internal/orders/admin", null, null);
    }

    @GetMapping("/api/admin/orders/{orderId}")
    public ResponseEntity<String> adminOne(@PathVariable Long orderId) {
        return client.execute(HttpMethod.GET, "/internal/orders/admin/" + orderId, null, null);
    }
}
