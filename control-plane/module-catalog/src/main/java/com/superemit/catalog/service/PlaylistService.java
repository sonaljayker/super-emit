package com.superemit.catalog.service;

import com.superemit.catalog.domain.PlaylistEntity;
import com.superemit.catalog.domain.PlaylistItemEntity;
import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.repository.PlaylistItemRepository;
import com.superemit.catalog.repository.PlaylistRepository;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.common.api.ApiException;
import lombok.RequiredArgsConstructor;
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
public class PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final PlaylistItemRepository playlistItemRepository;
    private final VideoRepository videoRepository;

    @Transactional
    public PlaylistDto createPlaylist(UUID userId, String title, String description, String visibility) {
        PlaylistEntity playlist = new PlaylistEntity();
        playlist.setOwnerUserId(userId);
        playlist.setTitle(title.trim());
        playlist.setDescription(description);
        playlist.setVisibility(normalizeVisibility(visibility));
        playlistRepository.save(playlist);
        return PlaylistDto.from(playlist, 0);
    }

    @Transactional(readOnly = true)
    public List<PlaylistDto> listMine(UUID userId) {
        return playlistRepository.findByOwnerUserIdOrderByCreatedAtDesc(userId).stream()
                .map(p -> PlaylistDto.from(p, playlistItemRepository.countByPlaylistId(p.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PlaylistDetailDto getPlaylist(UUID playlistId, UUID viewerUserIdOrNull) {
        PlaylistEntity playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Playlist not found: " + playlistId));

        if ("PRIVATE".equals(playlist.getVisibility())
                && !playlist.getOwnerUserId().equals(viewerUserIdOrNull)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This playlist is private");
        }

        List<PlaylistItemEntity> items = playlistItemRepository.findByPlaylistIdOrderByPositionAsc(playlistId);
        List<UUID> videoIds = items.stream().map(PlaylistItemEntity::getVideoId).toList();
        Map<UUID, VideoEntity> videosById = videoIds.isEmpty()
                ? Map.of()
                : videoRepository.findAllById(videoIds).stream()
                        .filter(v -> !"DELETED".equals(v.getStatus()))
                        .collect(Collectors.toMap(VideoEntity::getId, Function.identity()));

        List<VideoService.VideoDto> videos = items.stream()
                .map(item -> videosById.get(item.getVideoId()))
                .filter(v -> v != null)
                .map(VideoService.VideoDto::from)
                .toList();

        return new PlaylistDetailDto(PlaylistDto.from(playlist, videos.size()), videos);
    }

    @Transactional
    public PlaylistDetailDto addVideo(UUID playlistId, UUID userId, UUID videoId) {
        PlaylistEntity playlist = requireOwned(playlistId, userId);
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        if (playlistItemRepository.findByPlaylistIdAndVideoId(playlistId, video.getId()).isEmpty()) {
            int nextPos = (int) playlistItemRepository.countByPlaylistId(playlistId);
            PlaylistItemEntity item = new PlaylistItemEntity();
            item.setPlaylistId(playlistId);
            item.setVideoId(video.getId());
            item.setPosition(nextPos);
            playlistItemRepository.save(item);
        }
        return getPlaylist(playlist.getId(), userId);
    }

    @Transactional
    public PlaylistDetailDto removeVideo(UUID playlistId, UUID userId, UUID videoId) {
        requireOwned(playlistId, userId);
        playlistItemRepository.findByPlaylistIdAndVideoId(playlistId, videoId)
                .ifPresent(playlistItemRepository::delete);
        return getPlaylist(playlistId, userId);
    }

    @Transactional
    public void deletePlaylist(UUID playlistId, UUID userId) {
        PlaylistEntity playlist = requireOwned(playlistId, userId);
        playlistRepository.delete(playlist);
    }

    private PlaylistEntity requireOwned(UUID playlistId, UUID userId) {
        PlaylistEntity playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Playlist not found: " + playlistId));
        if (!playlist.getOwnerUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not own this playlist");
        }
        return playlist;
    }

    private static String normalizeVisibility(String visibility) {
        if (visibility == null || visibility.isBlank()) {
            return "PUBLIC";
        }
        String upper = visibility.trim().toUpperCase();
        if (!"PUBLIC".equals(upper) && !"PRIVATE".equals(upper) && !"UNLISTED".equals(upper)) {
            return "PUBLIC";
        }
        return upper;
    }

    public record PlaylistDto(
            UUID id,
            UUID ownerUserId,
            String title,
            String description,
            String visibility,
            long itemCount,
            Instant createdAt
    ) {
        public static PlaylistDto from(PlaylistEntity p, long itemCount) {
            return new PlaylistDto(
                    p.getId(), p.getOwnerUserId(), p.getTitle(), p.getDescription(),
                    p.getVisibility(), itemCount, p.getCreatedAt()
            );
        }
    }

    public record PlaylistDetailDto(PlaylistDto playlist, List<VideoService.VideoDto> videos) {
    }
}
