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
@Table(name = "subscriptions")
public class SubscriptionEntity extends BaseEntity {

    @Column(name = "subscriber_user_id", nullable = false)
    private UUID subscriberUserId;

    @Column(name = "channel_id", nullable = false)
    private UUID channelId;
}
