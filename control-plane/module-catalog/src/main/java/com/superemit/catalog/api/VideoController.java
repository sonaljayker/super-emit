package com.superemit.catalog.api;

import com.superemit.catalog.service.VideoService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @GetMapping("/api/v1/videos/{id}")
    public ApiResponse<VideoService.VideoDetailDto> getVideo(@PathVariable UUID id) {
        return ApiResponse.ok(videoService.getVideo(id));
    }

    @PatchMapping("/api/v1/videos/{id}")
    public ApiResponse<VideoService.VideoDto> updateVideo(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody UpdateVideoRequest req
    ) {
        return ApiResponse.ok(videoService.updateVideo(id, principal.userId(), req.title(), req.description(), req.tags(), req.visibility()));
    }

    @DeleteMapping("/api/v1/videos/{id}")
    public ApiResponse<Void> deleteVideo(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        videoService.deleteVideo(id, principal.userId());
        return ApiResponse.ok(null);
    }

    @GetMapping("/api/v1/feed/home")
    public ApiResponse<List<VideoService.VideoDto>> homeFeed(@RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(videoService.homeFeed(limit));
    }

    @GetMapping("/api/v1/feed/trending")
    public ApiResponse<List<VideoService.VideoDto>> trendingFeed(@RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(videoService.trendingFeed(limit));
    }

    @GetMapping("/api/v1/feed/subscriptions")
    public ApiResponse<List<VideoService.VideoDto>> subscriptionsFeed(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.ok(videoService.subscriptionsFeed(principal.userId(), limit));
    }

    @GetMapping("/api/v1/channels/{channelId}/videos")
    public ApiResponse<List<VideoService.VideoDto>> channelVideos(
            @PathVariable UUID channelId,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.ok(videoService.channelVideos(channelId, limit));
    }

    @PostMapping("/api/v1/videos/{id}/view")
    public ApiResponse<ViewCountResponse> recordView(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        UUID userId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(new ViewCountResponse(videoService.recordView(id, userId)));
    }

    public record ViewCountResponse(long viewCount) {
    }

    @GetMapping("/api/v1/studio/videos")
    public ApiResponse<List<VideoService.VideoDto>> studioVideos(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.ok(videoService.studioVideos(principal.userId()));
    }

    public record UpdateVideoRequest(
            @Size(min = 1, max = 255) String title,
            String description,
            List<String> tags,
            String visibility
    ) {
    }
}
