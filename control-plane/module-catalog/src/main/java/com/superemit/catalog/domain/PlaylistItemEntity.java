package com.superemit.catalog.domain;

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
@Table(name = "playlist_items")
public class PlaylistItemEntity extends BaseEntity {

    @Column(name = "playlist_id", nullable = false)
    private UUID playlistId;

    @Column(name = "video_id", nullable = false)
    private UUID videoId;

    @Column(nullable = false)
    private int position = 0;
}
