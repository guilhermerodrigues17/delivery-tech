package com.deliverytech.delivery_api.events.customer;

import com.deliverytech.delivery_api.model.Customer;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CustomerDisableEvent extends ApplicationEvent {

    private final Customer customer;
    private final String user;

    public CustomerDisableEvent(Object source, Customer customer, String user) {
        super(source);
        this.customer = customer;
        this.user = user;
    }
}
