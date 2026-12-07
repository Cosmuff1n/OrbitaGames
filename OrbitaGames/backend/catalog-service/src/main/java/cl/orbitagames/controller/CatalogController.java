package cl.orbitagames.controller;

import cl.orbitagames.dto.*;
import cl.orbitagames.service.CatalogService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/api/products")
    public List<ProductDto> products() {
        return catalogService.products();
    }

    @GetMapping("/api/products/{productId}")
    public ProductDto product(@PathVariable Long productId) {
        return catalogService.product(productId);
    }

    @PostMapping("/api/admin/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto createProduct(@Valid @RequestBody ProductDto request) {
        return catalogService.createProduct(request);
    }

    @PutMapping("/api/admin/products/{productId}")
    public ProductDto updateProduct(@PathVariable Long productId, @Valid @RequestBody ProductDto request) {
        return catalogService.updateProduct(productId, request);
    }

    @DeleteMapping("/api/admin/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long productId) {
        catalogService.deleteProduct(productId);
    }

    @PostMapping("/api/admin/products/{productId}/stock")
    public ProductDto adjustStock(@PathVariable Long productId, @Valid @RequestBody StockAdjustmentRequest request) {
        return catalogService.adjustStock(productId, request);
    }

    @GetMapping("/api/categories")
    public List<CategoryDto> categories() {
        return catalogService.categories();
    }

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto createCategory(@Valid @RequestBody CategoryDto request) {
        return catalogService.createCategory(request);
    }

    @PutMapping("/api/admin/categories/{categoryId}")
    public CategoryDto updateCategory(@PathVariable Long categoryId, @Valid @RequestBody CategoryDto request) {
        return catalogService.updateCategory(categoryId, request);
    }

    @DeleteMapping("/api/admin/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long categoryId) {
        catalogService.deleteCategory(categoryId);
    }

    @GetMapping("/api/price-tiers")
    public List<PriceTierDto> priceTiers() {
        return catalogService.priceTiers();
    }

    @PutMapping("/api/admin/price-tiers/{tierCode}")
    public PriceTierDto updateTier(@PathVariable String tierCode, @Valid @RequestBody PriceTierDto request) {
        return catalogService.updateTier(tierCode, request);
    }
}
