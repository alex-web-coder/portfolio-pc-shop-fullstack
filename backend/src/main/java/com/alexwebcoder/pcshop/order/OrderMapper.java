package com.alexwebcoder.pcshop.order;

import java.util.List;

import com.alexwebcoder.pcshop.common.LocalizedText;
import com.alexwebcoder.pcshop.order.dto.ContactDto;
import com.alexwebcoder.pcshop.order.dto.OrderLineDto;
import com.alexwebcoder.pcshop.order.dto.OrderLineSpecDto;
import com.alexwebcoder.pcshop.order.dto.OrderResponse;
import com.alexwebcoder.pcshop.order.dto.ShippingAddressDto;
import org.springframework.stereotype.Component;

@Component
class OrderMapper {

    OrderLine toLine(int position, OrderLineDto line) {
        List<SpecSnapshot> specs = line.specs().stream()
                .map(spec -> new SpecSnapshot(spec.key(), spec.label(), spec.value()))
                .toList();
        return new OrderLine(position, line.productId(), line.name().de(), line.name().en(),
                line.priceCents(), line.quantity(), specs);
    }

    OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCreatedAt(),
                order.getLines().stream().map(this::toDto).toList(),
                order.getSubtotalCents(),
                order.getShippingCents(),
                order.getTotalCents(),
                new ContactDto(order.getContactFullName(), order.getContactEmail()),
                new ShippingAddressDto(order.getShippingStreet(), order.getShippingPostalCode(),
                        order.getShippingCity(), order.getShippingCountry()),
                order.getPaymentMethod());
    }

    private OrderLineDto toDto(OrderLine line) {
        List<OrderLineSpecDto> specs = line.getSpecs().stream()
                .map(spec -> new OrderLineSpecDto(spec.key(), spec.label(), spec.value()))
                .toList();
        return new OrderLineDto(line.getProductId(), new LocalizedText(line.getNameDe(), line.getNameEn()),
                line.getPriceCents(), line.getQuantity(), specs);
    }
}
