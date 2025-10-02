package com.comza.payer.service;

import com.comza.payer.entity.CreditsEntity;
import com.comza.payer.repo.CreditsRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;

@Service
public class SubscriberAdvanceService {
    @Autowired
    private CreditsRepo creditsRepo;

    @PersistenceContext
    private EntityManager entityManager;

    private static final Logger log = LoggerFactory.getLogger(SubscriberAdvanceService.class);

    @Transactional()
    public void executeCreditBatchUpdate(List<CreditsEntity> creditsToUpdate) {
        if (creditsToUpdate.isEmpty()) return;

        int batchSize = 100;
        int successCount = 0;
        int failureCount = 0;

        for (int i = 0; i < creditsToUpdate.size(); i += batchSize) {
            int end = Math.min(i + batchSize, creditsToUpdate.size());
            List<CreditsEntity> batch = creditsToUpdate.subList(i, end);
            try {
                for (CreditsEntity credit : batch) {
                    entityManager.merge(credit);
                }
                entityManager.flush();
                successCount += batch.size();
            } catch (Exception e) {
                log.error("Failed to update batch of credits: {}", e.getMessage());
                failureCount += batch.size();
            } finally {
                entityManager.clear();
            }
        }

        log.info("Credit batch update completed: {} successful, {} failed", successCount, failureCount);
    }



}