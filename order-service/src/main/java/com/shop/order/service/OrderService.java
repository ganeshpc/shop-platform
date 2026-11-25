package com.shop.order.service;

import com.shop.order.client.PaymentClient;
import com.shop.order.client.PaymentResult;
import com.shop.order.domain.Order;
import com.shop.order.domain.OrderStatus;
import com.shop.order.repo.OrderRepository;
import com.shop.order.web.CreateOrderRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final PaymentClient paymentClient;

    public OrderService(OrderRepository orderRepository, PaymentClient paymentClient) {
        this.orderRepository = orderRepository;
        this.paymentClient = paymentClient;
    }

    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setCurrency(request.currency());
        order.setStatus(OrderStatus.CREATED);
        request.items().forEach(i -> order.addItem(i.sku(), i.quantity(), i.unitPrice()));
        order.setTotalAmount(order.calculateTotal());
        orderRepository.save(order);

        log.info("Charging order {} for {} {}", order.getId(), order.getTotalAmount(), order.getCurrency());
        PaymentResult result = paymentClient.charge(order.getId(), order.getTotalAmount(), order.getCurrency());

        if (result.approved()) {
            order.setStatus(OrderStatus.PAID);
            order.setPaymentId(result.paymentId());
        } else {
            order.setStatus(OrderStatus.PAYMENT_FAILED);
        }
        return orderRepository.save(order);
    }
}
