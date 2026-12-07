package cl.orbitagames.config;

import cl.orbitagames.model.*;
import cl.orbitagames.repository.*;
import lombok.RequiredArgsConstructor;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CatalogSeedData implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PriceTierRepository priceTierRepository;

    @Value("${catalog.seed.low}")
    private int lowAmount;

    @Value("${catalog.seed.medium}")
    private int mediumAmount;

    @Value("${catalog.seed.high}")
    private int highAmount;

    @Override
    @Transactional
    public void run(String... arguments) throws Exception {
        Map<String, Integer> initialTiers = Map.of("LOW", lowAmount, "MEDIUM", mediumAmount, "HIGH", highAmount);
        for (Map.Entry<String, Integer> entry : initialTiers.entrySet()) {
            if (entry.getValue() <= 0) {
                throw new IllegalArgumentException("Los importes deben ser positivos.");
            }
            if (priceTierRepository.findByCode(entry.getKey()).isEmpty()) {
                PriceTierEntity tier = new PriceTierEntity();
                tier.setCode(entry.getKey());
                tier.setAmount(entry.getValue());
                priceTierRepository.save(tier);
            }
        }
        // La seed completa se inserta solo cuando el catalogo esta vacio.
        // En una base existente se completan las imagenes faltantes sin pisar ediciones.
        boolean initializeProducts = productRepository.count() == 0;
        Map<String, ProductEntity> existingProducts = new HashMap<>();
        if (!initializeProducts) {
            for (ProductEntity existingProduct : productRepository.findAll()) {
                existingProducts.putIfAbsent(existingProduct.getName().toLowerCase(Locale.ROOT), existingProduct);
            }
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("catalog-seed.psv").getInputStream(), StandardCharsets.UTF_8))) {
            int productNumber = 0;
            for (String row = reader.readLine(); row != null; row = reader.readLine()) {
                if (row.isBlank() || row.startsWith("#")) {
                    continue;
                }
                String[] columns = row.split("\\|", -1);
                if (columns.length != 8) {
                    throw new IllegalArgumentException("Datos iniciales incompletos.");
                }
                if (!initializeProducts) {
                    ProductEntity existingProduct = existingProducts.get(columns[0].toLowerCase(Locale.ROOT));
                    if (existingProduct == null) {
                        continue;
                    }

                    boolean changed = false;
                    if (existingProduct.getImageUrl() == null || existingProduct.getImageUrl().isBlank()) {
                        existingProduct.setImageUrl(columns[6]);
                        changed = true;
                    }
                    // Solo actualizar el texto original: respetar una descripcion editada por un admin.
                    if ("Persona 5 Royal".equals(columns[0])
                            && "RPG de aventuras urbanas por turnos.".equals(existingProduct.getDescription())) {
                        existingProduct.setDescription(columns[1]);
                        changed = true;
                    }
                    if (changed) {
                        productRepository.save(existingProduct);
                    }
                    continue;
                }
                CategoryEntity category = categoryRepository.findByNameIgnoreCase(columns[2]).orElseGet(() -> {
                    CategoryEntity created = new CategoryEntity();
                    created.setName(columns[2]);
                    return categoryRepository.save(created);
                });
                PriceTierEntity tier = priceTierRepository.findByCode(columns[3]).orElseThrow();
                ProductEntity product = new ProductEntity();
                product.setSku("OG-" + String.format("%04d", ++productNumber));
                product.setName(columns[0]);
                product.setDescription(columns[1]);
                product.setCategory(category);
                product.setPriceTier(tier);
                product.setDiscount(Integer.parseInt(columns[4]));
                product.setFeatured(Boolean.parseBoolean(columns[5]));
                product.setImageUrl(columns[6]);
                product.setAvailableStock(Integer.parseInt(columns[7]));
                productRepository.save(product);
            }
        }
    }
}
