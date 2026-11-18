package com.shop.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void sumsTwoLineItems() {
        Order order = new Order();
        order.addItem("MUG-01", 2, new BigDecimal("12.50"));
        order.addItem("TEA-02", 1, new BigDecimal("8.00"));

        assertThat(order.calculateTotal()).isEqualByComparingTo("33.00");
    }

    @Test
    void sumsThreeLineItems() {
        Order order = new Order();
        order.addItem("CABLE-16", 1, new BigDecimal("9.99"));
        order.addItem("ADAPTER-17", 1, new BigDecimal("14.50"));
        order.addItem("CASE-18", 1, new BigDecimal("11.00"));

        assertThat(order.calculateTotal()).isEqualByComparingTo("35.49");
    }

    @Test
    void sumsASingleLine() {
        Order order = new Order();
        order.addItem("LAMP-06", 1, new BigDecimal("45.00"));

        assertThat(order.calculateTotal()).isEqualByComparingTo("45.00");
    }
}
