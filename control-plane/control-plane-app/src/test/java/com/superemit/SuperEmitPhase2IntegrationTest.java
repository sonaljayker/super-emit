package com.superemit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SuperEmitPhase2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void liveSessionCreationAuthWebhookAndUnpublishLifecycle() throws Exception {
        // 1. Register & create channel
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "streamer@superemit.dev",
                                "password", "StreamSecret123!",
                                "displayName", "Streamer One"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .at("/data/accessToken").asText();

        MvcResult chanRes = mockMvc.perform(post("/api/v1/channels")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "handle", "streamer-one",
                                "name", "Streamer Live"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        String channelId = objectMapper.readTree(chanRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // 2. Create live session -> returns plaintext streamKey once
        MvcResult liveRes = mockMvc.perform(post("/api/v1/live/sessions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "channelId", channelId,
                                "title", "Live Coding Stream"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.streamKey").isNotEmpty())
                .andExpect(jsonPath("$.data.session.status").value("IDLE"))
                .andReturn();

        JsonNode liveJson = objectMapper.readTree(liveRes.getResponse().getContentAsString());
        String streamKey = liveJson.at("/data/streamKey").asText();
        String sessionId = liveJson.at("/data/session/id").asText();

        // 3. Invalid streamKey rejected by MediaMTX auth webhook
        mockMvc.perform(post("/api/v1/internal/live/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("path", "live/invalid_key"))))
                .andExpect(status().isUnauthorized());

        // 4. Valid streamKey accepted -> transitions session to LIVE
        mockMvc.perform(post("/api/v1/internal/live/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("path", "live/" + streamKey))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/live/streamer-one"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LIVE"));

        // 5. Unpublish webhook -> transitions session to ENDED
        mockMvc.perform(post("/api/v1/internal/live/unpublish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("streamKey", streamKey))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/live/streamer-one"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ENDED"));

        // 6. Reset stream key rotates key
        mockMvc.perform(post("/api/v1/live/sessions/" + sessionId + "/reset-key")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.streamKey").isNotEmpty());
    }
}
