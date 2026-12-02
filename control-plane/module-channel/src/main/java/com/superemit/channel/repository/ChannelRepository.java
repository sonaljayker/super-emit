package com.superemit.channel.repository;

import com.superemit.channel.domain.ChannelEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<ChannelEntity, UUID> {
    Optional<ChannelEntity> findByHandleIgnoreCase(String handle);
    boolean existsByHandleIgnoreCase(String handle);
    List<ChannelEntity> findByOwnerUserId(UUID ownerUserId);

    @Query("""
            SELECT c FROM ChannelEntity c
            WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(c.handle) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(c.description, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY c.subscriberCount DESC, c.createdAt DESC
            """)
    List<ChannelEntity> searchChannels(@Param("q") String q, Pageable pageable);
}
