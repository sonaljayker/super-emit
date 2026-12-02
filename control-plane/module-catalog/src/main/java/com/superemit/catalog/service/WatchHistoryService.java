package com.superemit.catalog.service;

import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.domain.WatchHistoryEntity;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.catalog.repository.WatchHistoryRepository;
import com.superemit.common.api.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WatchHistoryService {

    private final WatchHistoryRepository watchHistoryRepository;
    private final VideoRepository videoRepository;

    @Transactional
    public void recordWatch(UUID userId, UUID videoId, int progressSeconds) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        WatchHistoryEntity entry = watchHistoryRepository.findByUserIdAndVideoId(userId, video.getId())
                .orElseGet(() -> {
                    WatchHistoryEntity created = new WatchHistoryEntity();
                    created.setUserId(userId);
                    created.setVideoId(video.getId());
                    return created;
                });
        entry.setProgressSeconds(Math.max(0, progressSeconds));
        entry.setWatchedAt(Instant.now());
        watchHistoryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<WatchHistoryItemDto> listHistory(UUID userId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<WatchHistoryEntity> entries = watchHistoryRepository.findByUserIdOrderByWatchedAtDesc(
                userId, PageRequest.of(0, safeLimit));
        if (entries.isEmpty()) {
            return List.of();
        }
        List<UUID> videoIds = entries.stream().map(WatchHistoryEntity::getVideoId).toList();
        Map<UUID, VideoEntity> videosById = videoRepository.findAllById(videoIds).stream()
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .collect(Collectors.toMap(VideoEntity::getId, Function.identity()));

        return entries.stream()
                .map(e -> {
                    VideoEntity video = videosById.get(e.getVideoId());
                    if (video == null) return null;
                    return new WatchHistoryItemDto(VideoService.VideoDto.from(video), e.getProgressSeconds(), e.getWatchedAt());
                })
                .filter(item -> item != null)
                .toList();
    }

    @Transactional
    public void removeEntry(UUID userId, UUID videoId) {
        watchHistoryRepository.findByUserIdAndVideoId(userId, videoId)
                .ifPresent(watchHistoryRepository::delete);
    }

    @Transactional
    public void clearHistory(UUID userId) {
        watchHistoryRepository.deleteByUserId(userId);
    }

    public record WatchHistoryItemDto(VideoService.VideoDto video, int progressSeconds, Instant watchedAt) {
    }
}
