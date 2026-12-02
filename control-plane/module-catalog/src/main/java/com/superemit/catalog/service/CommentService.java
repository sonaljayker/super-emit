package com.superemit.catalog.service;

import com.superemit.catalog.domain.CommentEntity;
import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.repository.CommentRepository;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.channel.domain.ChannelEntity;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.common.api.ApiException;
import com.superemit.identity.domain.UserEntity;
import com.superemit.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;

    @Transactional(readOnly = true)
    public List<CommentDto> listComments(UUID videoId) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        List<CommentEntity> all = commentRepository.findByVideoIdOrderByCreatedAtDesc(video.getId());
        if (all.isEmpty()) {
            return List.of();
        }

        List<UUID> userIds = all.stream().map(CommentEntity::getUserId).distinct().toList();
        Map<UUID, UserEntity> usersById = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        Map<UUID, List<CommentDto>> repliesByParent = new LinkedHashMap<>();
        List<CommentEntity> topLevel = new ArrayList<>();

        for (CommentEntity c : all) {
            if (c.getParentCommentId() == null) {
                topLevel.add(c);
            } else {
                repliesByParent.computeIfAbsent(c.getParentCommentId(), k -> new ArrayList<>())
                        .add(toDto(c, usersById.get(c.getUserId()), List.of()));
            }
        }

        return topLevel.stream()
                .map(c -> toDto(
                        c,
                        usersById.get(c.getUserId()),
                        repliesByParent.getOrDefault(c.getId(), List.of())
                ))
                .toList();
    }

    @Transactional
    public CommentDto addComment(UUID videoId, UUID userId, UUID parentCommentId, String body) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        if (parentCommentId != null) {
            CommentEntity parent = commentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent comment not found: " + parentCommentId));
            if (!parent.getVideoId().equals(videoId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Parent comment belongs to a different video");
            }
        }

        CommentEntity comment = new CommentEntity();
        comment.setVideoId(videoId);
        comment.setUserId(userId);
        comment.setParentCommentId(parentCommentId);
        comment.setBody(body.trim());
        commentRepository.save(comment);

        video.setCommentCount(video.getCommentCount() + 1);
        videoRepository.save(video);

        UserEntity author = userRepository.findById(userId).orElse(null);
        return toDto(comment, author, List.of());
    }

    @Transactional
    public void deleteComment(UUID commentId, UUID userId) {
        CommentEntity comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found: " + commentId));

        VideoEntity video = videoRepository.findById(comment.getVideoId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + comment.getVideoId()));

        boolean isAuthor = comment.getUserId().equals(userId);
        boolean isChannelOwner = channelRepository.findById(video.getChannelId())
                .map(ChannelEntity::getOwnerUserId)
                .map(ownerId -> ownerId.equals(userId))
                .orElse(false);

        if (!isAuthor && !isChannelOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot delete this comment");
        }

        List<CommentEntity> replies = commentRepository.findByParentCommentId(commentId);
        long deletedCount = 1L + replies.size();
        commentRepository.delete(comment);

        video.setCommentCount(Math.max(0, video.getCommentCount() - deletedCount));
        videoRepository.save(video);
    }

    private static CommentDto toDto(CommentEntity c, UserEntity author, List<CommentDto> replies) {
        String authorName = author != null ? author.getDisplayName() : "User";
        String authorAvatar = author != null ? author.getAvatarUrl() : null;
        return new CommentDto(
                c.getId(),
                c.getVideoId(),
                c.getUserId(),
                authorName,
                authorAvatar,
                c.getParentCommentId(),
                c.getBody(),
                c.getLikeCount(),
                c.getCreatedAt(),
                replies
        );
    }

    public record CommentDto(
            UUID id,
            UUID videoId,
            UUID userId,
            String authorName,
            String authorAvatarUrl,
            UUID parentCommentId,
            String body,
            long likeCount,
            Instant createdAt,
            List<CommentDto> replies
    ) {
    }
}
