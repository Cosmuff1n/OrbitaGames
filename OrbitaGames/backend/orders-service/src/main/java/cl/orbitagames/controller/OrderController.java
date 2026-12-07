package cl.orbitagames.controller;

import cl.orbitagames.dto.*;
import cl.orbitagames.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto checkout(@Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(request);
    }

    @GetMapping("/mine")
    public List<OrderDto> mine(@RequestHeader("X-Member-Sub") String memberSub) {
        return orderService.mine(memberSub);
    }

    @GetMapping("/mine/{orderId}")
    public OrderDto mineOne(@PathVariable Long orderId, @RequestHeader("X-Member-Sub") String memberSub) {
        return orderService.memberOrder(orderId, memberSub);
    }

    @GetMapping("/admin")
    public List<OrderDto> all() {
        return orderService.all();
    }

    @GetMapping("/admin/{orderId}")
    public OrderDto adminOne(@PathVariable Long orderId) {
        return orderService.adminOrder(orderId);
    }
}
