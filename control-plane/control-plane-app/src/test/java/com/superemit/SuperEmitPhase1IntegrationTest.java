package com.superemit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.superemit.orchestration.service.TranscodeEventConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SuperEmitPhase1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TranscodeEventConsumer transcodeEventConsumer;

    @Test
    void phase1VerticalSliceEndToEnd() throws Exception {
        // 1. Register user
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "creator@superemit.dev",
                                "password", "SuperSecret123!",
                                "displayName", "Creator One"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = regJson.at("/data/accessToken").asText();

        // 2. Create channel
        MvcResult chanRes = mockMvc.perform(post("/api/v1/channels")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "handle", "creator-one",
                                "name", "Creator One Studio",
                                "description", "Official channel"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.handle").value("creator-one"))
                .andReturn();

        String channelId = objectMapper.readTree(chanRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // 3. Initiate upload (returns presigned S3 PUT URL)
        MvcResult initRes = mockMvc.perform(post("/api/v1/videos/uploads/initiate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "channelId", channelId,
                                "title", "Phase 1 Demo Video",
                                "description", "Testing HLS pipeline",
                                "filename", "demo.mp4",
                                "contentType", "video/mp4",
                                "tags", List.of("demo", "hls")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.uploadUrl").isNotEmpty())
                .andReturn();

        String videoId = objectMapper.readTree(initRes.getResponse().getContentAsString())
                .at("/data/videoId").asText();

        // 4. Complete upload -> transitions to PROCESSING and queues outbox job
        mockMvc.perform(post("/api/v1/videos/" + videoId + "/uploads/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("PROCESSING"));

        // 5. Simulate FFmpeg worker completing transcode via Kafka event
        TranscodeEventConsumer.VideoTranscodedEvent event = new TranscodeEventConsumer.VideoTranscodedEvent(
                UUID.fromString(videoId),
                true,
                "http://localhost:9000/super-emit-public/processed/" + videoId + "/master.m3u8",
                "http://localhost:9000/super-emit-public/processed/" + videoId + "/thumb.jpg",
                42,
                List.of(
                        new TranscodeEventConsumer.RenditionInfo("720p", 1280, 720, 2800000,
                                "http://localhost:9000/super-emit-public/processed/" + videoId + "/720p/index.m3u8")
                ),
                null
        );
        transcodeEventConsumer.onTranscodeEvent(objectMapper.writeValueAsString(event));

        // 6. Public watch endpoint & home feed return READY video with HLS URL
        mockMvc.perform(get("/api/v1/videos/" + videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.video.status").value("READY"))
                .andExpect(jsonPath("$.data.video.hlsMasterUrl").value("http://localhost:9000/super-emit-public/processed/" + videoId + "/master.m3u8"))
                .andExpect(jsonPath("$.data.renditions[0].resolution").value("720p"));

        mockMvc.perform(get("/api/v1/feed/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(videoId));

        assertThat(token).isNotBlank();
    }
}
