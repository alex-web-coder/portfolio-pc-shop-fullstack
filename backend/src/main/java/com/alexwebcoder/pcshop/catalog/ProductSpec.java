package com.alexwebcoder.pcshop.catalog;

import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * One spec value of a product. It has no identity of its own, so it is an
 * element of {@link Product#getSpecs()} rather than a separate entity.
 */
@Embeddable
public class ProductSpec {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "spec_key")
    private SpecDefinition definition;

    private String value;

    protected ProductSpec() {
    }

    public SpecDefinition getDefinition() {
        return definition;
    }

    public String getValue() {
        return value;
    }
}
