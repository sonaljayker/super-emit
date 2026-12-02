package com.superemit.upload.api;

import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import com.superemit.upload.service.UploadService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/api/v1/videos/uploads/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UploadService.InitiateUploadResult> initiate(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody InitiateUploadRequest req
    ) {
        return ApiResponse.ok(uploadService.initiateUpload(
                principal.userId(),
                req.channelId(),
                req.title(),
                req.description(),
                req.filename(),
                req.contentType(),
                req.tags(),
                req.visibility()
        ));
    }

    @PostMapping("/api/v1/videos/{id}/uploads/complete")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<UploadService.CompleteUploadResult> complete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(uploadService.completeUpload(principal.userId(), id));
    }

    public record InitiateUploadRequest(
            @NotNull UUID channelId,
            @NotBlank @Size(max = 255) String title,
            String description,
            @NotBlank String filename,
            String contentType,
            List<String> tags,
            String visibility
    ) {
    }
}
