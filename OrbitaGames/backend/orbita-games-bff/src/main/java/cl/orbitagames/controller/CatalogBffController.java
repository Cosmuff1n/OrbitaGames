package cl.orbitagames.controller;

import cl.orbitagames.client.CatalogClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Locale;

@RestController
@RequiredArgsConstructor
public class CatalogBffController {

    private final CatalogClient client;

    @GetMapping("/api/products")
    public ResponseEntity<String> products() {
        return client.execute(HttpMethod.GET, "/api/products", null, null);
    }

    @GetMapping("/api/products/{productId}")
    public ResponseEntity<String> product(@PathVariable Long productId) {
        return client.execute(HttpMethod.GET, "/api/products/" + productId, null, null);
    }

    @PostMapping("/api/admin/products")
    public ResponseEntity<String> createProduct(@RequestBody String json) {
        return client.execute(HttpMethod.POST, "/api/admin/products", json, null);
    }

    @PutMapping("/api/admin/products/{productId}")
    public ResponseEntity<String> updateProduct(@PathVariable Long productId, @RequestBody String json) {
        return client.execute(HttpMethod.PUT, "/api/admin/products/" + productId, json, null);
    }

    @DeleteMapping("/api/admin/products/{productId}")
    public ResponseEntity<String> deleteProduct(@PathVariable Long productId) {
        return client.execute(HttpMethod.DELETE, "/api/admin/products/" + productId, null, null);
    }

    @PostMapping("/api/admin/products/{productId}/stock")
    public ResponseEntity<String> adjustStock(@PathVariable Long productId, @RequestBody String json) {
        return client.execute(HttpMethod.POST, "/api/admin/products/" + productId + "/stock", json, null);
    }

    @GetMapping("/api/categories")
    public ResponseEntity<String> categories() {
        return client.execute(HttpMethod.GET, "/api/categories", null, null);
    }

    @PostMapping("/api/admin/categories")
    public ResponseEntity<String> createCategory(@RequestBody String json) {
        return client.execute(HttpMethod.POST, "/api/admin/categories", json, null);
    }

    @PutMapping("/api/admin/categories/{categoryId}")
    public ResponseEntity<String> updateCategory(@PathVariable Long categoryId, @RequestBody String json) {
        return client.execute(HttpMethod.PUT, "/api/admin/categories/" + categoryId, json, null);
    }

    @DeleteMapping("/api/admin/categories/{categoryId}")
    public ResponseEntity<String> deleteCategory(@PathVariable Long categoryId) {
        return client.execute(HttpMethod.DELETE, "/api/admin/categories/" + categoryId, null, null);
    }

    @GetMapping("/api/price-tiers")
    public ResponseEntity<String> tiers() {
        return client.execute(HttpMethod.GET, "/api/price-tiers", null, null);
    }

    @PutMapping("/api/admin/price-tiers/{tierCode}")
    public ResponseEntity<String> tier(@PathVariable String tierCode, @RequestBody String json) {
        String safeCode = tierCode.toUpperCase(Locale.ROOT);
        if (!safeCode.matches("LOW|MEDIUM|HIGH")) {
            return ResponseEntity.badRequest().body("{\"code\":\"INVALID_TIER\"}");
        }
        return client.execute(HttpMethod.PUT, "/api/admin/price-tiers/" + safeCode, json, null);
    }
}
