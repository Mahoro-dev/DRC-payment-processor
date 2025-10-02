package com.comza.payer.service;
import com.comza.payer.component.ProcessingProperties;
import com.comza.payer.dto.MinMaxProcessId;
import com.comza.payer.dto.PaymentResult;
import com.comza.payer.entity.*;
import com.comza.payer.repo.*;
import com.comza.payer.utils.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.transaction.support.TransactionTemplate;
import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.Transactional;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
@Service
public class PaymentProcessingService {
    private final ProcessingProperties processingProperties;
    private final LatestProcessedTransactionService latestProcessedTransactionService;
    private final SubscriberHelper subscriberHelper;
    private final PaymentsRepo paymentsRepo;
    private final ProcessedPaymentRepo processedPaymentRepo;
    private final CreditsRepo creditsRepo;
    private final LatestProcessedTransactionRepo latestProcessedTransactionRepo;
    private final ProcessedPaymentRecordRepo processedPaymentRecordRepo;
    private final SubscriberAdvanceService subscriberAdvanceService;
    private final PlatformTransactionManager transactionManager;
    private final ProcessedPaymentService processedPaymentService;
    @Value("${app.processing.maxThreads}")
    private Integer maxThreads;
    @Value("${app.processing.batchSize}")
    private String batchSize;
    @Value("${app.processing.latestTransactionTime}")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date latestTransactionTime;
    @Value("${app.processing.middleFinalDate}")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date middleFinalDate;
    @Value("#{T(Integer).valueOf('${app.processing.middleMode:0}')}")
    private Integer middleMode;
    @Value("${app.transaction-timeout:60}")
    private int transactionTimeout;

    private final int MAX_RETRIES = 3;
    private int minProcessId;
    private int maxProcessId;
    private Date lastProcessedDateTime;
    private int lastProcessedId;
    private Date finalTransactionTime;
    private int processingStatusFromLatestProcessedTable;
    private int processingLatestProcessedTableId;
    private boolean pendingResume = false;
    private ExecutorService executor;
    private final Map<String, Semaphore> suffixSemaphores = new ConcurrentHashMap<>();
    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);
    private TransactionTemplate transactionTemplate;
    private final AtomicBoolean isShuttingDown = new AtomicBoolean(false);
    private final AtomicBoolean lastRecordUpdated = new AtomicBoolean(false);
    @PersistenceContext
    private EntityManager entityManager;
    public PaymentProcessingService(
            ProcessingProperties processingProperties,
            LatestProcessedTransactionService latestProcessedTransactionService,
            SubscriberHelper subscriberHelper,
            PaymentsRepo paymentsRepo,
            ProcessedPaymentRepo processedPaymentRepo,
            CreditsRepo creditsRepo,
            LatestProcessedTransactionRepo latestProcessedTransactionRepo,
            ProcessedPaymentRecordRepo processedPaymentRecordRepo,
            SubscriberAdvanceService subscriberAdvanceService,
            PlatformTransactionManager transactionManager, ProcessedPaymentService processedPaymentService
    ) {
        this.processingProperties = processingProperties;
        this.latestProcessedTransactionService = latestProcessedTransactionService;
        this.subscriberHelper = subscriberHelper;
        this.paymentsRepo = paymentsRepo;
        this.processedPaymentRepo = processedPaymentRepo;
        this.creditsRepo = creditsRepo;
        this.latestProcessedTransactionRepo = latestProcessedTransactionRepo;
        this.processedPaymentRecordRepo = processedPaymentRecordRepo;
        this.subscriberAdvanceService = subscriberAdvanceService;
        this.transactionManager = transactionManager;
        this.processedPaymentService = processedPaymentService;
    }
    @PostConstruct
    public void initExecutor() {
        this.executor = Executors.newFixedThreadPool(maxThreads);
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setTimeout(transactionTimeout);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        log.info("Executor initialized with {} threads", maxThreads);
    }
    @PreDestroy
    public void shutdownExecutor() {
        isShuttingDown.set(true);
        log.info("Initiating graceful shutdown...");
        if (executor != null) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    log.warn("Forcing executor shutdown...");
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        // Clear semaphores
        suffixSemaphores.clear();
        log.info("Shutdown completed");
//        System.exit(1);
    }
    public void runBatchProcessing() {
        if (isShuttingDown.get()) {
            log.warn("Application is shutting down, not starting batch processing");
            return;
        }
        finalTransactionTime = paymentsRepo.findMaxAsFinalTransactionTime();
        this.getInitialMinAndMaxProcessIdByDate(latestTransactionTime);
        try {
            while (!isShuttingDown.get()) {
                List<PaymentsEntity> batch = fetchBatch();
                if (batch.isEmpty()) {
                    if (handleEmptyBatch()) break;
                    continue;
                }
                // Reset the flag before processing a new batch
                lastRecordUpdated.set(false);
                batchProcessor(batch, executor);
                // Small delay to prevent overwhelming the database
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        } finally {
            log.info("Batch processing completed");
        }
    }
    private List<PaymentsEntity> fetchBatch() {
        return transactionTemplate.execute(status -> {
            try {
                if (lastProcessedId == 0) {
                    if (processingStatusFromLatestProcessedTable == 0) {
                        return paymentsRepo.findUnprocessedPaymentsWithoutLastPaymentId(
                                Integer.parseInt(batchSize), minProcessId, latestTransactionTime, maxProcessId);
                    } else {
                        return paymentsRepo.findUnprocessedPaymentsWithLastPaymentId(
                                Integer.parseInt(batchSize),
                                latestTransactionTime, processingLatestProcessedTableId, maxProcessId);
                    }
                } else {
                    if (processingStatusFromLatestProcessedTable == 0) {
                        return paymentsRepo.findUnprocessedPaymentsByIdRangeAndDateWithoutLastPaymentId(latestTransactionTime,
                                lastProcessedDateTime, lastProcessedId, Integer.parseInt(batchSize), maxProcessId);
                    } else {
                        return paymentsRepo.findUnprocessedPaymentsByIdRangeAndDateWithLastPaymentId(latestTransactionTime, lastProcessedDateTime,
                                lastProcessedId, Integer.parseInt(batchSize), processingLatestProcessedTableId, maxProcessId);
                    }
                }
            } finally {
                entityManager.clear();
            }
        });
    }
    private boolean handleEmptyBatch() {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            if (sdf.format(latestTransactionTime).equals(sdf.format(finalTransactionTime))) {
                transactionTemplate.execute(status -> {
                    latestProcessedTransactionRepo.updateStatus(1);
                    return null;
                });
                log.info("Reached final transaction date. Stopping batch processing.");
                return true;
            }
            // Check for middle final date (whole day)
            if (middleMode == 1 && sdf.format(latestTransactionTime).equals(sdf.format(middleFinalDate))) {
                log.info("Reached middle final date. Stopping batch processing.");
                return true;
            }
            log.info("Completed processing for the day {} . waiting for next day .....", latestTransactionTime);
            Calendar cal = Calendar.getInstance();
            cal.setTime(latestTransactionTime);
            cal.add(Calendar.DAY_OF_MONTH, 1);
            latestTransactionTime = cal.getTime();
            pendingResume = false;
            // Call minAndMaxProcessIdByDate directly
            this.minAndMaxProcessIdByDate(latestTransactionTime);
            return false;
        } finally {
            entityManager.clear();
        }
    }
    private void batchProcessor(List<PaymentsEntity> batch, ExecutorService executor) {
        // Maintenance window pause (02:56 - 03:02)
        LocalTime now = LocalTime.now();
        LocalTime pauseStart = LocalTime.of(2, 56);
        LocalTime pauseEnd = LocalTime.of(3, 2);

        if (!now.isBefore(pauseStart) && !now.isAfter(pauseEnd)) {
            log.warn("⏸ Pausing batch processing due to maintenance window ({} - {})", pauseStart, pauseEnd);
            try {
                long sleepMillis = Duration.between(now, pauseEnd).toMillis();
                Thread.sleep(sleepMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Sleep interrupted during maintenance window", e);
                return;
            }
        }

        if (isShuttingDown.get()) {
            log.warn("Application is shutting down, not processing batch");
            return;
        }
        PaymentsEntity last = batch.isEmpty() ? null : batch.get(batch.size() - 1);
        if (last == null) return;
        lastProcessedDateTime = last.getTransactionTime();
        lastProcessedId = last.getId();
        Map<String, List<PaymentsEntity>> grouped = groupPaymentsBySuffix(batch);
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (Map.Entry<String, List<PaymentsEntity>> entry : grouped.entrySet()) {
            final String suffix = entry.getKey();
            final List<PaymentsEntity> payments = entry.getValue();
            Semaphore suffixSemaphore = suffixSemaphores.computeIfAbsent(suffix, s -> new Semaphore(1));

            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                if (isShuttingDown.get()) return;
                try {
                    suffixSemaphore.acquire();
                    try {
                        transactionTemplate.execute(status -> {
                            try {
                                processPaymentsForSuffix(payments);
                                return null;
                            } catch (Exception e) {
                                log.error("Error processing suffix: | on line :{} | {}", suffix, Utils.getStackString(e), e);
                                status.setRollbackOnly();
                                throw e;
                            } finally {
                                entityManager.clear();
                            }
                        });
                    } catch (Exception e) {
                        log.error("Transaction failed for suffix: {}, but continuing with others | on line :{} | ", suffix, Utils.getStackString(e), e);
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Thread interrupted while processing suffix: " + suffix, e);
                } finally {
                    suffixSemaphore.release();
                }
            }, executor);
            futures.add(future);
        }

        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get();
            log.info("All payments in batch processed successfully.");
            // Update last processed record AFTER processing the batch
            updateLastProcessedRecord(lastProcessedId, lastProcessedDateTime);
            lastRecordUpdated.set(true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Batch processing interrupted | on line :{} | ", Utils.getStackString(e), e);
        } catch (ExecutionException e) {
            log.error("Error processing batch: | on line :{} | {}", Utils.getStackString(e), e.getMessage(), e.getCause());
        }
    }

    private void updateLastProcessedRecord(Integer lastProcessedId, Date lastProcessedDateTime) {
        transactionTemplate.execute(status -> {
            try {
                processingProperties.setLastProcessedId(lastProcessedId);
                processingProperties.setLastProcessedDateTime(lastProcessedDateTime);
                latestProcessedTransactionRepo.updateLastProcessedIdAndLastProcessedDateTime(lastProcessedId, lastProcessedDateTime);
                return null;
            } catch (Exception e) {
                log.error("Failed to update last processed Id and datetime", e);
                throw new RuntimeException(e);
            } finally {
                entityManager.clear();
            }
        });
    }
    private Map<String, List<PaymentsEntity>> groupPaymentsBySuffix(List<PaymentsEntity> payments) {
        return payments.stream()
                .collect(Collectors.groupingBy(p -> {
                    String msisdn = p.getServedMsisdn();
                    return msisdn.length() >= 2 ? msisdn.substring(msisdn.length() - 2) : msisdn;
                }));
    }
    // Reverted to original method
    public void minAndMaxProcessIdByDate(Date date) {
        log.info("Getting ready to process payments on date of : {}", date);
        try {
            MinMaxProcessId result = paymentsRepo.findMinAndMaxProcessIdByDate(date);
            if (result.getMinProcessId() > 0) {
                latestTransactionTime = date;
                minProcessId = result.getMinProcessId();
                maxProcessId = result.getMaxProcessId();
                lastProcessedDateTime = null;
                lastProcessedId = 0;
                // Wrap the service call in a transaction
                transactionTemplate.execute(status -> {
                    latestProcessedTransactionService.updateLatestProcessedTransactionDateAndMinAndMax(date, result.getMinProcessId(), result.getMaxProcessId());
                    return null;
                });
            }
        } catch (Exception e) {
            log.error("Failed to update latest processed transaction date and min/max", e);
            throw new RuntimeException(e);
        } finally {
            entityManager.clear();
        }
    }
    // Reverted to original method
    public void getInitialMinAndMaxProcessIdByDate(Date date) {
        try {
            Optional<LatestProcessedTransactionEntity> optionalData = latestProcessedTransactionRepo.findTopByOrderByIdAsc();
            if (optionalData.isPresent()) {
                LatestProcessedTransactionEntity latestProcessedData = optionalData.get();
                minProcessId = latestProcessedData.getMinimumId();
                maxProcessId = latestProcessedData.getMaximumId();
                lastProcessedId = latestProcessedData.getLastProcessedId();
                lastProcessedDateTime = latestProcessedData.getLastProcessedDateTime();
                processingStatusFromLatestProcessedTable = latestProcessedData.getStatus();
                processingLatestProcessedTableId = latestProcessedData.getLastPaymentTableId();
                if (latestProcessedData.getStatus() == 1) {
                    date = paymentsRepo.findMinDateTimeWhereIdIsAboveLastPaymentTableId(latestProcessedData.getLastPaymentTableId());
                    this.minAndMaxProcessIdByDate(date);
                } else {
                    //It is supposed to be true , but let set it to false for never check for duplicate, it will never happen
                    pendingResume = false;
                    date = latestProcessedData.getTransactionTime();
                }
                latestTransactionTime = date;
            } else {
                this.minAndMaxProcessIdByDate(date);
            }
        } catch (Exception e) {
            log.error("Failed to get initial min and max processId by date", e);
            throw new RuntimeException(e);
        } finally {
            entityManager.clear();
        }
    }

//    public void processPaymentsForSuffixCurrent(List<PaymentsEntity> payments) {
//        long startTime = System.currentTimeMillis();
//        String suffix = payments.isEmpty() ? "unknown" :
//                payments.get(0).getServedMsisdn().substring(Math.max(0, payments.get(0).getServedMsisdn().length() - 2));
//        try {
//            // Group payments by MSISDN
//            Map<String, List<PaymentsEntity>> paymentsByMsisdn = payments.stream()
//                    .collect(Collectors.groupingBy(PaymentsEntity::getServedMsisdn));
//            // Lists to collect entities for batch saving
//            List<CreditsEntity> creditsToUpdate = new ArrayList<>();
//            List<ProcessedPaymentEntity> processedPayments = new ArrayList<>();
//            List<ProcessedPaymentRecordEntity> paymentRecords = new ArrayList<>();
//            int totalPayments = 0;
//            int skippedPayments = 0;
//            int paymentsWithoutCredits = 0;
//            for (Map.Entry<String, List<PaymentsEntity>> entry : paymentsByMsisdn.entrySet()) {
//                String msisdn = entry.getKey();
//                List<PaymentsEntity> msisdnPayments = entry.getValue();
//                log.debug("Processing MSISDN: {} with {} payments", msisdn, msisdnPayments.size());
//                totalPayments += msisdnPayments.size();
//                int beforeCredits = creditsToUpdate.size();
//                int beforeProcessed = processedPayments.size();
//                int beforeRecords = paymentRecords.size();
//                try {
//                    processPaymentsForOneMsisdn(msisdn, msisdnPayments, creditsToUpdate, processedPayments, paymentRecords);
//                    int creditsAdded = creditsToUpdate.size() - beforeCredits;
//                    int processedAdded = processedPayments.size() - beforeProcessed;
//                    int recordsAdded = paymentRecords.size() - beforeRecords;
//
//                    if (creditsAdded == 0 && !msisdnPayments.isEmpty()) {
//                        paymentsWithoutCredits += msisdnPayments.size();
//                        log.warn("MSISDN {} has {} payments but no credits were applied", msisdn, msisdnPayments.size());
//                    }
//                    try {
//                        saveBatchesIfNeeded(creditsToUpdate, processedPayments, paymentRecords);
//                    } catch (Exception e) {
//                        log.error("Error saving batches for MSISDN {}: | {} ", msisdn, e.getMessage());
//                    }
//                } catch (Exception e) {
//                    log.error("Error processing MSISDN {}: | {}", msisdn, e.getMessage());
//                }
//            }
//            try {
//                saveRemainingBatches(creditsToUpdate, processedPayments, paymentRecords);
//            } catch (Exception e) {
//                log.error("Error saving remaining batches | on line :{} | {}",Utils.getStackString(e), e.getMessage());
//            }
//            long duration = System.currentTimeMillis() - startTime;
//            log.info("Completed processing for suffix {}: {} total payments, {} skipped, {} without credits, {} credits updated, {} processed payments, {} payment records in {} ms",
//                    suffix, totalPayments, skippedPayments, paymentsWithoutCredits, creditsToUpdate.size(), processedPayments.size(), paymentRecords.size(), duration);
//        } catch (Exception e) {
//            long duration = System.currentTimeMillis() - startTime;
//            log.error("Critical error processing payments for suffix {} after {} ms. Error | on line :{} |  {}", suffix, duration, Utils.getStackString(e), e.getMessage(), e);
//            throw new RuntimeException("Critical error processing payments for suffix: " + suffix, e);
//        }
//    }

    public void processPaymentsForSuffix(List<PaymentsEntity> payments) {
        long startTime = System.currentTimeMillis();
        String suffix = payments.isEmpty() ? "unknown" :
                payments.get(0).getServedMsisdn().substring(Math.max(0, payments.get(0).getServedMsisdn().length() - 2));
        try {
            Map<String, List<PaymentsEntity>> paymentsByMsisdn = payments.stream()
                    .collect(Collectors.groupingBy(PaymentsEntity::getServedMsisdn));

            List<CreditsEntity> creditsToUpdate = new ArrayList<>();
            List<ProcessedPaymentEntity> processedPayments = new ArrayList<>();
            List<ProcessedPaymentRecordEntity> paymentRecords = new ArrayList<>();

            int totalPayments = 0;
            int skippedPayments = 0;
            int paymentsWithoutCredits = 0;

            for (Map.Entry<String, List<PaymentsEntity>> entry : paymentsByMsisdn.entrySet()) {
                String msisdn = entry.getKey();
                List<PaymentsEntity> msisdnPayments = entry.getValue();
                totalPayments += msisdnPayments.size();

                int beforeCredits = creditsToUpdate.size();
                int beforeProcessed = processedPayments.size();
                int beforeRecords = paymentRecords.size();

                try {
                    processPaymentsForOneMsisdn(msisdn, msisdnPayments, creditsToUpdate, processedPayments, paymentRecords);
                    int creditsAdded = creditsToUpdate.size() - beforeCredits;
                    int processedAdded = processedPayments.size() - beforeProcessed;
                    int recordsAdded = paymentRecords.size() - beforeRecords;

                    if (creditsAdded == 0 && !msisdnPayments.isEmpty()) {
                        paymentsWithoutCredits += msisdnPayments.size();
                        log.warn("MSISDN {} has {} payments but no credits were applied", msisdn, msisdnPayments.size());
                    }
                    try {
                        if (creditsAdded > 100 || processedAdded > 100 || recordsAdded > 100) {
                            saveBatchesIfNeeded(creditsToUpdate, processedPayments, paymentRecords);
                        }
                    } catch (Exception e) {
                        log.error("Error saving intermediate batches for MSISDN {}: {}", msisdn, e.getMessage());
                    }

                } catch (Exception e) {
                    log.error("Error processing MSISDN {}: {}", msisdn, e.getMessage());
                }
            }
            if (!creditsToUpdate.isEmpty() || !processedPayments.isEmpty() || !paymentRecords.isEmpty()) {
                try {
                    saveBatchesIfNeeded(creditsToUpdate, processedPayments, paymentRecords);
                } catch (Exception e) {
                    log.error("CRITICAL: Error saving final batches for suffix {}: {}", suffix, e.getMessage());
                    throw e;
                }
            }
            long duration = System.currentTimeMillis() - startTime;
            log.info("Completed processing for suffix {}: {} total payments, {} skipped, {} without credits in {} ms",
                    suffix, totalPayments, skippedPayments, paymentsWithoutCredits, duration);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Critical error processing payments for suffix {} after {} ms. Error: {}",
                    suffix, duration, e.getMessage(), e);
            throw new RuntimeException("Critical error processing payments for suffix: " + suffix, e);
        }
    }
    @Transactional()
    public void processPaymentsForOneMsisdn(String msisdn, List<PaymentsEntity> payments,
                                            List<CreditsEntity> creditsToUpdate,
                                            List<ProcessedPaymentEntity> processedPayments,
                                            List<ProcessedPaymentRecordEntity> paymentRecords) {
        List<CreditsEntity> availableCredits = new ArrayList<>(creditsRepo.findCreditByMsisdn(subscriberHelper.getNationalFormat(msisdn),lastProcessedDateTime));
        int processedCount = 0;
        int skippedCount = 0;
        for (PaymentsEntity payment : payments) {
            Integer isProcessed = 0;
            if (pendingResume) {
                isProcessed = processedPaymentRepo.checkIfPaymentIsAlreadyProcessed(payment.getId());
            }
            if (isProcessed > 0) {
                skippedCount++;
                continue;
            }
            processedCount++;
            if (payment.getAccountBalanceAfter() != null
                    && payment.getAccountBalanceBefore() != null
                    && payment.getTransactionAmount() > 0
                    && payment.getAccountBalanceBefore() > payment.getAccountBalanceAfter()) {

                processOnePayment(payment, availableCredits, creditsToUpdate, processedPayments, paymentRecords);
            }
        }
        log.debug("Completed MSISDN {}: {} payments processed, {} skipped", msisdn, processedCount, skippedCount);
    }



    private void saveBatchesIfNeeded(
            List<CreditsEntity> creditsToUpdate,
            List<ProcessedPaymentEntity> processedPayments,
            List<ProcessedPaymentRecordEntity> paymentRecords) {

        if (!creditsToUpdate.isEmpty()) {
            try {
                processedPaymentService.batchUpdateSubscriberAdvance(new ArrayList<>(creditsToUpdate));
                creditsToUpdate.clear();
            } catch (Exception e) {
                log.error("Error updating subscriber advances: {}", e.getMessage(), e);
            }
        }

        if (!processedPayments.isEmpty()) {
            try {
                processedPaymentService.batchUpsertProcessedPayments(new ArrayList<>(processedPayments));
                processedPayments.clear();
            } catch (Exception e) {
                log.error("Error saving processed payments: {}", e.getMessage(), e);
            }
        }

        if (!paymentRecords.isEmpty()) {
            try {
                processedPaymentService.batchUpsertProcessedPaymentRecords(new ArrayList<>(paymentRecords));
                paymentRecords.clear();
            } catch (Exception e) {
                log.error("Error saving processed payment records: {}", e.getMessage(), e);
            }
        }

        entityManager.clear();
    }



    private boolean shouldSkipCredit(PaymentsEntity payment, CreditsEntity credit) {
        if (payment.getTransactionTime().before(credit.getAdvanceDatetime())) {
            return true;
        }
        return credit.getPaymentStatus() != null && credit.getPaymentStatus() == 2;
    }
    private void processOnePayment(PaymentsEntity payment,
                                   List<CreditsEntity> availableCredits,
                                   List<CreditsEntity> creditsToUpdate,
                                   List<ProcessedPaymentEntity> processedPayments,
                                   List<ProcessedPaymentRecordEntity> paymentRecords) {
        double remainingPayment = payment.getTransactionAmount();
        double balanceAfter = payment.getAccountBalanceAfter();

        log.info("----start processing: Payment ID: {}, MSISDN: {}, Transaction Amount: {}, Balance After: {} ----",
                payment.getId(), payment.getServedMsisdn(), payment.getTransactionAmount(), balanceAfter);

        log.info("--------Applied to the following Advances--------");

        ProcessedPaymentEntity processedPayment = createProcessedPayment(payment);
        processedPayments.add(processedPayment);

        int creditsApplied = 0;
        double totalApplied = 0.0;

        for (CreditsEntity credit : availableCredits) {
            if (shouldSkipCredit(payment, credit)) {
                continue;
            }
            creditsApplied++;

            double creditAmountBefore = credit.getPaymentAmount() != null ? credit.getPaymentAmount() : 0;


            PaymentResult result = applyPaymentToCredit(payment, credit, remainingPayment, balanceAfter, creditsToUpdate, paymentRecords);

            remainingPayment = result.remainingPayment;
            balanceAfter = result.balanceAfter;

            double creditAmountAfter = credit.getPaymentAmount();
            double appliedAmount = creditAmountAfter - creditAmountBefore;
            totalApplied += appliedAmount;

            if (credit.getPaymentStatus() == 1 && remainingPayment <= 0) {
                break;
            }
        }

        if (creditsApplied == 0) {
            log.warn("Payment without credits applied: Payment ID: {}, MSISDN: {}, Amount: {}, Balance After: {}",
                    payment.getId(), payment.getServedMsisdn(), payment.getTransactionAmount(), balanceAfter);
        }
    }

    private PaymentResult applyPaymentToCredit(PaymentsEntity payment,
                                               CreditsEntity credit,
                                               double remainingPayment,
                                               double balanceAfter,
                                               List<CreditsEntity> creditsToUpdate,
                                               List<ProcessedPaymentRecordEntity> paymentRecords) {
        double totalCredit = credit.TotalCredit();
        double currentlyPaid = credit.getPaymentAmount() != null ? credit.getPaymentAmount() : 0;
        double remainingCreditAmount = totalCredit - currentlyPaid;
        double appliedAmount = 0.0;

        ProcessedPaymentRecordEntity record = createPaymentRecord(
                payment, credit, totalCredit, currentlyPaid, remainingCreditAmount, new Date()
        );
        String statusBefore = credit.getPaymentStatus() != null ? credit.getPaymentStatus().toString() : null;
        if (balanceAfter > 0) {
            if (remainingCreditAmount > balanceAfter) {
                appliedAmount = remainingCreditAmount - balanceAfter;
                credit.setPaymentStatus(1);
                credit.setPaymentAmount(currentlyPaid + appliedAmount);
                remainingPayment -= appliedAmount;
                balanceAfter = 0.0;

                credit.setPaymentDatetime(payment.getTransactionTime());

            } else {
                balanceAfter -= remainingCreditAmount;
            }
        } else if (balanceAfter == 0) {
            appliedAmount = remainingCreditAmount;
            credit.setPaymentAmount(totalCredit);
            credit.setPaymentStatus(2);
            remainingPayment -= appliedAmount;

            credit.setPaymentDatetime(payment.getTransactionTime());

        } else if (remainingPayment >= remainingCreditAmount) {
            appliedAmount = remainingCreditAmount;
            credit.setPaymentAmount(totalCredit);
            credit.setPaymentStatus(2);
            remainingPayment -= appliedAmount;

            credit.setPaymentDatetime(payment.getTransactionTime());

        } else {
            appliedAmount = remainingPayment;
            credit.setPaymentAmount(currentlyPaid + appliedAmount);
            credit.setPaymentStatus(1);

            credit.setPaymentDatetime(payment.getTransactionTime());
        }

        record.setPaidAmount(appliedAmount);
        record.setStatusAfterPayment(credit.getPaymentStatus());
        record.setAmountSource(remainingPayment < 0 ? 0 : 1);

        if (creditsToUpdate.stream().noneMatch(c -> c.getId().equals(credit.getId()))) {
            creditsToUpdate.add(credit);
        }

        if (!paymentRecords.contains(record)) {
            paymentRecords.add(record);
        }
        String statusAfter = credit.getPaymentStatus() == 2 ? "Full paid" :
                credit.getPaymentStatus() == 0 ? "Not paid" :
                        credit.getPaymentStatus() == 101 ? "Bad debt" :
                                "Partial paid";

        log.info("MSISDN: {}, Advance ID: {}, Total Advance: {}, Previously Paid: {}, " +
                        "Remaining Before: {}, Status Before: {}, Status After: {}", payment.getServedMsisdn(),
                credit.getId(), totalCredit, currentlyPaid, remainingCreditAmount,
                statusBefore, statusAfter);
        return new PaymentResult(remainingPayment < 0 ? 1 : remainingPayment, balanceAfter);
    }

    private ProcessedPaymentRecordEntity createPaymentRecord(PaymentsEntity payment,
                                                             CreditsEntity credit,
                                                             double totalCredit,
                                                             double currentlyPaid,
                                                             double remainingCreditAmount,
                                                             Date processedAt) {
        ProcessedPaymentRecordEntity record = new ProcessedPaymentRecordEntity();
        record.setProcessId(payment.getId());
        record.setSubscriberAdvanceId(credit.getId());
        record.setTotalCredit(totalCredit);
        record.setPreviouslyPaid(currentlyPaid);
        record.setRemainingCreditBefore(remainingCreditAmount);
        record.setProcessedAt(processedAt);
        return record;
    }
    private ProcessedPaymentEntity createProcessedPayment(PaymentsEntity payment) {
        ProcessedPaymentEntity processed = new ProcessedPaymentEntity();
        processed.setProcessId(payment.getId());
        processed.setServedMsisdn(payment.getServedMsisdn());
        processed.setProcessedAmount(payment.getTransactionAmount());
        processed.setProcessTime(new Date());
        return processed;
    }
}