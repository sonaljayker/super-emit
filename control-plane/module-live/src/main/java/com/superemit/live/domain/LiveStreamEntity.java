package com.superemit.live.domain;

import com.superemit.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "live_streams")
public class LiveStreamEntity extends BaseEntity {

    @Column(name = "channel_id", nullable = false)
    private UUID channelId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "stream_key_hash", nullable = false, unique = true, length = 128)
    private String streamKeyHash;

    @Column(nullable = false, length = 32)
    private String status = "IDLE";

    @Column(nullable = false, length = 32)
    private String visibility = "PUBLIC";

    @Column(name = "ingest_endpoint", nullable = false, length = 255)
    private String ingestEndpoint;

    @Column(name = "playback_url", length = 512)
    private String playbackUrl;

    @Column(name = "concurrent_viewers", nullable = false)
    private int concurrentViewers = 0;

    @Column(name = "peak_viewers", nullable = false)
    private int peakViewers = 0;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;
}
