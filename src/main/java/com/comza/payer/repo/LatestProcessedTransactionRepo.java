package com.comza.payer.repo;

import com.comza.payer.entity.CreditsEntity;
import com.comza.payer.entity.LatestProcessedTransactionEntity;
import javax.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.xml.crypto.Data;
import java.util.Date;
import java.util.Optional;

@Repository
public interface LatestProcessedTransactionRepo extends JpaRepository<LatestProcessedTransactionEntity, Integer> {
    @Modifying
    @Transactional
    @Query(value = "UPDATE latest_processed_transaction SET last_processed_id = :lastProcessedId, last_processed_date_time=:last_processed_date_time, last_updated_time=now()", nativeQuery = true)
        void updateLastProcessedIdAndLastProcessedDateTime(@Param("lastProcessedId") Integer lastProcessedId, @Param("last_processed_date_time") Date last_processed_date_time);

    @Query(value = "SELECT id,transaction_datetime ,minimum_id,maximum_id,COALESCE(last_processed_id,0) as last_processed_id, last_processed_date_time,created_time,last_updated_time,last_payment_table_id, status  FROM latest_processed_transaction ORDER BY id ASC LIMIT 1", nativeQuery = true)
    Optional<LatestProcessedTransactionEntity> findTopByOrderByIdAsc();

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE latest_processed_transaction SET status = :status", nativeQuery = true)
    void updateStatus(@Param("status") Integer status);
}
