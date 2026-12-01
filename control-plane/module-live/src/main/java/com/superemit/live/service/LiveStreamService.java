package com.superemit.live.service;

import com.superemit.channel.domain.ChannelEntity;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.channel.service.ChannelService;
import com.superemit.common.api.ApiException;
import com.superemit.live.config.LiveProperties;
import com.superemit.live.domain.LiveStreamEntity;
import com.superemit.live.repository.LiveStreamRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class LiveStreamService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final LiveStreamRepository liveStreamRepository;
    private final ChannelService channelService;
    private final ChannelRepository channelRepository;
    private final LiveProperties properties;

    public LiveStreamService(
            LiveStreamRepository liveStreamRepository,
            ChannelService channelService,
            ChannelRepository channelRepository,
            LiveProperties properties
    ) {
        this.liveStreamRepository = liveStreamRepository;
        this.channelService = channelService;
        this.channelRepository = channelRepository;
        this.properties = properties;
    }

    @Transactional
    public LiveSessionCreatedDto createSession(UUID userId, UUID channelId, String title, String description, String visibility) {
        channelService.requireOwnedChannel(channelId, userId);

        String rawKey = generateStreamKey();
        LiveStreamEntity stream = new LiveStreamEntity();
        stream.setChannelId(channelId);
        stream.setTitle(title.trim());
        stream.setDescription(description);
        stream.setVisibility(visibility != null && !visibility.isBlank() ? visibility.toUpperCase() : "PUBLIC");
        stream.setStreamKeyHash(hmacSha256(rawKey));
        stream.setStatus("IDLE");
        stream.setIngestEndpoint(properties.getIngestBaseUrl());
        stream.setPlaybackUrl(properties.getPlaybackBaseUrl() + "/" + rawKey + "/index.m3u8");
        liveStreamRepository.save(stream);

        return new LiveSessionCreatedDto(LiveStreamDto.from(stream), rawKey);
    }

    @Transactional
    public LiveSessionCreatedDto resetStreamKey(UUID userId, UUID sessionId) {
        LiveStreamEntity stream = liveStreamRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Live session not found: " + sessionId));
        channelService.requireOwnedChannel(stream.getChannelId(), userId);

        String newKey = generateStreamKey();
        stream.setStreamKeyHash(hmacSha256(newKey));
        stream.setPlaybackUrl(properties.getPlaybackBaseUrl() + "/" + newKey + "/index.m3u8");
        liveStreamRepository.save(stream);

        return new LiveSessionCreatedDto(LiveStreamDto.from(stream), newKey);
    }

    @Transactional(readOnly = true)
    public LiveStreamDto getByChannelHandle(String channelHandle) {
        ChannelEntity channel = channelRepository.findByHandleIgnoreCase(channelHandle)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Channel not found: " + channelHandle));
        LiveStreamEntity stream = liveStreamRepository.findFirstByChannelIdOrderByCreatedAtDesc(channel.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No live stream for channel: " + channelHandle));
        return LiveStreamDto.from(stream);
    }

    @Transactional
    public boolean authenticateIngest(String streamKey) {
        if (streamKey == null || streamKey.isBlank()) {
            return false;
        }
        String normalized = streamKey.startsWith("live/") ? streamKey.substring(5) : streamKey;
        return liveStreamRepository.findByStreamKeyHash(hmacSha256(normalized))
                .map(stream -> {
                    stream.setStatus("LIVE");
                    stream.setStartedAt(Instant.now());
                    liveStreamRepository.save(stream);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public void handleUnpublish(String streamKey) {
        if (streamKey == null || streamKey.isBlank()) {
            return;
        }
        String normalized = streamKey.startsWith("live/") ? streamKey.substring(5) : streamKey;
        liveStreamRepository.findByStreamKeyHash(hmacSha256(normalized))
                .ifPresent(stream -> {
                    stream.setStatus("ENDED");
                    stream.setEndedAt(Instant.now());
                    liveStreamRepository.save(stream);
                });
    }

    private String hmacSha256(String rawKey) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getStreamKeyPepper().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(rawKey.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 failed", e);
        }
    }

    private static String generateStreamKey() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return "live_sk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record LiveStreamDto(
            UUID id,
            UUID channelId,
            String title,
            String description,
            String status,
            String visibility,
            String ingestEndpoint,
            String playbackUrl,
            int concurrentViewers,
            Instant startedAt,
            Instant endedAt
    ) {
        public static LiveStreamDto from(LiveStreamEntity e) {
            return new LiveStreamDto(
                    e.getId(), e.getChannelId(), e.getTitle(), e.getDescription(), e.getStatus(),
                    e.getVisibility(), e.getIngestEndpoint(), e.getPlaybackUrl(),
                    e.getConcurrentViewers(), e.getStartedAt(), e.getEndedAt()
            );
        }
    }

    public record LiveSessionCreatedDto(LiveStreamDto session, String streamKey) {
    }
}
