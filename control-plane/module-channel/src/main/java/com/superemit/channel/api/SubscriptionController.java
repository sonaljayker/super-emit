package com.superemit.channel.api;

import com.superemit.channel.service.ChannelService;
import com.superemit.channel.service.SubscriptionService;
import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping("/api/v1/channels/{channelId}/subscribe")
    public ApiResponse<SubscriptionService.SubscriptionStatusDto> subscribe(
            @PathVariable UUID channelId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(subscriptionService.subscribe(principal.userId(), channelId));
    }

    @DeleteMapping("/api/v1/channels/{channelId}/subscribe")
    public ApiResponse<SubscriptionService.SubscriptionStatusDto> unsubscribe(
            @PathVariable UUID channelId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(subscriptionService.unsubscribe(principal.userId(), channelId));
    }

    @GetMapping("/api/v1/channels/{channelId}/subscription")
    public ApiResponse<SubscriptionService.SubscriptionStatusDto> status(
            @PathVariable UUID channelId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        UUID userId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(subscriptionService.getStatus(userId, channelId));
    }

    @GetMapping("/api/v1/subscriptions/mine")
    public ApiResponse<List<ChannelService.ChannelDto>> mySubscriptions(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ApiResponse.ok(subscriptionService.listSubscribedChannels(principal.userId()));
    }
}
