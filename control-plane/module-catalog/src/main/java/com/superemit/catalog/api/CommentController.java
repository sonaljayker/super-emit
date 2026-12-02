package com.superemit.catalog.api;

import com.superemit.catalog.service.CommentService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/v1/videos/{videoId}/comments")
    public ApiResponse<List<CommentService.CommentDto>> listComments(@PathVariable UUID videoId) {
        return ApiResponse.ok(commentService.listComments(videoId));
    }

    @PostMapping("/api/v1/videos/{videoId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CommentService.CommentDto> addComment(
            @PathVariable UUID videoId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateCommentRequest req
    ) {
        return ApiResponse.ok(commentService.addComment(videoId, principal.userId(), req.parentCommentId(), req.body()));
    }

    @DeleteMapping("/api/v1/comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable UUID commentId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        commentService.deleteComment(commentId, principal.userId());
        return ApiResponse.ok(null);
    }

    public record CreateCommentRequest(
            UUID parentCommentId,
            @NotBlank @Size(max = 2000) String body
    ) {
    }
}
