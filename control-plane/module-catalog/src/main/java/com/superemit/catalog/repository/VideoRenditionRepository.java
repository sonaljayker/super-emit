package com.superemit.catalog.repository;

import com.superemit.catalog.domain.VideoRenditionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface VideoRenditionRepository extends JpaRepository<VideoRenditionEntity, UUID> {
    List<VideoRenditionEntity> findByVideoIdOrderByHeightDesc(UUID videoId);
}
