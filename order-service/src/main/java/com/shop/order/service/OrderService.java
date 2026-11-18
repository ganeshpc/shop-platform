package com.shop.order.service;

import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.repo.OrderRepository;
import com.shop.order.web.CreateOrderRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setCurrency(request.currency());
        order.setStatus(OrderStatus.CREATED);
        request.items().forEach(i -> order.addItem(i.sku(), i.quantity(), i.unitPrice()));
        order.setTotalAmount(order.calculateTotal());
        return orderRepository.save(order);
    }
}
