package cl.orbitagames.serviceimpl;

import cl.orbitagames.dto.*;
import cl.orbitagames.exception.DomainException;
import cl.orbitagames.model.*;
import cl.orbitagames.repository.*;
import cl.orbitagames.service.CatalogService;
import lombok.RequiredArgsConstructor;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PriceTierRepository priceTierRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductDto> products() {
        return productRepository.findAll().stream()
                .filter(product -> Boolean.TRUE.equals(product.getActive()))
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto product(Long productId) {
        return toDto(findProduct(productId));
    }

    @Override
    @Transactional
    public ProductDto createProduct(ProductDto request) {
        requireNoServerControlledProductFieldsOnCreate(request);
        ProductEntity product = new ProductEntity();
        updateFields(product, request);
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductDto updateProduct(Long productId, ProductDto request) {
        requireMatchingProductId(productId, request);
        ProductEntity product = findProduct(productId);
        updateFields(product, request);
        return toDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long productId) {
        ProductEntity product = findProduct(productId);
        product.setActive(false); // Baja lógica: mantiene íntegro el historial comercial.
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto> categories() {
        return categoryRepository.findAll().stream()
                .map(category -> new CategoryDto(category.getId(), category.getName()))
                .toList();
    }

    @Override
    @Transactional
    public CategoryDto createCategory(CategoryDto request) {
        requireNoIncomingCategoryId(request);
        validateCategory(request.name(), null);
        CategoryEntity category = new CategoryEntity();
        category.setName(request.name().trim());
        CategoryEntity saved = categoryRepository.save(category);
        return new CategoryDto(saved.getId(), saved.getName());
    }

    @Override
    @Transactional
    public CategoryDto updateCategory(Long categoryId, CategoryDto request) {
        requireNoIncomingCategoryId(request);
        CategoryEntity category = findCategory(categoryId);
        validateCategory(request.name(), categoryId);
        category.setName(request.name().trim());
        return new CategoryDto(category.getId(), categoryRepository.save(category).getName());
    }

    @Override
    @Transactional
    public void deleteCategory(Long categoryId) {
        CategoryEntity category = findCategory(categoryId);
        if (productRepository.countByCategoryId(categoryId) > 0) {
            throw conflict("CATEGORY_IN_USE", "La categoría tiene videojuegos asociados.");
        }
        categoryRepository.delete(category);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PriceTierDto> priceTiers() {
        return priceTierRepository.findAll().stream()
                .map(tier -> new PriceTierDto(tier.getCode(), tier.getAmount()))
                .toList();
    }

    @Override
    @Transactional
    public PriceTierDto updateTier(String tierCode, PriceTierDto request) {
        if (request.code() != null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "SERVER_CONTROLLED_FIELD",
                    "El código de nivel se determina mediante la ruta.");
        }
        PriceTierEntity tier = priceTierRepository.findByCode(tierCode.toUpperCase(Locale.ROOT))
                .orElseThrow(() -> missing("TIER_NOT_FOUND", "Nivel inexistente."));
        tier.setAmount(request.amount());
        priceTierRepository.save(tier);
        return new PriceTierDto(tier.getCode(), tier.getAmount());
    }

    @Override
    @Transactional
    public ProductDto adjustStock(Long productId, StockAdjustmentRequest request) {
        if (request.delta() == 0) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_ADJUSTMENT", "El ajuste no puede ser cero.");
        }
        ProductEntity product = findProduct(productId);
        if (productRepository.adjustStock(productId, request.delta()) != 1) {
            throw conflict("INSUFFICIENT_STOCK", "El ajuste deja un stock negativo.");
        }
        return toDto(findProduct(productId));
    }

    private ProductEntity findProduct(Long productId) {
        return productRepository.findById(productId)
                .filter(product -> Boolean.TRUE.equals(product.getActive()))
                .orElseThrow(() -> missing("PRODUCT_NOT_FOUND", "Videojuego inexistente."));
    }

    private CategoryEntity findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> missing("CATEGORY_NOT_FOUND", "Categoría inexistente."));
    }

    private void requireNoServerControlledProductFieldsOnCreate(ProductDto request) {
        if (request.id() != null || request.price() != null || request.stock() != null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "SERVER_CONTROLLED_FIELD",
                    "id, price y stock no pueden definirse al crear un producto.");
        }
    }

    private void requireMatchingProductId(Long productId, ProductDto request) {
        if (request.id() != null && !request.id().equals(productId)) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "PRODUCT_ID_MISMATCH",
                    "El ID de producto no coincide con la ruta.");
        }
        // price y stock pueden venir de una lectura previa de React.
        // Nunca se asignan a la entidad en updateFields(): son datos del servidor.
    }

    private void requireNoIncomingCategoryId(CategoryDto request) {
        if (request.id() != null) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "SERVER_CONTROLLED_FIELD",
                    "El identificador de categoría se determina en el servidor o la ruta.");
        }
    }

    private void updateFields(ProductEntity product, ProductDto request) {
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (!sku.matches("[A-Z0-9_-]{3,80}")) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_SKU", "El SKU admite letras, números, guiones y guion bajo.");
        }
        productRepository.findBySkuIgnoreCase(sku).ifPresent(existing -> {
            if (!existing.getId().equals(product.getId())) {
                throw conflict("DUPLICATE_SKU", "El SKU ya está registrado.");
            }
        });
        CategoryEntity category = categoryRepository.findByNameIgnoreCase(request.category().trim())
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY", "Categoría desconocida."));
        PriceTierEntity tier = priceTierRepository.findByCode(request.priceTier().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "INVALID_PRICE_TIER", "Nivel inexistente."));
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setCategory(category);
        product.setPriceTier(tier);
        product.setDiscount(request.discount());
        product.setFeatured(request.featured());
        String imageUrl = request.imageUrl();
        if (imageUrl == null || imageUrl.isBlank()) {
            imageUrl = "/images/products/placeholder.svg";
        }
        imageUrl = imageUrl.trim();
        if (!imageUrl.matches("/images/products/[A-Za-z0-9_-]+\\.(?:svg|png|jpe?g|webp)")) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_PRODUCT_IMAGE",
                    "La imagen debe ser una ruta local /images/products/archivo.jpg, .png, .webp o .svg.");
        }
        product.setImageUrl(imageUrl);
    }

    private void validateCategory(String name, Long excludedId) {
        categoryRepository.findByNameIgnoreCase(name.trim()).ifPresent(category -> {
            if (!category.getId().equals(excludedId)) {
                throw conflict("DUPLICATE_CATEGORY", "Categoría duplicada.");
            }
        });
    }

    private ProductDto toDto(ProductEntity product) {
        return new ProductDto(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory().getName(),
                product.getPriceTier().getCode(),
                product.getPriceTier().getAmount(),
                product.getAvailableStock(),
                product.getDiscount(),
                product.getFeatured(),
                product.getImageUrl()
        );
    }

    private DomainException missing(String code, String message) {
        return new DomainException(HttpStatus.NOT_FOUND, code, message);
    }

    private DomainException conflict(String code, String message) {
        return new DomainException(HttpStatus.CONFLICT, code, message);
    }
}
