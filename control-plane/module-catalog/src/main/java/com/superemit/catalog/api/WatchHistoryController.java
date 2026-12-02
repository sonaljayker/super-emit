package com.superemit.catalog.api;

import com.superemit.catalog.service.WatchHistoryService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/history")
@RequiredArgsConstructor
public class WatchHistoryController {

    private final WatchHistoryService watchHistoryService;

    @GetMapping
    public ApiResponse<List<WatchHistoryService.WatchHistoryItemDto>> listHistory(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "30") int limit
    ) {
        return ApiResponse.ok(watchHistoryService.listHistory(principal.userId(), limit));
    }

    @PostMapping
    public ApiResponse<Void> recordWatch(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody RecordWatchRequest req
    ) {
        watchHistoryService.recordWatch(principal.userId(), req.videoId(), req.progressSeconds() != null ? req.progressSeconds() : 0);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{videoId}")
    public ApiResponse<Void> removeEntry(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID videoId
    ) {
        watchHistoryService.removeEntry(principal.userId(), videoId);
        return ApiResponse.ok(null);
    }

    @DeleteMapping
    public ApiResponse<Void> clearHistory(@AuthenticationPrincipal AuthenticatedUser principal) {
        watchHistoryService.clearHistory(principal.userId());
        return ApiResponse.ok(null);
    }

    public record RecordWatchRequest(@NotNull UUID videoId, Integer progressSeconds) {
    }
}
