package com.comza.payer.entity;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

@Entity
@Table(name = "processed_payment_record")
public class ProcessedPaymentRecordEntity {

    @Embeddable
    public static class ProcessedPaymentRecordPK implements Serializable {
        @Column(name = "process_id", nullable = false)
        private Integer processId;

        @Column(name = "subscriber_advance_id", nullable = false)
        private Long subscriberAdvanceId;

        public ProcessedPaymentRecordPK() {
        }

        public ProcessedPaymentRecordPK(Integer processId, Long subscriberAdvanceId) {
            this.processId = processId;
            this.subscriberAdvanceId = subscriberAdvanceId;
        }

        // Getters and setters
        public Integer getProcessId() {
            return processId;
        }

        public void setProcessId(Integer processId) {
            this.processId = processId;
        }

        public Long getSubscriberAdvanceId() {
            return subscriberAdvanceId;
        }

        public void setSubscriberAdvanceId(Long subscriberAdvanceId) {
            this.subscriberAdvanceId = subscriberAdvanceId;
        }

        // Required for composite keys
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ProcessedPaymentRecordPK that = (ProcessedPaymentRecordPK) o;
            return Objects.equals(processId, that.processId) &&
                    Objects.equals(subscriberAdvanceId, that.subscriberAdvanceId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(processId, subscriberAdvanceId);
        }
    }

    @EmbeddedId
    private ProcessedPaymentRecordPK id;

    @Column(name = "total_credit")
    private Double totalCredit;

    @Column(name = "previously_paid")
    private Double previouslyPaid;

    @Column(name = "remaining_credit_before")
    private Double remainingCreditBefore;

    @Column(name = "paid_amount")
    private Double paidAmount;

    @Column(name = "status_after_payment")
    private Integer statusAfterPayment;

    @Column(name = "amount_source")
    private Integer amountSource;

    @Column(name = "processed_at")
    private Date processedAt;

    public ProcessedPaymentRecordEntity() {
    }

    // Getters and setters
    public ProcessedPaymentRecordPK getId() {
        return id;
    }

    public void setId(ProcessedPaymentRecordPK id) {
        this.id = id;
    }

    public Double getTotalCredit() {
        return totalCredit;
    }

    public void setTotalCredit(Double totalCredit) {
        this.totalCredit = totalCredit;
    }

    public Double getPreviouslyPaid() {
        return previouslyPaid;
    }

    public void setPreviouslyPaid(Double previouslyPaid) {
        this.previouslyPaid = previouslyPaid;
    }

    public Double getRemainingCreditBefore() {
        return remainingCreditBefore;
    }

    public void setRemainingCreditBefore(Double remainingCreditBefore) {
        this.remainingCreditBefore = remainingCreditBefore;
    }

    public Double getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(Double paidAmount) {
        this.paidAmount = paidAmount;
    }

    public Integer getStatusAfterPayment() {
        return statusAfterPayment;
    }

    public void setStatusAfterPayment(Integer statusAfterPayment) {
        this.statusAfterPayment = statusAfterPayment;
    }

    public Integer getAmountSource() {
        return amountSource;
    }

    public void setAmountSource(Integer amountSource) {
        this.amountSource = amountSource;
    }

    public Date getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Date processedAt) {
        this.processedAt = processedAt;
    }

    // Convenience methods to access composite key fields directly
    public Integer getProcessId() {
        return id != null ? id.getProcessId() : null;
    }

    public void setProcessId(Integer processId) {
        if (id == null) {
            id = new ProcessedPaymentRecordPK();
        }
        id.setProcessId(processId);
    }

    public Long getSubscriberAdvanceId() {
        return id != null ? id.getSubscriberAdvanceId() : null;
    }

    public void setSubscriberAdvanceId(Long subscriberAdvanceId) {
        if (id == null) {
            id = new ProcessedPaymentRecordPK();
        }
        id.setSubscriberAdvanceId(subscriberAdvanceId);
    }

    @Override
    public String toString() {
        return "ProcessedPaymentRecordEntity{" +
                "id=" + id +
                ", totalCredit=" + totalCredit +
                ", previouslyPaid=" + previouslyPaid +
                ", remainingCreditBefore=" + remainingCreditBefore +
                ", paidAmount=" + paidAmount +
                ", statusAfterPayment=" + statusAfterPayment +
                ", amountSource=" + amountSource +
                ", processedAt=" + processedAt +
                '}';
    }
}