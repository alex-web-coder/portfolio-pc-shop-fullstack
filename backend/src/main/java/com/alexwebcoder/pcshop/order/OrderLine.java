package com.alexwebcoder.pcshop.order;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Order order;

    private int position;

    private String productId;

    private String nameDe;

    private String nameEn;

    private int priceCents;

    private int quantity;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<SpecSnapshot> specs;

    protected OrderLine() {
    }

    OrderLine(int position, String productId, String nameDe, String nameEn, int priceCents, int quantity,
            List<SpecSnapshot> specs) {
        this.position = position;
        this.productId = productId;
        this.nameDe = nameDe;
        this.nameEn = nameEn;
        this.priceCents = priceCents;
        this.quantity = quantity;
        this.specs = specs;
    }

    void setOrder(Order order) {
        this.order = order;
    }

    public String getProductId() {
        return productId;
    }

    public String getNameDe() {
        return nameDe;
    }

    public String getNameEn() {
        return nameEn;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public int getQuantity() {
        return quantity;
    }

    public List<SpecSnapshot> getSpecs() {
        return specs;
    }
}
