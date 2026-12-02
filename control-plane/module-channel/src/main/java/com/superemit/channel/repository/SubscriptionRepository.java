package com.superemit.channel.repository;

import com.superemit.channel.domain.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {
    Optional<SubscriptionEntity> findBySubscriberUserIdAndChannelId(UUID subscriberUserId, UUID channelId);
    boolean existsBySubscriberUserIdAndChannelId(UUID subscriberUserId, UUID channelId);
    List<SubscriptionEntity> findBySubscriberUserIdOrderByCreatedAtDesc(UUID subscriberUserId);
}
