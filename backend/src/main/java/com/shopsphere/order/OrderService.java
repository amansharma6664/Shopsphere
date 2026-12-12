package com.shopsphere.order;

import com.shopsphere.common.ApiException;
import com.shopsphere.order.OrderDtos.OrderDto;
import com.shopsphere.order.OrderDtos.OrderItemDto;
import com.shopsphere.order.OrderDtos.PlaceOrderRequest;
import com.shopsphere.product.Product;
import com.shopsphere.product.ProductRepository;
import com.shopsphere.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    /** Keep in sync with the shipping policy PDF and frontend/src/api.js. */
    public static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("999");
    public static final BigDecimal SHIPPING_FEE = new BigDecimal("49");
    private static final Set<String> PAYMENT_METHODS = Set.of("COD", "UPI", "CARD");

    private final CustomerOrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;

    public OrderService(CustomerOrderRepository orders, ProductRepository products, UserRepository users) {
        this.orders = orders;
        this.products = products;
        this.users = users;
    }

    @Transactional
    public OrderDto place(Long userId, PlaceOrderRequest req) {
        String payment = req.paymentMethod().trim().toUpperCase();
        if (!PAYMENT_METHODS.contains(payment)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported payment method");
        }

        // Merge duplicate lines and lock products in id order to avoid deadlocks.
        TreeMap<Long, Integer> quantities = new TreeMap<>();
        for (OrderDtos.Item item : req.items()) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }

        CustomerOrder order = new CustomerOrder();
        order.setUser(users.getReferenceById(userId));
        BigDecimal subtotal = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> line : quantities.entrySet()) {
            int qty = line.getValue();
            Product p = products.findByIdForUpdate(line.getKey())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "A product in your cart no longer exists"));
            if (qty > 10) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "You can order up to 10 units of " + p.getName());
            }
            if (p.getStock() < qty) {
                String msg = p.getStock() == 0
                        ? p.getName() + " is out of stock"
                        : "Only " + p.getStock() + " left in stock for " + p.getName();
                throw new ApiException(HttpStatus.CONFLICT, msg);
            }
            p.setStock(p.getStock() - qty);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProductId(p.getId());
            oi.setProductName(p.getName());
            oi.setUnitPrice(p.getPrice());
            oi.setQuantity(qty);
            order.getItems().add(oi);
            subtotal = subtotal.add(p.getPrice().multiply(BigDecimal.valueOf(qty)));
        }

        BigDecimal shipping = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0 ? BigDecimal.ZERO : SHIPPING_FEE;
        order.setSubtotal(subtotal);
        order.setShippingFee(shipping);
        order.setTotal(subtotal.add(shipping));
        order.setPaymentMethod(payment);
        order.setShippingName(req.shippingName().trim());
        order.setShippingAddress(req.shippingAddress().trim());
        order.setPhone(req.phone().trim());
        order.setStatus("PLACED");

        orders.save(order);
        return toDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> recentForUser(Long userId, int limit) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, limit))
                .stream().map(this::toDto).toList();
    }

    private OrderDto toDto(CustomerOrder o) {
        List<OrderItemDto> items = o.getItems().stream()
                .map(i -> new OrderItemDto(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity()))
                .toList();
        return new OrderDto(o.getId(), o.getStatus(), o.getSubtotal(), o.getShippingFee(), o.getTotal(),
                o.getPaymentMethod(), o.getShippingName(), o.getShippingAddress(), o.getPhone(), o.getCreatedAt(), items);
    }
}
