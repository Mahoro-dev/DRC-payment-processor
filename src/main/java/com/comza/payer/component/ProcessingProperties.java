package com.comza.payer.component;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;

@Component
@ConfigurationProperties(prefix = "app.processing")
public class ProcessingProperties {
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date latestTransactionTime;

    @Value("${app.processing.maxThreads}")
    private Integer numberOfMaxThreads;

    public Integer getLastProcessedId() {
        return lastProcessedId;
    }

    @Value("${app.processing.lastProcessedId:0}")
    public void setLastProcessedId(Integer lastProcessedId) {
        this.lastProcessedId = lastProcessedId;
    }

    public Date getLastProcessedDateTime() {
        return lastProcessedDateTime;
    }

    public void setLastProcessedDateTime(Date lastProcessedDateTime) {
        this.lastProcessedDateTime = lastProcessedDateTime;
    }

    private Integer lastProcessedId;

    private Date lastProcessedDateTime;

    public Date getLatestTransactionTime() {
        return latestTransactionTime;
    }

    public void setLatestTransactionTime(Date latestTransactionTime) {
        this.latestTransactionTime = latestTransactionTime;
    }


}