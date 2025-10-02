package com.comza.payer.dto;

public class PaymentResult {
    public double remainingPayment;
    public double balanceAfter;

    public PaymentResult(double remainingPayment, double balanceAfter) {
        this.remainingPayment = remainingPayment;
        this.balanceAfter = balanceAfter;
    }
}
