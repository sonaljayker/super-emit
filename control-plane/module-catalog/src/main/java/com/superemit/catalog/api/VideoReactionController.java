package com.superemit.catalog.api;

import com.superemit.catalog.service.VideoReactionService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class VideoReactionController {

    private final VideoReactionService videoReactionService;

    @PostMapping("/api/v1/videos/{videoId}/reaction")
    public ApiResponse<VideoReactionService.ReactionSummaryDto> react(
            @PathVariable UUID videoId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ReactionRequest req
    ) {
        return ApiResponse.ok(videoReactionService.setReaction(videoId, principal.userId(), req.reaction()));
    }

    @GetMapping("/api/v1/videos/{videoId}/reaction")
    public ApiResponse<VideoReactionService.ReactionSummaryDto> getReaction(
            @PathVariable UUID videoId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        UUID userId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(videoReactionService.getReaction(videoId, userId));
    }

    public record ReactionRequest(@NotBlank String reaction) {
    }
}
