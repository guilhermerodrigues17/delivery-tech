package com.deliverytech.delivery_api.listeners;

import com.deliverytech.delivery_api.events.customer.CustomerCreateEvent;
import com.deliverytech.delivery_api.events.customer.CustomerDisableEvent;
import com.deliverytech.delivery_api.events.customer.CustomerUpdateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class CustomerAuditListener {

    private static final Logger auditLogger = LoggerFactory.getLogger("AUDIT");

    @EventListener
    public void onCustomerCreated(CustomerCreateEvent event) {
        auditLogger.info("CRUD_EVENT; type=CREATE; entity=Customer; entityId={}; user={}; traceId={}",
                event.getCustomer().getId(),
                event.getUser(),
                MDC.get("traceId")
        );
    }

    @EventListener
    public void onCustomerUpdate(CustomerUpdateEvent event) {
        auditLogger.info("CRUD_EVENT; type=UPDATE; entity=Customer; entityId={}; user={}; traceId={}",
                event.getCustomer().getId(),
                event.getUser(),
                MDC.get("traceId")
        );
    }

    @EventListener
    public void onCustomerDisable(CustomerDisableEvent event) {
        auditLogger.info("CRUD_EVENT; type=DELETE; entity=Customer; entityId={}; user={}; traceId={}",
                event.getCustomer().getId(),
                event.getUser(),
                MDC.get("traceId")
        );
    }
}
