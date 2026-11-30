package com.alexwebcoder.pcshop.catalog;

import com.alexwebcoder.pcshop.catalog.dto.CategoryResponse;
import com.alexwebcoder.pcshop.catalog.dto.ProductResponse;
import com.alexwebcoder.pcshop.catalog.dto.ProductSpecResponse;
import com.alexwebcoder.pcshop.common.LocalizedText;
import org.springframework.stereotype.Component;

@Component
class CatalogMapper {

    CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getSlug(),
                new LocalizedText(category.getNameDe(), category.getNameEn()),
                category.getFilterSpecKey(),
                category.getImageUrl());
    }

    ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getCategory().getSlug(),
                new LocalizedText(product.getNameDe(), product.getNameEn()),
                new LocalizedText(product.getDescriptionDe(), product.getDescriptionEn()),
                product.getManufacturer(),
                product.getPriceCents(),
                product.getImageUrl(),
                product.isAvailable(),
                product.getSpecs().stream().map(this::toResponse).toList());
    }

    private ProductSpecResponse toResponse(ProductSpec spec) {
        SpecDefinition definition = spec.getDefinition();
        return new ProductSpecResponse(
                definition.getKey(),
                new LocalizedText(definition.getLabelDe(), definition.getLabelEn()),
                spec.getValue());
    }
}
