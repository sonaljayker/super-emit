package com.superemit.catalog.api;

import com.superemit.catalog.repository.VideoRepository;
import com.superemit.catalog.service.VideoService;
import com.superemit.channel.repository.ChannelRepository;
import com.superemit.channel.service.ChannelService;
import com.superemit.common.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class SearchController {

    private final VideoRepository videoRepository;
    private final ChannelRepository channelRepository;

    @GetMapping("/api/v1/search")
    public ApiResponse<SearchResponse> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") int limit
    ) {
        String trimmed = q == null ? "" : q.trim();
        if (trimmed.isEmpty()) {
            return ApiResponse.ok(new SearchResponse(List.of(), List.of()));
        }
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        List<VideoService.VideoDto> videos = videoRepository.searchVideos(trimmed, PageRequest.of(0, safeLimit))
                .stream()
                .map(VideoService.VideoDto::from)
                .toList();
        List<ChannelService.ChannelDto> channels = channelRepository.searchChannels(trimmed, PageRequest.of(0, safeLimit))
                .stream()
                .map(ChannelService.ChannelDto::from)
                .toList();
        return ApiResponse.ok(new SearchResponse(videos, channels));
    }

    public record SearchResponse(List<VideoService.VideoDto> videos, List<ChannelService.ChannelDto> channels) {
    }
}
