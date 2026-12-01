package com.superemit.live.repository;

import com.superemit.live.domain.LiveStreamEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LiveStreamRepository extends JpaRepository<LiveStreamEntity, UUID> {
    Optional<LiveStreamEntity> findByStreamKeyHash(String streamKeyHash);
    Optional<LiveStreamEntity> findFirstByChannelIdOrderByCreatedAtDesc(UUID channelId);
}
