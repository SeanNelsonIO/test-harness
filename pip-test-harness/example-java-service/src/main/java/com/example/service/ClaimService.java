package com.example.service;

import com.example.service.model.Claim;
import com.example.service.model.ClaimEvent;
import com.example.service.model.ClaimRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${downstream.base-url}")
    private String downstreamBaseUrl;

    public ClaimService(ClaimRepository claimRepository,
                        KafkaTemplate<String, String> kafkaTemplate,
                        RestTemplate restTemplate,
                        ObjectMapper objectMapper) {
        this.claimRepository = claimRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public ResponseEntity<String> getClaim(String claimantId) {
        try {
            String url = downstreamBaseUrl + "/claim/" + claimantId;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
        } catch (org.springframework.web.client.HttpClientErrorException.NotFound e) {
            return ResponseEntity.notFound().build();
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }

    public Claim createClaim(ClaimRequest request, Map<String, String> headers) throws Exception {
        String testId = headers.get("x-test-id");
        String correlationId = headers.get("x-correlation-id");

        Claim claim = Claim.builder()
                .claimantId(request.getClaimantId())
                .status("SUBMITTED")
                .testId(testId)
                .build();

        Claim saved = claimRepository.save(claim);

        ClaimEvent event = ClaimEvent.builder()
                .claimId(saved.getId())
                .claimantId(saved.getClaimantId())
                .status(saved.getStatus())
                .eventType("CLAIM_SUBMITTED")
                .build();

        String eventJson = objectMapper.writeValueAsString(event);

        RecordHeaders kafkaHeaders = new RecordHeaders();
        if (testId != null) kafkaHeaders.add("X-Test-Id", testId.getBytes());
        if (correlationId != null) kafkaHeaders.add("X-Correlation-Id", correlationId.getBytes());
        if (request.getClaimantId() != null) {
            kafkaHeaders.add("X-Claimant-Id", request.getClaimantId().getBytes());
        }

        ProducerRecord<String, String> record = new ProducerRecord<>(
                "claim-events", null, saved.getClaimantId(), eventJson, kafkaHeaders);
        kafkaTemplate.send(record).get();

        return saved;
    }
}
