package com.superemit.catalog.repository;

import com.superemit.catalog.domain.PlaylistEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlaylistRepository extends JpaRepository<PlaylistEntity, UUID> {
    List<PlaylistEntity> findByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId);
}
