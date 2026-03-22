package com.paymentplatform.reconciliation.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final S3Client s3Client;

    @Value("${reconciliation.s3.bucket:payment-platform-reconciliation}")
    private String bucketName;

    public void generateReport(List<ReconciliationRecord> records, Map<UUID, BigDecimal> netPositions) {
        String date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        String key = String.format("reports/%s/reconciliation-%s.csv", date, System.currentTimeMillis());

        StringBuilder csv = new StringBuilder();
        csv.append("transactionId,sourceAccountId,targetAccountId,amount,currency,settledAt\n");
        for (ReconciliationRecord record : records) {
            csv.append(String.format("%s,%s,%s,%s,%s,%s\n",
                    record.getTransactionId(),
                    record.getSourceAccountId(),
                    record.getTargetAccountId(),
                    record.getAmount().toPlainString(),
                    record.getCurrency(),
                    record.getSettledAt()));
        }

        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType("text/csv")
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromString(csv.toString()));
            log.info("Reconciliation report uploaded: s3://{}/{}", bucketName, key);
        } catch (Exception e) {
            log.error("Failed to upload reconciliation report: {}", e.getMessage());
            // In production, this would trigger an alert; for now, log the error
        }
    }
}
