package com.alexwebcoder.pcshop.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Category {

    @Id
    private String id;

    private String slug;

    private String nameDe;

    private String nameEn;

    private String filterSpecKey;

    private String imageUrl;

    /** Position in the shop's category list, so the API keeps the order of the original mock data. */
    private int sortOrder;

    protected Category() {
    }

    public String getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getNameDe() {
        return nameDe;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getFilterSpecKey() {
        return filterSpecKey;
    }

    public String getImageUrl() {
        return imageUrl;
    }
}
