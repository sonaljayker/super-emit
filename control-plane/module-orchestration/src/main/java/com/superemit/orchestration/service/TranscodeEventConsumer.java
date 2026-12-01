package com.superemit.orchestration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.domain.VideoRenditionEntity;
import com.superemit.catalog.repository.VideoRenditionRepository;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.orchestration.repository.MediaJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class TranscodeEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TranscodeEventConsumer.class);

    private final VideoRepository videoRepository;
    private final VideoRenditionRepository renditionRepository;
    private final MediaJobRepository jobRepository;
    private final ObjectMapper objectMapper;

    public TranscodeEventConsumer(
            VideoRepository videoRepository,
            VideoRenditionRepository renditionRepository,
            MediaJobRepository jobRepository,
            ObjectMapper objectMapper
    ) {
        this.videoRepository = videoRepository;
        this.renditionRepository = renditionRepository;
        this.jobRepository = jobRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "media.vod.events", groupId = "super-emit-control-plane")
    @Transactional
    public void onTranscodeEvent(String message) {
        try {
            VideoTranscodedEvent event = objectMapper.readValue(message, VideoTranscodedEvent.class);
            VideoEntity video = videoRepository.findById(event.videoId()).orElse(null);
            if (video == null) {
                return;
            }
            if (event.success()) {
                video.setHlsMasterUrl(event.hlsMasterUrl());
                video.setThumbnailUrl(event.thumbnailUrl());
                video.setDurationSeconds(event.durationSeconds());
                video.setStatus("READY");
                if (video.getPublishedAt() == null) {
                    video.setPublishedAt(Instant.now());
                }
                videoRepository.save(video);

                if (event.renditions() != null) {
                    for (RenditionInfo r : event.renditions()) {
                        VideoRenditionEntity entity = new VideoRenditionEntity();
                        entity.setVideoId(video.getId());
                        entity.setResolution(r.resolution());
                        entity.setWidth(r.width());
                        entity.setHeight(r.height());
                        entity.setBitrateBps(r.bitrateBps());
                        entity.setPlaylistUrl(r.playlistUrl());
                        renditionRepository.save(entity);
                    }
                }
                jobRepository.findByTargetIdOrderByCreatedAtDesc(video.getId()).stream()
                        .findFirst()
                        .ifPresent(j -> {
                            j.setStatus("COMPLETED");
                            jobRepository.save(j);
                        });
            } else {
                video.setStatus("FAILED");
                videoRepository.save(video);
                jobRepository.findByTargetIdOrderByCreatedAtDesc(video.getId()).stream()
                        .findFirst()
                        .ifPresent(j -> {
                            j.setStatus("FAILED");
                            j.setErrorMessage(event.errorMessage());
                            jobRepository.save(j);
                        });
            }
        } catch (Exception ex) {
            log.error("Failed to process transcode event: {}", ex.getMessage(), ex);
        }
    }

    public record RenditionInfo(String resolution, int width, int height, int bitrateBps, String playlistUrl) {
    }

    public record VideoTranscodedEvent(
            UUID videoId,
            boolean success,
            String hlsMasterUrl,
            String thumbnailUrl,
            Integer durationSeconds,
            List<RenditionInfo> renditions,
            String errorMessage
    ) {
    }
}
