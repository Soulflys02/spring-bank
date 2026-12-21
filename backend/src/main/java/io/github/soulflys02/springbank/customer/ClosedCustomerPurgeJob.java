package io.github.soulflys02.springbank.customer;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ClosedCustomerPurgeJob {
    private final CustomerService customerService;

    ClosedCustomerPurgeJob(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Europe/Luxembourg")
    void run() {
        customerService.deleteAllClosedCustomers();
    }
}
