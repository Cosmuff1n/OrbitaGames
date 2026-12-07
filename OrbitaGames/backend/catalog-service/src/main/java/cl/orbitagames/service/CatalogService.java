package cl.orbitagames.service;

import cl.orbitagames.dto.*;
import java.util.List;

public interface CatalogService {

    List<ProductDto> products();

    ProductDto product(Long productId);

    ProductDto createProduct(ProductDto request);

    ProductDto updateProduct(Long productId, ProductDto request);

    void deleteProduct(Long productId);

    List<CategoryDto> categories();

    CategoryDto createCategory(CategoryDto request);

    CategoryDto updateCategory(Long categoryId, CategoryDto request);

    void deleteCategory(Long categoryId);

    List<PriceTierDto> priceTiers();

    PriceTierDto updateTier(String tierCode, PriceTierDto request);

    ProductDto adjustStock(Long productId, StockAdjustmentRequest request);
}
