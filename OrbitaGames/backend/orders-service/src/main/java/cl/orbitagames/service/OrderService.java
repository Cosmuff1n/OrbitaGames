package cl.orbitagames.service;

import cl.orbitagames.dto.*;
import java.util.List;

public interface OrderService {

    OrderDto checkout(CheckoutRequest request);

    List<OrderDto> mine(String memberSub);

    List<OrderDto> all();

    OrderDto memberOrder(Long orderId, String memberSub);

    OrderDto adminOrder(Long orderId);
}
