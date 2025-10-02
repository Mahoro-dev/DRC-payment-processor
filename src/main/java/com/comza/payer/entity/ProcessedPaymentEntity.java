package com.comza.payer.entity;
import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "processed_payments")
public class ProcessedPaymentEntity {
    @Id
    @Column(name = "process_id", nullable = false, unique = true)
    private Integer processId;

    @Column(name = "Processed_at")
    private Date processTime;

    @Column(name = "processed_amount")
    private Double processedAmount;

    @Column(name = "account_number")
    private String servedMsisdn;

    public ProcessedPaymentEntity() {
    }

    // Getters and setters
    public Integer getProcessId() {
        return processId;
    }

    public void setProcessId(Integer processId) {
        this.processId = processId;
    }

    public Date getProcessTime() {
        return processTime;
    }

    public void setProcessTime(Date processTime) {
        this.processTime = processTime;
    }

    public Double getProcessedAmount() {
        return processedAmount;
    }

    public void setProcessedAmount(Double processedAmount) {
        this.processedAmount = processedAmount;
    }

    public String getServedMsisdn() {
        return servedMsisdn;
    }

    public void setServedMsisdn(String servedMsisdn) {
        this.servedMsisdn = servedMsisdn;
    }

    @Override
    public String toString() {
        return "ProcessedPaymentEntity{" +
                "processId=" + processId +
                ", processTime=" + processTime +
                ", processedAmount=" + processedAmount +
                ", servedMsisdn='" + servedMsisdn + '\'' +
                '}';
    }
}