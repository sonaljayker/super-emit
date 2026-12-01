package com.superemit.channel.repository;

import com.superemit.channel.domain.ChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<ChannelEntity, UUID> {
    Optional<ChannelEntity> findByHandleIgnoreCase(String handle);
    boolean existsByHandleIgnoreCase(String handle);
    List<ChannelEntity> findByOwnerUserId(UUID ownerUserId);
}
