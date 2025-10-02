package com.comza.payer.repo;

import com.comza.payer.entity.ProcessedPaymentRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedPaymentRecordRepo extends JpaRepository <ProcessedPaymentRecordEntity, Integer> {



}
