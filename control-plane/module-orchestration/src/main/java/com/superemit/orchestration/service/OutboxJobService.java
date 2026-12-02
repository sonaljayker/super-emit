package com.superemit.orchestration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.superemit.orchestration.domain.MediaJobEntity;
import com.superemit.orchestration.repository.MediaJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OutboxJobService {

    public static final String TOPIC_VOD_JOBS = "media.vod.jobs";
    private static final Logger log = LoggerFactory.getLogger(OutboxJobService.class);

    private final MediaJobRepository jobRepository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxJobService(
            MediaJobRepository jobRepository,
            ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Autowired(required = false) KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.jobRepository = jobRepository;
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public MediaJobEntity enqueueVodTranscode(UUID videoId, String rawStorageKey) {
        MediaJobEntity job = new MediaJobEntity();
        job.setJobType("VOD_TRANSCODE");
        job.setTargetId(videoId);
        job.setStatus("QUEUED");
        job.setPayloadJson(toJson(Map.of(
                "videoId", videoId.toString(),
                "rawStorageKey", rawStorageKey
        )));
        return jobRepository.save(job);
    }

    @Scheduled(fixedDelay = 2000)
    @Transactional
    @ConditionalOnProperty(name = "superemit.kafka.enabled", havingValue = "true", matchIfMissing = true)
    public void publishPendingOutboxJobs() {
        if (kafkaTemplate == null) {
            return;
        }
        List<MediaJobEntity> pending = jobRepository.findTop20ByPublishedAtIsNullOrderByCreatedAtAsc();
        for (MediaJobEntity job : pending) {
            try {
                kafkaTemplate.send(TOPIC_VOD_JOBS, job.getTargetId().toString(), job.getPayloadJson()).get();
                job.setPublishedAt(Instant.now());
                job.setStatus("RUNNING");
                jobRepository.save(job);
            } catch (Exception ex) {
                job.setAttempts(job.getAttempts() + 1);
                job.setErrorMessage(ex.getMessage());
                if (job.getAttempts() >= job.getMaxAttempts()) {
                    job.setStatus("DLQ");
                    job.setPublishedAt(Instant.now());
                }
                jobRepository.save(job);
                log.warn("Failed to publish job {} to Kafka: {}", job.getId(), ex.getMessage());
            }
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize job payload", e);
        }
    }
}
