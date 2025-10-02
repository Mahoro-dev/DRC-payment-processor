package com.comza.payer.component;

import com.comza.payer.service.PaymentProcessingService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupRunner implements CommandLineRunner {

    private final PaymentProcessingService processingService;

    // Constructor injection ensures Spring can wire the bean correctly
    public StartupRunner(PaymentProcessingService processingService) {
        this.processingService = processingService;
    }

    @Override
    public void run(String... args) {
        try {
            processingService.runBatchProcessing();
        } catch (Exception e) {
            System.err.println("Error running batch processing: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
