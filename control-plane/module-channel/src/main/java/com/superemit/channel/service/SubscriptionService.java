package com.superemit.channel.service;

import com.superemit.channel.domain.ChannelEntity;
import com.superemit.channel.domain.SubscriptionEntity;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.channel.repository.SubscriptionRepository;
import com.superemit.common.api.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final ChannelRepository channelRepository;

    @Transactional
    public SubscriptionStatusDto subscribe(UUID userId, UUID channelId) {
        ChannelEntity channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + channelId));

        if (!subscriptionRepository.existsBySubscriberUserIdAndChannelId(userId, channelId)) {
            SubscriptionEntity sub = new SubscriptionEntity();
            sub.setSubscriberUserId(userId);
            sub.setChannelId(channelId);
            subscriptionRepository.save(sub);
            channel.setSubscriberCount(channel.getSubscriberCount() + 1);
            channelRepository.save(channel);
        }
        return new SubscriptionStatusDto(true, channel.getSubscriberCount());
    }

    @Transactional
    public SubscriptionStatusDto unsubscribe(UUID userId, UUID channelId) {
        ChannelEntity channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + channelId));

        subscriptionRepository.findBySubscriberUserIdAndChannelId(userId, channelId)
                .ifPresent(sub -> {
                    subscriptionRepository.delete(sub);
                    channel.setSubscriberCount(Math.max(0, channel.getSubscriberCount() - 1));
                    channelRepository.save(channel);
                });
        return new SubscriptionStatusDto(false, channel.getSubscriberCount());
    }

    @Transactional(readOnly = true)
    public SubscriptionStatusDto getStatus(UUID userIdOrNull, UUID channelId) {
        ChannelEntity channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + channelId));
        boolean subscribed = userIdOrNull != null
                && subscriptionRepository.existsBySubscriberUserIdAndChannelId(userIdOrNull, channelId);
        return new SubscriptionStatusDto(subscribed, channel.getSubscriberCount());
    }

    @Transactional(readOnly = true)
    public List<ChannelService.ChannelDto> listSubscribedChannels(UUID userId) {
        List<UUID> channelIds = listSubscribedChannelIds(userId);
        if (channelIds.isEmpty()) {
            return List.of();
        }
        Map<UUID, ChannelEntity> byId = channelRepository.findAllById(channelIds).stream()
                .collect(Collectors.toMap(ChannelEntity::getId, Function.identity()));
        return channelIds.stream()
                .map(byId::get)
                .filter(c -> c != null)
                .map(ChannelService.ChannelDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UUID> listSubscribedChannelIds(UUID userId) {
        return subscriptionRepository.findBySubscriberUserIdOrderByCreatedAtDesc(userId).stream()
                .map(SubscriptionEntity::getChannelId)
                .toList();
    }

    public record SubscriptionStatusDto(boolean subscribed, long subscriberCount) {
    }
}
