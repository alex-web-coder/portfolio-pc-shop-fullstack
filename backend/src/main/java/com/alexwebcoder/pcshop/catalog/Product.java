package com.alexwebcoder.pcshop.catalog;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;

@Entity
public class Product {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Category category;

    private String nameDe;

    private String nameEn;

    private String descriptionDe;

    private String descriptionEn;

    private String manufacturer;

    private int priceCents;

    private String imageUrl;

    private boolean available;

    /** Position in the catalog, so the API keeps the order of the original mock data. */
    private int sortOrder;

    @ElementCollection
    @CollectionTable(name = "product_spec", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    private List<ProductSpec> specs = new ArrayList<>();

    protected Product() {
    }

    public String getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getNameDe() {
        return nameDe;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getDescriptionDe() {
        return descriptionDe;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isAvailable() {
        return available;
    }

    public List<ProductSpec> getSpecs() {
        return specs;
    }
}
