package com.shopsphere.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record Item(@NotNull Long productId,
                       @Min(value = 1, message = "Quantity must be at least 1")
                       @Max(value = 10, message = "You can order up to 10 units of a product") int quantity) {}

    public record PlaceOrderRequest(
            @NotEmpty(message = "Your cart is empty") @Valid List<Item> items,
            @NotBlank(message = "Name is required") @Size(max = 100) String shippingName,
            @NotBlank(message = "Address is required") @Size(max = 500) String shippingAddress,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+\\-\\s]{8,15}$", message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Choose a payment method") String paymentMethod) {}

    public record OrderItemDto(Long productId, String name, BigDecimal unitPrice, int quantity) {}

    public record OrderDto(Long id, String status, BigDecimal subtotal, BigDecimal shippingFee, BigDecimal total,
                           String paymentMethod, String shippingName, String shippingAddress, String phone,
                           Instant createdAt, List<OrderItemDto> items) {}
}
