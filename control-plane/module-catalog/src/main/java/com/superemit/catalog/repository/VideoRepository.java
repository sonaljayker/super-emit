package com.superemit.catalog.repository;

import com.superemit.catalog.domain.VideoEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface VideoRepository extends JpaRepository<VideoEntity, UUID> {
    List<VideoEntity> findByStatusAndVisibilityOrderByPublishedAtDesc(String status, String visibility, Pageable pageable);
    List<VideoEntity> findByChannelIdInAndStatusNotOrderByCreatedAtDesc(List<UUID> channelIds, String excludedStatus);
    List<VideoEntity> findByChannelIdInAndStatusAndVisibilityOrderByPublishedAtDesc(List<UUID> channelIds, String status, String visibility, Pageable pageable);
    List<VideoEntity> findByChannelIdAndStatusAndVisibilityOrderByPublishedAtDesc(UUID channelId, String status, String visibility, Pageable pageable);

    @Query("""
            SELECT v FROM VideoEntity v
            WHERE v.status = 'READY' AND v.visibility = 'PUBLIC'
            ORDER BY (v.viewCount + v.likeCount * 5 + v.commentCount * 3) DESC, v.publishedAt DESC
            """)
    List<VideoEntity> findTrendingVideos(Pageable pageable);

    @Query("""
            SELECT v FROM VideoEntity v
            WHERE v.status = 'READY' AND v.visibility = 'PUBLIC'
              AND (LOWER(v.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(v.description, '')) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(v.tagsCsv, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY v.viewCount DESC, v.publishedAt DESC
            """)
    List<VideoEntity> searchVideos(@Param("q") String q, Pageable pageable);
}
