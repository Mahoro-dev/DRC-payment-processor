package com.comza.payer.repo;

import com.comza.payer.entity.ProcessedPaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProcessedPaymentRepo extends JpaRepository<ProcessedPaymentEntity, Integer> {

    @Query(value = "SELECT EXISTS(SELECT 1 FROM processed_payments WHERE process_id = :process_id)", nativeQuery = true)
    Integer checkIfPaymentIsAlreadyProcessed(@Param("process_id") Integer processId);

}

