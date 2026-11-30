package com.alexwebcoder.pcshop.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {

    List<Product> findAllByOrderBySortOrderAsc();

    List<Product> findByCategorySlugOrderBySortOrderAsc(String categorySlug);
}
