package com.superemit.catalog.repository;

import com.superemit.catalog.domain.VideoEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VideoRepository extends JpaRepository<VideoEntity, UUID> {
    List<VideoEntity> findByStatusAndVisibilityOrderByPublishedAtDesc(String status, String visibility, Pageable pageable);
    List<VideoEntity> findByChannelIdInAndStatusNotOrderByCreatedAtDesc(List<UUID> channelIds, String excludedStatus);
}
