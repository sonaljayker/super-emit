package com.superemit.channel.service;

import com.superemit.channel.domain.ChannelEntity;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.common.api.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ChannelService {

    private final ChannelRepository channelRepository;

    public ChannelService(ChannelRepository channelRepository) {
        this.channelRepository = channelRepository;
    }

    @Transactional
    public ChannelDto createChannel(UUID ownerUserId, String handle, String name, String description) {
        String normalizedHandle = handle.trim().toLowerCase();
        if (channelRepository.existsByHandleIgnoreCase(normalizedHandle)) {
            throw new ApiException(HttpStatus.CONFLICT, "Channel handle already taken: " + normalizedHandle);
        }
        ChannelEntity channel = new ChannelEntity();
        channel.setOwnerUserId(ownerUserId);
        channel.setHandle(normalizedHandle);
        channel.setName(name.trim());
        channel.setDescription(description);
        channelRepository.save(channel);
        return ChannelDto.from(channel);
    }

    @Transactional(readOnly = true)
    public ChannelDto getByHandleOrId(String handleOrId) {
        ChannelEntity channel;
        try {
            UUID id = UUID.fromString(handleOrId);
            channel = channelRepository.findById(id)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + handleOrId));
        } catch (IllegalArgumentException ignored) {
            channel = channelRepository.findByHandleIgnoreCase(handleOrId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + handleOrId));
        }
        return ChannelDto.from(channel);
    }

    @Transactional(readOnly = true)
    public List<ChannelDto> listOwnedChannels(UUID ownerUserId) {
        return channelRepository.findByOwnerUserId(ownerUserId).stream()
                .map(ChannelDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChannelEntity requireOwnedChannel(UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + channelId));
        if (!channel.getOwnerUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not own this channel");
        }
        return channel;
    }

    public record ChannelDto(
            UUID id,
            UUID ownerUserId,
            String handle,
            String name,
            String description,
            String avatarUrl,
            String bannerUrl,
            long subscriberCount,
            long videoCount,
            boolean verified
    ) {
        public static ChannelDto from(ChannelEntity e) {
            return new ChannelDto(
                    e.getId(), e.getOwnerUserId(), e.getHandle(), e.getName(), e.getDescription(),
                    e.getAvatarUrl(), e.getBannerUrl(), e.getSubscriberCount(), e.getVideoCount(), e.isVerified()
            );
        }
    }
}
