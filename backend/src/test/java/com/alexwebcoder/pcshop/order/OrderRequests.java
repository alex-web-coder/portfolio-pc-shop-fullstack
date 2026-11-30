package com.alexwebcoder.pcshop.order;

/** JSON bodies for {@code POST /api/orders}, shaped like the ones the checkout sends. */
final class OrderRequests {

    static final String CUSTOMER_EMAIL = "max.mustermann@beispiel.de";

    private OrderRequests() {
    }

    static String catalogLine(String productId, int priceCents, int quantity) {
        return """
                {"productId": "%s", "name": {"de": "Name", "en": "Name"}, "priceCents": %d, "quantity": %d, "specs": []}
                """.formatted(productId, priceCents, quantity);
    }

    static String configurationLine(String productId, int priceCents) {
        return """
                {"productId": "%s", "name": {"de": "Eigene Konfiguration", "en": "Custom configuration"},
                 "priceCents": %d, "quantity": 1,
                 "specs": [{"key": "cpu", "label": {"de": "Prozessor", "en": "Processor"}, "value": "Ryzen 7 7800X3D"}]}
                """.formatted(productId, priceCents);
    }

    static String orderWithEmail(String email, String... lines) {
        return """
                {"lines": [%s],
                 "subtotalCents": 0, "shippingCents": 0, "totalCents": 0,
                 "contact": {"fullName": "Max Mustermann", "email": "%s"},
                 "shippingAddress": {"street": "Musterstraße 12", "postalCode": "10115", "city": "Berlin", "country": "de"},
                 "paymentMethod": "card"}
                """.formatted(String.join(",", lines), email);
    }

    static String order(String... lines) {
        return orderWithEmail(CUSTOMER_EMAIL, lines);
    }
}
