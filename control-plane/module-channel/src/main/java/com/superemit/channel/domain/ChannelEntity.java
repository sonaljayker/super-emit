package com.superemit.channel.domain;

import com.superemit.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "channels")
public class ChannelEntity extends BaseEntity {

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Column(nullable = false, unique = true, length = 60)
    private String handle;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "banner_url", length = 512)
    private String bannerUrl;

    @Column(name = "subscriber_count", nullable = false)
    private long subscriberCount = 0;

    @Column(name = "video_count", nullable = false)
    private long videoCount = 0;

    @Column(nullable = false)
    private boolean verified = false;
}
