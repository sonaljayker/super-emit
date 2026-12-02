package com.superemit.catalog.repository;

import com.superemit.catalog.domain.WatchHistoryEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WatchHistoryRepository extends JpaRepository<WatchHistoryEntity, UUID> {
    List<WatchHistoryEntity> findByUserIdOrderByWatchedAtDesc(UUID userId, Pageable pageable);
    Optional<WatchHistoryEntity> findByUserIdAndVideoId(UUID userId, UUID videoId);
    void deleteByUserId(UUID userId);
}
