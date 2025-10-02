package com.comza.payer.repo;

import com.comza.payer.dto.MinMaxProcessId;
import com.comza.payer.entity.PaymentsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface PaymentsRepo extends JpaRepository<PaymentsEntity, Integer> {


    // Without lastPaymentId
    @Query(value =
            "SELECT id, origin_host_name, timestamp, account_number, transaction_amount, loan_da_balance_before, loan_da_balance_after " +
                    "FROM kafka_payments " +
                    "WHERE  loan_da =1112 AND origin_host_name !='ACS' AND  id BETWEEN :min_id_par AND :max_par_id " +
                    "  AND timestamp >= :transaction_date_par " +
                    "  AND timestamp < DATE_ADD(:transaction_date_par, INTERVAL 1 DAY) " +
                    "ORDER BY timestamp, id " +
                    "LIMIT :limit_par",
            nativeQuery = true)
    List<PaymentsEntity> findUnprocessedPaymentsWithoutLastPaymentId(
            @Param("limit_par") int limit,
            @Param("min_id_par") int minId,
            @Param("transaction_date_par") Date transactionDate,
            @Param("max_par_id") int maxParId
    );

    // With lastPaymentId
    @Query(value =
            "SELECT id, origin_host_name, timestamp, account_number, transaction_amount, loan_da_balance_before, loan_da_balance_after " +
                    "FROM kafka_payments " +
                    "WHERE loan_da =1112 AND origin_host_name !='ACS' AND timestamp >= :transaction_date_par " +
                    "  AND timestamp < DATE_ADD(:transaction_date_par, INTERVAL 1 DAY) " +
                    "  AND id BETWEEN :last_payment_id + 1 AND :max_par_id " +
                    "ORDER BY timestamp, id " +
                    "LIMIT :limit_par",
            nativeQuery = true)
    List<PaymentsEntity> findUnprocessedPaymentsWithLastPaymentId(
            @Param("limit_par") int limit,
            @Param("transaction_date_par") Date transactionDate,
            @Param("last_payment_id") int lastPaymentId,
            @Param("max_par_id") int maxParId
    );

    @Query(value =
            "SELECT id, origin_host_name, timestamp, account_number, transaction_amount, loan_da_balance_before, loan_da_balance_after " +
                    "FROM kafka_payments " +
                    "WHERE loan_da =1112 AND origin_host_name !='ACS' AND timestamp >= :transaction_date_par " +
                    "  AND timestamp < DATE_ADD(:transaction_date_par, INTERVAL 1 DAY) " +
                    "  AND id <= :max_par_id " +
                    "  AND ( " +
                    "       timestamp > :last_processed_date_time " +
                    "       OR (timestamp = :last_processed_date_time AND id > :last_processed_id) " +
                    "  ) " +
                    "ORDER BY timestamp, id " +
                    "LIMIT :limit_par",
            nativeQuery = true)
    List<PaymentsEntity> findUnprocessedPaymentsByIdRangeAndDateWithoutLastPaymentId(
            @Param("transaction_date_par") Date transactionDate,
            @Param("last_processed_date_time") Date lastProcessedDateTime,
            @Param("last_processed_id") int lastProcessedId,
            @Param("limit_par") int limit,
            @Param("max_par_id") int maxParId
    );

    // With lastPaymentId
    @Query(value =
            "SELECT id, origin_host_name, timestamp, account_number, transaction_amount, loan_da_balance_before, loan_da_balance_after " +
                    "FROM kafka_payments " +

                    "WHERE loan_da =1112 AND origin_host_name !='ACS' AND timestamp >= :transaction_date_par " +
                    "  AND timestamp < DATE_ADD(:transaction_date_par, INTERVAL 1 DAY) " +
                    "  AND id > :last_payment_id " +
                    "  AND id <= :max_par_id " +
                    "  AND ( " +
                    "       timestamp > :last_processed_date_time " +
                    "       OR (timestamp = :last_processed_date_time AND id > :last_processed_id) " +
                    "  ) " +
                    "ORDER BY timestamp, id " +
                    "LIMIT :limit_par",
            nativeQuery = true)
    List<PaymentsEntity> findUnprocessedPaymentsByIdRangeAndDateWithLastPaymentId(
            @Param("transaction_date_par") Date transactionDate,
            @Param("last_processed_date_time") Date lastProcessedDateTime,
            @Param("last_processed_id") int lastProcessedId,
            @Param("limit_par") int limit,
            @Param("last_payment_id") int lastPaymentId,
            @Param("max_par_id") int maxParId
    );


    @Query(value =
            "SELECT COALESCE(MIN(id), 0) AS minProcessId, " +
                    "       COALESCE(MAX(id), 0) AS maxProcessId " +
                    "FROM kafka_payments " +
                    "WHERE timestamp BETWEEN CONCAT(DATE(:date_par), ' 00:00:00') " +
                    "  AND CONCAT(DATE(:date_par), ' 23:59:59')",
            nativeQuery = true)
    MinMaxProcessId findMinAndMaxProcessIdByDate(@Param("date_par") Date date);

    @Query(value = "SELECT MAX(timestamp) FROM kafka_payments", nativeQuery = true)
    Date findMaxAsFinalTransactionTime();

    @Query(value = "SELECT MAX(id) FROM kafka_payments", nativeQuery = true)
    Integer findMaxPid();

    @Query(value =
            "SELECT MIN(timestamp) " +
                    "FROM kafka_payments " +
                    "WHERE id > :lastPaymentTableId",
            nativeQuery = true)
    Date findMinDateTimeWhereIdIsAboveLastPaymentTableId(@Param("lastPaymentTableId") int lastPaymentTableId);


}

