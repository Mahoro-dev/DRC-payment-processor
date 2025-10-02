package com.comza.payer.service;

import com.comza.payer.entity.LatestProcessedTransactionEntity;
import com.comza.payer.repo.LatestProcessedTransactionRepo;
import com.comza.payer.repo.PaymentsRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Optional;

@Service
public class LatestProcessedTransactionService {

    @Autowired
    LatestProcessedTransactionRepo latestProcessedTransactionRepo;
    @Autowired
    PaymentsRepo paymentsRepo;

    public void updateLatestProcessedTransactionDateAndMinAndMax(Date latestProcessedDate, Integer minimumId, Integer maximumId) {
        try {
            int lastPaymentTableId = paymentsRepo.findMaxPid();
            Optional<LatestProcessedTransactionEntity> existingOpt = latestProcessedTransactionRepo.findAll()
                    .stream()
                    .findFirst();

            LatestProcessedTransactionEntity latestProcessedTransaction;

            latestProcessedTransaction = existingOpt.orElseGet(LatestProcessedTransactionEntity::new);

            latestProcessedTransaction.setTransactionTime(latestProcessedDate);
            latestProcessedTransaction.setMinimumId(minimumId);
            latestProcessedTransaction.setMaximumId(maximumId);
            latestProcessedTransaction.setCreatedTime(new Date());
            latestProcessedTransaction.setLastPaymentTableId(lastPaymentTableId);
            latestProcessedTransaction.setStatus(0);

            latestProcessedTransactionRepo.save(latestProcessedTransaction);
        }catch (Exception e){
            throw new RuntimeException(e.getMessage());
        }
    }

}