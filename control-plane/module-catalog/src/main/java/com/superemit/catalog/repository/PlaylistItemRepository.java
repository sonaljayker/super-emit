package com.superemit.catalog.repository;

import com.superemit.catalog.domain.PlaylistItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlaylistItemRepository extends JpaRepository<PlaylistItemEntity, UUID> {
    List<PlaylistItemEntity> findByPlaylistIdOrderByPositionAsc(UUID playlistId);
    Optional<PlaylistItemEntity> findByPlaylistIdAndVideoId(UUID playlistId, UUID videoId);
    long countByPlaylistId(UUID playlistId);
}
