package com.shopsphere.order;

import com.shopsphere.order.OrderDtos.OrderDto;
import com.shopsphere.order.OrderDtos.PlaceOrderRequest;
import com.shopsphere.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto place(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody PlaceOrderRequest req) {
        return orderService.place(user.id(), req);
    }

    @GetMapping
    public List<OrderDto> mine(@AuthenticationPrincipal AuthUser user) {
        return orderService.recentForUser(user.id(), 50);
    }
}
