package com.deliverytech.delivery_api.repository.projection;

public interface ActiveCustomerProjection {
    String getCustomerName();
    String getCustomerEmail();
    Long getTotalOrders();
}
