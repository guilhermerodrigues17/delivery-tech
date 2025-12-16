package com.deliverytech.delivery_api.events.customer;

import com.deliverytech.delivery_api.model.Customer;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CustomerUpdateEvent extends ApplicationEvent {

    private final Customer customer;
    private final String user;

    public CustomerUpdateEvent(Object source, Customer customer, String user) {
        super(source);
        this.customer = customer;
        this.user = user;
    }
}
