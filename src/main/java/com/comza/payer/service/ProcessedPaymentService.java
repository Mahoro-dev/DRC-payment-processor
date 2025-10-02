package com.comza.payer.service;


import com.comza.payer.entity.CreditsEntity;
import com.comza.payer.entity.ProcessedPaymentEntity;
import com.comza.payer.entity.ProcessedPaymentRecordEntity;
import org.springframework.stereotype.Service;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import javax.transaction.Transactional;
import java.util.Date;
import java.util.List;

@Service
public class ProcessedPaymentService {

        @PersistenceContext
        private EntityManager entityManager;

        private static final int BATCH_SIZE = 100;

    @Transactional
    public void batchUpdateSubscriberAdvance(List<CreditsEntity> creditsToUpdate) {
        if (creditsToUpdate == null || creditsToUpdate.isEmpty()) return;

        for (int i = 0; i < creditsToUpdate.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, creditsToUpdate.size());
            List<CreditsEntity> batch = creditsToUpdate.subList(i, end);

            StringBuilder sql = new StringBuilder();
            sql.append("UPDATE subscriber_advance SET ")
                    .append("payment_amount = CASE request_id ");

            for (int j = 0; j < batch.size(); j++) {
                sql.append("WHEN ? THEN ? ");
            }
            sql.append("ELSE payment_amount END, ");

            sql.append("payment_datetime = CASE request_id ");
            for (int j = 0; j < batch.size(); j++) {
                sql.append("WHEN ? THEN ? ");
            }
            sql.append("ELSE payment_datetime END, ");

            sql.append("payment_status = CASE request_id ");
            for (int j = 0; j < batch.size(); j++) {
                sql.append("WHEN ? THEN ? ");
            }
            sql.append("ELSE payment_status END ");

            sql.append("WHERE request_id IN (");
            for (int j = 0; j < batch.size(); j++) {
                if (j > 0) sql.append(",");
                sql.append("?");
            }
            sql.append(")");

            Query query = entityManager.createNativeQuery(sql.toString());

            int paramIndex = 1;
            // Set parameters for payment_amount CASE
            for (CreditsEntity c : batch) {
                query.setParameter(paramIndex++, c.getId());
                query.setParameter(paramIndex++, c.getPaymentAmount());
            }
            // Set parameters for payment_datetime CASE
            for (CreditsEntity c : batch) {
                query.setParameter(paramIndex++, c.getId());
                query.setParameter(paramIndex++, c.getPaymentDatetime());
            }
            // Set parameters for payment_status CASE
            for (CreditsEntity c : batch) {
                query.setParameter(paramIndex++, c.getId());
                query.setParameter(paramIndex++, c.getPaymentStatus());
            }
            // Set parameters for WHERE IN clause
            for (CreditsEntity c : batch) {
                query.setParameter(paramIndex++, c.getId());
            }

            query.executeUpdate();
            entityManager.flush();
            entityManager.clear();
        }
    }

    @Transactional
    public void batchUpsertProcessedPayments(List<ProcessedPaymentEntity> payments) {
        if (payments == null || payments.isEmpty()) return;

        for (int i = 0; i < payments.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, payments.size());
            List<ProcessedPaymentEntity> batch = payments.subList(i, end);

            // Build multi-row INSERT with ON DUPLICATE KEY UPDATE
            StringBuilder sql = new StringBuilder();
            sql.append("INSERT INTO processed_payments ")
                    .append("(process_id, account_number, processed_amount, processed_at) VALUES ");

            for (int j = 0; j < batch.size(); j++) {
                if (j > 0) sql.append(", ");
                sql.append("(?, ?, ?, ?)");
            }

            sql.append(" ON DUPLICATE KEY UPDATE ")
                    .append("processed_amount = VALUES(processed_amount), ")
                    .append("account_number = VALUES(account_number), ")
                    .append("processed_at = VALUES(processed_at)");

            Query query = entityManager.createNativeQuery(sql.toString());

            int paramIndex = 1;
            for (ProcessedPaymentEntity p : batch) {
                query.setParameter(paramIndex++, p.getProcessId());
                query.setParameter(paramIndex++, p.getServedMsisdn());
                query.setParameter(paramIndex++, p.getProcessedAmount());
                query.setParameter(paramIndex++, new Date());
            }

            query.executeUpdate();
            entityManager.flush();
            entityManager.clear();
        }
    }

    @Transactional
    public void batchUpsertProcessedPaymentRecords(List<ProcessedPaymentRecordEntity> records) {
        if (records == null || records.isEmpty()) return;

        for (int i = 0; i < records.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, records.size());
            List<ProcessedPaymentRecordEntity> batch = records.subList(i, end);

            // Build multi-row INSERT with ON DUPLICATE KEY UPDATE
            StringBuilder sql = new StringBuilder();
            sql.append("INSERT INTO processed_payment_record ")
                    .append("(process_id, subscriber_advance_id, total_credit, previously_paid, ")
                    .append("remaining_credit_before, paid_amount, status_after_payment, amount_source, processed_at) VALUES ");

            for (int j = 0; j < batch.size(); j++) {
                if (j > 0) sql.append(", ");
                sql.append("(?, ?, ?, ?, ?, ?, ?, ?, ?)");
            }

            sql.append(" ON DUPLICATE KEY UPDATE ")
                    .append("total_credit = VALUES(total_credit), ")
                    .append("previously_paid = VALUES(previously_paid), ")
                    .append("remaining_credit_before = VALUES(remaining_credit_before), ")
                    .append("paid_amount = VALUES(paid_amount), ")
                    .append("status_after_payment = VALUES(status_after_payment), ")
                    .append("amount_source = VALUES(amount_source), ")
                    .append("processed_at = VALUES(processed_at)");

            Query query = entityManager.createNativeQuery(sql.toString());

            int paramIndex = 1;
            for (ProcessedPaymentRecordEntity r : batch) {
                query.setParameter(paramIndex++, r.getProcessId());
                query.setParameter(paramIndex++, r.getSubscriberAdvanceId());
                query.setParameter(paramIndex++, r.getTotalCredit());
                query.setParameter(paramIndex++, r.getPreviouslyPaid());
                query.setParameter(paramIndex++, r.getRemainingCreditBefore());
                query.setParameter(paramIndex++, r.getPaidAmount());
                query.setParameter(paramIndex++, r.getStatusAfterPayment());
                query.setParameter(paramIndex++, r.getAmountSource());
                query.setParameter(paramIndex++, r.getProcessedAt());
            }

            query.executeUpdate();
            entityManager.flush();
            entityManager.clear();
        }
    }

}
