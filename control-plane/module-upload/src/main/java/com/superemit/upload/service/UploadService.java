package com.superemit.upload.service;

import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.channel.service.ChannelService;
import com.superemit.common.api.ApiException;
import com.superemit.orchestration.domain.MediaJobEntity;
import com.superemit.orchestration.service.OutboxJobService;
import com.superemit.upload.config.S3Properties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UploadService {

    private final VideoRepository videoRepository;
    private final ChannelService channelService;
    private final S3StorageService s3StorageService;
    private final OutboxJobService outboxJobService;
    private final S3Properties s3Properties;

    public UploadService(
            VideoRepository videoRepository,
            ChannelService channelService,
            S3StorageService s3StorageService,
            OutboxJobService outboxJobService,
            S3Properties s3Properties
    ) {
        this.videoRepository = videoRepository;
        this.channelService = channelService;
        this.s3StorageService = s3StorageService;
        this.outboxJobService = outboxJobService;
        this.s3Properties = s3Properties;
    }

    @Transactional
    public InitiateUploadResult initiateUpload(
            UUID userId,
            UUID channelId,
            String title,
            String description,
            String filename,
            String contentType,
            List<String> tags,
            String visibility
    ) {
        channelService.requireOwnedChannel(channelId, userId);

        UUID videoId = UUID.randomUUID();
        String safeExt = extractExtension(filename);
        String rawKey = "raw/" + videoId + "/" + UUID.randomUUID() + safeExt;

        VideoEntity video = new VideoEntity();
        video.setId(videoId);
        video.setChannelId(channelId);
        video.setTitle(title.trim());
        video.setDescription(description);
        video.setStatus("UPLOAD_INITIATED");
        video.setVisibility(visibility != null && !visibility.isBlank() ? visibility.toUpperCase() : "PUBLIC");
        video.setRawStorageKey(rawKey);
        if (tags != null) {
            video.setTagsCsv(String.join(",", tags));
        }
        videoRepository.save(video);

        String mime = (contentType != null && !contentType.isBlank()) ? contentType : "video/mp4";
        String uploadUrl = s3StorageService.presignRawUpload(rawKey, mime);
        return new InitiateUploadResult(videoId, rawKey, uploadUrl);
    }

    @Transactional
    public CompleteUploadResult completeUpload(UUID userId, UUID videoId) {
        VideoEntity video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));
        channelService.requireOwnedChannel(video.getChannelId(), userId);

        if (s3Properties.isVerifyObjectOnComplete()) {
            try {
                s3StorageService.headRawObject(video.getRawStorageKey());
            } catch (Exception ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded object not found in storage: " + video.getRawStorageKey());
            }
        }

        video.setStatus("PROCESSING");
        videoRepository.save(video);
        MediaJobEntity job = outboxJobService.enqueueVodTranscode(video.getId(), video.getRawStorageKey());
        return new CompleteUploadResult(video.getId(), job.getId(), video.getStatus());
    }

    private static String extractExtension(String filename) {
        if (filename == null) {
            return ".mp4";
        }
        int dot = filename.lastIndexOf('.');
        if (dot >= 0 && dot < filename.length() - 1) {
            String ext = filename.substring(dot).replaceAll("[^a-zA-Z0-9.]", "");
            if (!ext.isEmpty() && ext.length() <= 10) {
                return ext.toLowerCase();
            }
        }
        return ".mp4";
    }

    public record InitiateUploadResult(UUID videoId, String rawStorageKey, String uploadUrl) {
    }

    public record CompleteUploadResult(UUID videoId, UUID jobId, String status) {
    }
}
