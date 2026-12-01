package com.superemit.live.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "superemit.live")
public class LiveProperties {
    private String streamKeyPepper = "super-emit-dev-stream-pepper-change-in-prod";
    private String ingestBaseUrl = "rtmp://localhost:1935/live";
    private String playbackBaseUrl = "http://localhost:8888/live";
}
