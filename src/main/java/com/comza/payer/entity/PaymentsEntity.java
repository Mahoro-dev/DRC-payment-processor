package com.comza.payer.entity;


import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import org.apache.el.stream.Stream;

import java.util.Date;

@Entity
@Table(name="kafka_payments")
public class PaymentsEntity {
    @Id
    @Column(name="id")
    private Integer id;

    @Column(name="origin_host_name ")
    private String originHostName;

    @Column(name="timestamp ")
    private  Date transactionTime;

    @Column(name="account_number ")
    private  String servedMsisdn;

    @Column(name="transaction_amount")
    private  Double transactionAmount;

    @Column(name="loan_da_balance_before")
    private  Double accountBalanceBefore;

    @Column(name = "loan_da_balance_after")
    private   Double accountBalanceAfter;

    public PaymentsEntity() {
    }

    public Integer getId() {
        return id;
    }

    public String getOriginHostName() {
        return originHostName;
    }

    public Date getTransactionTime() {
        return transactionTime;
    }

    public String getServedMsisdn() {
        return servedMsisdn;
    }

    public Double getTransactionAmount() {
        return transactionAmount;
    }


    public Double getAccountBalanceBefore() {
        return accountBalanceBefore;
    }

    public Double getAccountBalanceAfter() {
        return accountBalanceAfter;
    }


    public  void setAccountBalanceAfter(Double accountBalanceAfter) {
        this.accountBalanceAfter = accountBalanceAfter;
    }


    @Override
    public String toString() {
        return "PaymentsEntity{" +
                "id=" + id +
                ", originHostName='" + originHostName + '\'' +
                ", transactionTime=" + transactionTime +
                ", servedMsisdn='" + servedMsisdn + '\'' +
                ", transactionAmount=" + transactionAmount +
                ", accountBalanceBefore=" + accountBalanceBefore +
                ", accountBalanceAfter=" + accountBalanceAfter +
                '}';
    }
}
