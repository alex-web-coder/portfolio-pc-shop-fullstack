package com.alexwebcoder.pcshop.catalog;

import java.util.List;

import com.alexwebcoder.pcshop.catalog.dto.CategoryResponse;
import com.alexwebcoder.pcshop.catalog.dto.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Catalog", description = "Read-only access to categories and products.")
class CatalogController {

    private final CatalogService catalogService;

    CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    @Operation(
            summary = "List all categories",
            description = "Returns every category of the shop, in display order.")
    @ApiResponse(responseCode = "200", description = "All categories, in display order.")
    @ApiResponse(responseCode = "500", description = "Unexpected server error. The body contains no details.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    List<CategoryResponse> categories() {
        return catalogService.findCategories();
    }

    @GetMapping("/products")
    @Operation(
            summary = "List products",
            description = "Returns all products in display order, or only the products of one category "
                    + "when categorySlug is given. An unknown slug returns an empty list, not an error.")
    @ApiResponse(responseCode = "200", description = "The matching products, in display order. May be empty.")
    @ApiResponse(responseCode = "500", description = "Unexpected server error. The body contains no details.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    List<ProductResponse> products(
            @Parameter(description = "Only return the products of this category", example = "coolers")
            @RequestParam(required = false) String categorySlug) {
        return catalogService.findProducts(categorySlug);
    }

    @GetMapping("/products/{id}")
    @Operation(
            summary = "Get one product",
            description = "Returns a single product with all its specs.")
    @ApiResponse(responseCode = "200", description = "The product.")
    @ApiResponse(responseCode = "404", description = "No product with this id exists.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "Unexpected server error. The body contains no details.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    ProductResponse product(@Parameter(description = "Product id", example = "gpu-1") @PathVariable String id) {
        return catalogService.findProduct(id);
    }
}
