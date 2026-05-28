package com.example.payment;

import org.springframework.stereotype.Service;

@Service
public class PaymentManager {

    public boolean schedulePayment(String paymentId) {
        System.out.println("[service] scheduling payment for " + paymentId);
        return true;
    }
}
