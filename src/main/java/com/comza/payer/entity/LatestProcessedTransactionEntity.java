package com.comza.payer.entity;


import javax.persistence.*;

import java.util.Date;


@Entity
@Table(name = "latest_processed_transaction")
public class LatestProcessedTransactionEntity {

    @Id

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    @Column(name = "transaction_datetime ")
    private Date transactionTime;
    @Column(name = "minimum_id")
    private Integer MinimumId;
    @Column(name="maximum_id")
    private Integer maximumId;
    @Column(name="last_processed_id")
    private Integer lastProcessedId;
    @Column(name="last_processed_date_time")
    private Date lastProcessedDateTime;
    @Column(name="created_time")
    private Date createdTime;
    @Column(name="last_updated_time")
    private Date lastUpdatedTime;
    @Column(name="status")
    private Integer status;
    @Column(name="last_payment_table_id")
    private Integer lastPaymentTableId;



    public LatestProcessedTransactionEntity() {
    }

    public LatestProcessedTransactionEntity(Integer id, Date transactionTime,Integer minimumId, Integer maximumId, Integer lastProcessedId, Date lastProcessedDateTime, Date createdTime, Date lastUpdatedTime, Integer status, Integer lastPaymentTableId) {
        this.id = id;
        this.transactionTime = transactionTime;
        MinimumId = minimumId;
        this.maximumId = maximumId;
        this.lastProcessedId = lastProcessedId;
        this.lastProcessedDateTime = lastProcessedDateTime;
        this.createdTime = createdTime;
        this.lastUpdatedTime = lastUpdatedTime;
        this.status = status;
        this.lastPaymentTableId = lastPaymentTableId;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Date getTransactionTime() {
        return transactionTime;
    }

    public void setTransactionTime(Date transactionTime) {
        this.transactionTime = transactionTime;
    }

    public Integer getMinimumId() {
        return MinimumId;
    }

    public void setMinimumId(Integer minimumId) {
        MinimumId = minimumId;
    }

    public Integer getMaximumId() {
        return maximumId;
    }

    public void setMaximumId(Integer maximumId) {
        this.maximumId = maximumId;
    }

    public Integer getLastProcessedId() {
        return lastProcessedId;
    }

    public void setLastProcessedId(Integer lastProcessedId) {
        this.lastProcessedId = lastProcessedId;
    }

    public Date getLastProcessedDateTime() {
        return lastProcessedDateTime;
    }

    public void setLastProcessedDateTime(Date lastProcessedDateTime) {
        this.lastProcessedDateTime = lastProcessedDateTime;
    }

    public Date getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(Date createdTime) {
        this.createdTime = createdTime;
    }

    public Date getLastUpdatedTime() {
        return lastUpdatedTime;
    }

    public void setLastUpdatedTime(Date lastUpdatedTime) {
        this.lastUpdatedTime = lastUpdatedTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getLastPaymentTableId() {
        return lastPaymentTableId;
    }

    public void setLastPaymentTableId(Integer lastPaymentTableId) {
        this.lastPaymentTableId = lastPaymentTableId;
    }


    @Override
    public String toString() {
        return "LatestProcessedTransactionEntity{" +
                "id=" + id +
                ", transactionTime=" + transactionTime +
                ", MinimumId=" + MinimumId +
                ", maximumId=" + maximumId +
                ", lastProcessedId=" + lastProcessedId +
                ", lastProcessedDateTime=" + lastProcessedDateTime +
                ", createdTime=" + createdTime +
                ", lastUpdatedTime=" + lastUpdatedTime +
                ", status=" + status +
                ", lastPaymentTableId=" + lastPaymentTableId +
                '}';
    }
}
