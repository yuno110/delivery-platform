package com.example.jpa.order.dto;

import org.hibernate.cache.spi.support.AbstractReadWriteAccess;

public record OrderCreateRequest(
        Long customerId;
        Long storeId,
        Long addressId,
        String requestMemo,
        List<Item> items
) {
}
