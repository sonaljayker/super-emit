package com.superemit.catalog.service;

import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.domain.VideoRenditionEntity;
import com.superemit.catalog.repository.VideoRenditionRepository;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.channel.domain.ChannelEntity;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.channel.service.ChannelService;
import com.superemit.channel.service.SubscriptionService;
import com.superemit.common.api.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class VideoService {

    private final VideoRepository videoRepository;
    private final VideoRenditionRepository renditionRepository;
    private final ChannelService channelService;
    private final ChannelRepository channelRepository;
    private final SubscriptionService subscriptionService;
    private final WatchHistoryService watchHistoryService;

    public VideoService(
            VideoRepository videoRepository,
            VideoRenditionRepository renditionRepository,
            ChannelService channelService,
            ChannelRepository channelRepository,
            SubscriptionService subscriptionService,
            WatchHistoryService watchHistoryService
    ) {
        this.videoRepository = videoRepository;
        this.renditionRepository = renditionRepository;
        this.channelService = channelService;
        this.channelRepository = channelRepository;
        this.subscriptionService = subscriptionService;
        this.watchHistoryService = watchHistoryService;
    }

    @Transactional(readOnly = true)
    public VideoDetailDto getVideo(UUID videoId) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));
        List<RenditionDto> renditions = renditionRepository.findByVideoIdOrderByHeightDesc(videoId).stream()
                .map(RenditionDto::from)
                .toList();
        return VideoDetailDto.from(video, renditions);
    }

    @Transactional
    public VideoDto updateVideo(UUID videoId, UUID userId, String title, String description, List<String> tags, String visibility) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));
        channelService.requireOwnedChannel(video.getChannelId(), userId);

        if (title != null && !title.isBlank()) {
            video.setTitle(title.trim());
        }
        if (description != null) {
            video.setDescription(description);
        }
        if (tags != null) {
            video.setTagsCsv(String.join(",", tags));
        }
        if (visibility != null && !visibility.isBlank()) {
            video.setVisibility(visibility.toUpperCase());
        }
        videoRepository.save(video);
        return VideoDto.from(video);
    }

    @Transactional
    public void deleteVideo(UUID videoId, UUID userId) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));
        channelService.requireOwnedChannel(video.getChannelId(), userId);
        video.setStatus("DELETED");
        videoRepository.save(video);
    }

    @Transactional(readOnly = true)
    public List<VideoDto> homeFeed(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return videoRepository.findByStatusAndVisibilityOrderByPublishedAtDesc("READY", "PUBLIC", PageRequest.of(0, safeLimit))
                .stream()
                .map(VideoDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VideoDto> trendingFeed(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return videoRepository.findTrendingVideos(PageRequest.of(0, safeLimit))
                .stream()
                .map(VideoDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VideoDto> subscriptionsFeed(UUID userId, int limit) {
        List<UUID> channelIds = subscriptionService.listSubscribedChannelIds(userId);
        if (channelIds.isEmpty()) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return videoRepository.findByChannelIdInAndStatusAndVisibilityOrderByPublishedAtDesc(
                        channelIds, "READY", "PUBLIC", PageRequest.of(0, safeLimit))
                .stream()
                .map(VideoDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VideoDto> channelVideos(UUID channelId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return videoRepository.findByChannelIdAndStatusAndVisibilityOrderByPublishedAtDesc(
                        channelId, "READY", "PUBLIC", PageRequest.of(0, safeLimit))
                .stream()
                .map(VideoDto::from)
                .toList();
    }

    @Transactional
    public long recordView(UUID videoId, UUID userIdOrNull) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));
        video.setViewCount(video.getViewCount() + 1);
        videoRepository.save(video);
        if (userIdOrNull != null) {
            watchHistoryService.recordWatch(userIdOrNull, videoId, 0);
        }
        return video.getViewCount();
    }

    @Transactional(readOnly = true)
    public List<VideoDto> studioVideos(UUID userId) {
        List<UUID> channelIds = channelRepository.findByOwnerUserId(userId).stream()
                .map(ChannelEntity::getId)
                .toList();
        if (channelIds.isEmpty()) {
            return List.of();
        }
        return videoRepository.findByChannelIdInAndStatusNotOrderByCreatedAtDesc(channelIds, "DELETED")
                .stream()
                .map(VideoDto::from)
                .toList();
    }

    private static List<String> parseTags(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public record RenditionDto(String resolution, int width, int height, int bitrateBps, String playlistUrl) {
        public static RenditionDto from(VideoRenditionEntity e) {
            return new RenditionDto(e.getResolution(), e.getWidth(), e.getHeight(), e.getBitrateBps(), e.getPlaylistUrl());
        }
    }

    public record VideoDto(
            UUID id,
            UUID channelId,
            String title,
            String description,
            String status,
            String visibility,
            String hlsMasterUrl,
            String thumbnailUrl,
            Integer durationSeconds,
            long viewCount,
            long likeCount,
            long commentCount,
            List<String> tags,
            Instant publishedAt,
            Instant createdAt
    ) {
        public static VideoDto from(VideoEntity v) {
            return new VideoDto(
                    v.getId(), v.getChannelId(), v.getTitle(), v.getDescription(), v.getStatus(), v.getVisibility(),
                    v.getHlsMasterUrl(), v.getThumbnailUrl(), v.getDurationSeconds(), v.getViewCount(), v.getLikeCount(),
                    v.getCommentCount(), parseTags(v.getTagsCsv()), v.getPublishedAt(), v.getCreatedAt()
            );
        }
    }

    public record VideoDetailDto(VideoDto video, List<RenditionDto> renditions) {
        public static VideoDetailDto from(VideoEntity v, List<RenditionDto> renditions) {
            return new VideoDetailDto(VideoDto.from(v), renditions);
        }
    }
}
