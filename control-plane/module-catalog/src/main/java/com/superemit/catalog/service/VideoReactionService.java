package com.superemit.catalog.service;

import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.domain.VideoLikeEntity;
import com.superemit.catalog.repository.VideoLikeRepository;
import com.superemit.catalog.repository.VideoRepository;
import com.superemit.common.api.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoReactionService {

    private final VideoRepository videoRepository;
    private final VideoLikeRepository videoLikeRepository;

    @Transactional
    public ReactionSummaryDto setReaction(UUID videoId, UUID userId, String rawReaction) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        String reaction = rawReaction == null ? "NONE" : rawReaction.trim().toUpperCase();
        if (!"LIKE".equals(reaction) && !"DISLIKE".equals(reaction) && !"NONE".equals(reaction)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reaction must be LIKE, DISLIKE, or NONE");
        }

        VideoLikeEntity existing = videoLikeRepository.findByVideoIdAndUserId(videoId, userId).orElse(null);

        if ("NONE".equals(reaction)) {
            if (existing != null) {
                videoLikeRepository.delete(existing);
            }
        } else if (existing != null && existing.getReaction().equals(reaction)) {
            // Toggle off when clicking the same reaction again
            videoLikeRepository.delete(existing);
            reaction = "NONE";
        } else if (existing != null) {
            existing.setReaction(reaction);
            videoLikeRepository.save(existing);
        } else {
            VideoLikeEntity entity = new VideoLikeEntity();
            entity.setVideoId(videoId);
            entity.setUserId(userId);
            entity.setReaction(reaction);
            videoLikeRepository.save(entity);
        }

        videoLikeRepository.flush();
        long likes = videoLikeRepository.countByVideoIdAndReaction(videoId, "LIKE");
        long dislikes = videoLikeRepository.countByVideoIdAndReaction(videoId, "DISLIKE");
        video.setLikeCount(likes);
        videoRepository.save(video);

        return new ReactionSummaryDto(likes, dislikes, reaction);
    }

    @Transactional(readOnly = true)
    public ReactionSummaryDto getReaction(UUID videoId, UUID userIdOrNull) {
        VideoEntity video = videoRepository.findById(videoId)
                .filter(v -> !"DELETED".equals(v.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Video not found: " + videoId));

        long likes = video.getLikeCount();
        long dislikes = videoLikeRepository.countByVideoIdAndReaction(videoId, "DISLIKE");
        String userReaction = "NONE";
        if (userIdOrNull != null) {
            userReaction = videoLikeRepository.findByVideoIdAndUserId(videoId, userIdOrNull)
                    .map(VideoLikeEntity::getReaction)
                    .orElse("NONE");
        }
        return new ReactionSummaryDto(likes, dislikes, userReaction);
    }

    public record ReactionSummaryDto(long likeCount, long dislikeCount, String userReaction) {
    }
}
