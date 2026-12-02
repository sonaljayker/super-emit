package com.superemit.live.api;

import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import com.superemit.live.service.LiveStreamService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class LiveStreamController {

    private final LiveStreamService liveStreamService;

    public LiveStreamController(LiveStreamService liveStreamService) {
        this.liveStreamService = liveStreamService;
    }

    @PostMapping("/api/v1/live/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LiveStreamService.LiveSessionCreatedDto> createSession(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateLiveSessionRequest req
    ) {
        return ApiResponse.ok(liveStreamService.createSession(
                principal.userId(), req.channelId(), req.title(), req.description(), req.visibility()
        ));
    }

    @PostMapping("/api/v1/live/sessions/{id}/reset-key")
    public ApiResponse<LiveStreamService.LiveSessionCreatedDto> resetKey(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(liveStreamService.resetStreamKey(principal.userId(), id));
    }

    @GetMapping("/api/v1/live/{channelHandle}")
    public ApiResponse<LiveStreamService.LiveStreamDto> getChannelLive(@PathVariable String channelHandle) {
        return ApiResponse.ok(liveStreamService.getByChannelHandle(channelHandle));
    }

    @PostMapping("/api/v1/internal/live/auth")
    public ResponseEntity<Void> mediamtxAuth(@RequestBody MediaMtxHookRequest req) {
        String candidate = (req.path() != null && !req.path().isBlank()) ? req.path() : req.streamKey();
        if (liveStreamService.authenticateIngest(candidate)) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @PostMapping("/api/v1/internal/live/unpublish")
    public ResponseEntity<Void> mediamtxUnpublish(@RequestBody MediaMtxHookRequest req) {
        String candidate = (req.path() != null && !req.path().isBlank()) ? req.path() : req.streamKey();
        liveStreamService.handleUnpublish(candidate);
        return ResponseEntity.ok().build();
    }

    public record CreateLiveSessionRequest(
            @NotNull UUID channelId,
            @NotBlank @Size(max = 255) String title,
            String description,
            String visibility
    ) {
    }

    public record MediaMtxHookRequest(
            String streamKey,
            String path,
            String action,
            String ip
    ) {
    }
}
