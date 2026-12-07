package cl.orbitagames.controller;

import cl.orbitagames.client.UsersClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class UsersBffController {

    private final UsersClient client;

    @GetMapping("/api/profile/me")
    public ResponseEntity<String> profile(@AuthenticationPrincipal Jwt token) {
        return client.execute(HttpMethod.GET, "/internal/users/me", null, token.getSubject());
    }

    @PutMapping("/api/profile/me")
    public ResponseEntity<String> updateProfile(@AuthenticationPrincipal Jwt token, @RequestBody String json) {
        return client.execute(HttpMethod.PUT, "/internal/users/me", json, token.getSubject());
    }

    @GetMapping("/api/admin/users")
    public ResponseEntity<String> all() {
        return client.execute(HttpMethod.GET, "/internal/users/admin", null, null);
    }

    @PostMapping("/api/admin/users")
    public ResponseEntity<String> create(@RequestBody String json) {
        return client.execute(HttpMethod.POST, "/internal/users/admin", json, null);
    }

    @PutMapping("/api/admin/users/{profileId}")
    public ResponseEntity<String> update(@PathVariable Long profileId, @RequestBody String json) {
        return client.execute(HttpMethod.PUT, "/internal/users/admin/" + profileId, json, null);
    }

    @DeleteMapping("/api/admin/users/{profileId}")
    public ResponseEntity<String> delete(@PathVariable Long profileId) {
        return client.execute(HttpMethod.DELETE, "/internal/users/admin/" + profileId, null, null);
    }
}
