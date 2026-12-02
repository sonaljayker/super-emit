package com.superemit.catalog.repository;

import com.superemit.catalog.domain.VideoLikeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VideoLikeRepository extends JpaRepository<VideoLikeEntity, UUID> {
    Optional<VideoLikeEntity> findByVideoIdAndUserId(UUID videoId, UUID userId);
    long countByVideoIdAndReaction(UUID videoId, String reaction);
}
