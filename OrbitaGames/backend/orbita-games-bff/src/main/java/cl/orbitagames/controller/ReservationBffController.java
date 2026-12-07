package cl.orbitagames.controller;

import cl.orbitagames.client.CatalogClient;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ReservationBffController {

    private final CatalogClient catalogClient;

    @PostMapping("/api/reservations")
    public ResponseEntity<String> reserve(@AuthenticationPrincipal Jwt token,
            @RequestBody Map<String, Object> request) {
        return catalogClient.execute(HttpMethod.POST, "/internal/reservations",
                TrustedPayloadAdapter.reservation(request, token.getSubject()), null);
    }

    @PutMapping("/api/reservations/{reservationId}")
    public ResponseEntity<String> update(@AuthenticationPrincipal Jwt token,
            @PathVariable String reservationId,
            @RequestBody String json) {
        if (!reservationId.matches("[a-f0-9-]{36}")) {
            return ResponseEntity.badRequest().body("{\"code\":\"INVALID_RESERVATION\"}");
        }
        return catalogClient.execute(HttpMethod.PUT, "/internal/reservations/" + reservationId,
                json, token.getSubject());
    }

    @DeleteMapping("/api/reservations/{reservationId}")
    public ResponseEntity<String> release(@AuthenticationPrincipal Jwt token,
            @PathVariable String reservationId) {
        if (!reservationId.matches("[a-f0-9-]{36}")) {
            return ResponseEntity.badRequest().body("{\"code\":\"INVALID_RESERVATION\"}");
        }
        return catalogClient.execute(HttpMethod.DELETE, "/internal/reservations/" + reservationId,
                null, token.getSubject());
    }
}
