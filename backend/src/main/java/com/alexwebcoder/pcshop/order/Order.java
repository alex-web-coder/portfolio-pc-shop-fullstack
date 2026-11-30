package com.alexwebcoder.pcshop.order;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "orders")
public class Order implements Persistable<String> {

    @Id
    private String id;

    private Instant createdAt;

    private String contactFullName;

    private String contactEmail;

    private String shippingStreet;

    private String shippingPostalCode;

    private String shippingCity;

    private String shippingCountry;

    private String paymentMethod;

    private int subtotalCents;

    private int shippingCents;

    private int totalCents;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("position")
    private List<OrderLine> lines = new ArrayList<>();

    // The id is assigned before saving, so Spring Data can't tell a new order
    // from an existing one by a null id. Without this flag, save() would merge
    // and first run a pointless SELECT for an id that cannot exist yet.
    @Transient
    private boolean isNew = true;

    protected Order() {
    }

    Order(String id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    void setContact(String fullName, String email) {
        this.contactFullName = fullName;
        this.contactEmail = email;
    }

    void setShippingAddress(String street, String postalCode, String city, String country) {
        this.shippingStreet = street;
        this.shippingPostalCode = postalCode;
        this.shippingCity = city;
        this.shippingCountry = country;
    }

    void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    void setTotals(int subtotalCents, int shippingCents, int totalCents) {
        this.subtotalCents = subtotalCents;
        this.shippingCents = shippingCents;
        this.totalCents = totalCents;
    }

    void addLine(OrderLine line) {
        line.setOrder(this);
        lines.add(line);
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @Override
    public String getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getContactFullName() {
        return contactFullName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public String getShippingStreet() {
        return shippingStreet;
    }

    public String getShippingPostalCode() {
        return shippingPostalCode;
    }

    public String getShippingCity() {
        return shippingCity;
    }

    public String getShippingCountry() {
        return shippingCountry;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public int getSubtotalCents() {
        return subtotalCents;
    }

    public int getShippingCents() {
        return shippingCents;
    }

    public int getTotalCents() {
        return totalCents;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}
