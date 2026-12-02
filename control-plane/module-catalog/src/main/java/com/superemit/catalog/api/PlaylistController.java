package com.superemit.catalog.api;

import com.superemit.catalog.service.PlaylistService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/playlists")
@RequiredArgsConstructor
public class PlaylistController {

    private final PlaylistService playlistService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PlaylistService.PlaylistDto> createPlaylist(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreatePlaylistRequest req
    ) {
        return ApiResponse.ok(playlistService.createPlaylist(principal.userId(), req.title(), req.description(), req.visibility()));
    }

    @GetMapping("/mine")
    public ApiResponse<List<PlaylistService.PlaylistDto>> myPlaylists(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(playlistService.listMine(principal.userId()));
    }

    @GetMapping("/{playlistId}")
    public ApiResponse<PlaylistService.PlaylistDetailDto> getPlaylist(
            @PathVariable UUID playlistId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        UUID viewerId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(playlistService.getPlaylist(playlistId, viewerId));
    }

    @PostMapping("/{playlistId}/items")
    public ApiResponse<PlaylistService.PlaylistDetailDto> addVideo(
            @PathVariable UUID playlistId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AddPlaylistItemRequest req
    ) {
        return ApiResponse.ok(playlistService.addVideo(playlistId, principal.userId(), req.videoId()));
    }

    @DeleteMapping("/{playlistId}/items/{videoId}")
    public ApiResponse<PlaylistService.PlaylistDetailDto> removeVideo(
            @PathVariable UUID playlistId,
            @PathVariable UUID videoId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(playlistService.removeVideo(playlistId, principal.userId(), videoId));
    }

    @DeleteMapping("/{playlistId}")
    public ApiResponse<Void> deletePlaylist(
            @PathVariable UUID playlistId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        playlistService.deletePlaylist(playlistId, principal.userId());
        return ApiResponse.ok(null);
    }

    public record CreatePlaylistRequest(
            @NotBlank @Size(max = 150) String title,
            @Size(max = 2000) String description,
            String visibility
    ) {
    }

    public record AddPlaylistItemRequest(@NotNull UUID videoId) {
    }
}
