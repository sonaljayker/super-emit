package com.superemit.orchestration.repository;

import com.superemit.orchestration.domain.MediaJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MediaJobRepository extends JpaRepository<MediaJobEntity, UUID> {
    List<MediaJobEntity> findTop20ByPublishedAtIsNullOrderByCreatedAtAsc();
    List<MediaJobEntity> findByTargetIdOrderByCreatedAtDesc(UUID targetId);
}
