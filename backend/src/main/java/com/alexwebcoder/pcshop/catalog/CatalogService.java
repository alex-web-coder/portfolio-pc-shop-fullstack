package com.alexwebcoder.pcshop.catalog;

import java.util.Collection;
import java.util.List;

import com.alexwebcoder.pcshop.catalog.dto.CategoryResponse;
import com.alexwebcoder.pcshop.catalog.dto.ProductResponse;
import com.alexwebcoder.pcshop.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CatalogMapper mapper;

    CatalogService(CategoryRepository categoryRepository, ProductRepository productRepository, CatalogMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.mapper = mapper;
    }

    public List<CategoryResponse> findCategories() {
        return categoryRepository.findAllByOrderBySortOrderAsc().stream().map(mapper::toResponse).toList();
    }

    /** All products, or only those of one category. An unknown slug yields an empty list, not an error. */
    public List<ProductResponse> findProducts(String categorySlug) {
        // An empty slug means "no filter", exactly like the mock API the frontend was built against.
        List<Product> products = StringUtils.hasLength(categorySlug)
                ? productRepository.findByCategorySlugOrderBySortOrderAsc(categorySlug)
                : productRepository.findAllByOrderBySortOrderAsc();
        return products.stream().map(mapper::toResponse).toList();
    }

    /** The products with these ids; ids that don't exist are simply missing from the result. */
    public List<ProductResponse> findProductsByIds(Collection<String> ids) {
        return productRepository.findAllById(ids).stream().map(mapper::toResponse).toList();
    }

    public ProductResponse findProduct(String id) {
        return productRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Product " + id + " does not exist."));
    }
}
