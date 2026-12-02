package com.superemit.catalog.repository;

import com.superemit.catalog.domain.CommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<CommentEntity, UUID> {
    List<CommentEntity> findByVideoIdOrderByCreatedAtDesc(UUID videoId);
    List<CommentEntity> findByParentCommentId(UUID parentCommentId);
}
