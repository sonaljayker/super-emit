package com.superemit.channel.api;

import com.superemit.channel.service.ChannelService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/channels")
public class ChannelController {

    private final ChannelService channelService;

    public ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ChannelService.ChannelDto> createChannel(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateChannelRequest req
    ) {
        return ApiResponse.ok(channelService.createChannel(principal.userId(), req.handle(), req.name(), req.description()));
    }

    @GetMapping("/mine")
    public ApiResponse<List<ChannelService.ChannelDto>> myChannels(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.ok(channelService.listOwnedChannels(principal.userId()));
    }

    @GetMapping("/{handleOrId}")
    public ApiResponse<ChannelService.ChannelDto> getChannel(@PathVariable String handleOrId) {
        return ApiResponse.ok(channelService.getByHandleOrId(handleOrId));
    }

    public record CreateChannelRequest(
            @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_.-]{3,60}$") String handle,
            @NotBlank @Size(min = 2, max = 120) String name,
            @Size(max = 2000) String description
    ) {
    }
}
