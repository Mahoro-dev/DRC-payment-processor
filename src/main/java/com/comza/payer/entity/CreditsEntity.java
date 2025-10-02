package com.comza.payer.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import java.util.Date;

@Entity
@Table(name="subscriber_advance")
public class CreditsEntity {
    @Id
    @Column(name="request_id")
    private Long id;

    @Column(name="msisdn")
    private String msisdn;

    @Column(name="advance_datetime")
    private Date advanceDatetime;

    @Column(name="advance_amount")
    private  Double advanceAmount;

    @Column(name = "commission_amount")
    private   Double commissionAmount;

    @Column(name = "payment_amount")
    private   Double paymentAmount;

    @Column(name="payment_datetime")
    private   Date paymentDatetime;

    @Column(name="payment_status")
    private   Integer paymentStatus;

    @Column(name="service_type_id")
    private  Integer serviceId;



    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMsisdn() {
        return msisdn;
    }

    public void setMsisdn(String msisdn) {
        this.msisdn = msisdn;
    }

    public Date getAdvanceDatetime() {
        return advanceDatetime;
    }

    public void setAdvanceDatetime(Date advanceDatetime) {
        this.advanceDatetime = advanceDatetime;
    }

    public Double getAdvanceAmount() {
        return advanceAmount;
    }

    public void setAdvanceAmount(Double advanceAmount) {
        this.advanceAmount = advanceAmount;
    }

    public Double getCommissionAmount() {
        return commissionAmount;
    }

    public void setCommissionAmount(Double commissionAmount) {
        this.commissionAmount = commissionAmount;
    }

    public Double getPaymentAmount() {
        return paymentAmount;
    }

    public void setPaymentAmount(Double paymentAmount) {
        this.paymentAmount = paymentAmount;
    }

    public Date getPaymentDatetime() {
        return paymentDatetime;
    }

    public void setPaymentDatetime(Date paymentDatetime) {
        this.paymentDatetime = paymentDatetime;
    }

    public Integer getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(Integer paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public Integer getServiceId() {
        return serviceId;
    }

    public void setServiceId(Integer serviceId) {
        this.serviceId = serviceId;
    }

    public Double TotalCredit(){
        return (this.advanceAmount + this.commissionAmount);
    }
    @Override
    public String toString() {
        return "Credits{" +
                "id=" + id +
                ", msisdn='" + msisdn + '\'' +
                ", advanceDatetime=" + advanceDatetime +
                ", advanceAmount=" + advanceAmount +
                ", commissionAmount=" + commissionAmount +
                ", paymentAmount=" + paymentAmount +
                ", paymentDatetime=" + paymentDatetime +
                ", paymentStatus='" + paymentStatus + '\'' +
                ", serviceId=" + serviceId +
                '}';
    }
}
