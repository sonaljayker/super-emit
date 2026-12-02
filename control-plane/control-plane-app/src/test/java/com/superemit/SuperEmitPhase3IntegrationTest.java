package com.superemit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.superemit.catalog.domain.VideoEntity;
import com.superemit.catalog.repository.VideoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SuperEmitPhase3IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VideoRepository videoRepository;

    @Test
    void socialDiscoveryLikesCommentsSubscriptionsSearchPlaylistsAndHistory() throws Exception {
        // 1. Register creator & create channel
        String creatorToken = registerUser("creator3@superemit.dev", "Creator Three");
        MvcResult chanRes = mockMvc.perform(post("/api/v1/channels")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "handle", "phase3-creator",
                                "name", "Phase 3 Studio",
                                "description", "Deep-dive engineering videos"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String channelId = objectMapper.readTree(chanRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        // 2. Initiate + complete upload, then mark video READY for discovery
        MvcResult initRes = mockMvc.perform(post("/api/v1/videos/uploads/initiate")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "channelId", channelId,
                                "title", "Distributed Systems Masterclass",
                                "description", "Consensus, Kafka, and PostgreSQL",
                                "tags", List.of("kafka", "postgres"),
                                "filename", "masterclass.mp4",
                                "contentType", "video/mp4"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID videoId = UUID.fromString(objectMapper.readTree(initRes.getResponse().getContentAsString())
                .at("/data/videoId").asText());

        VideoEntity video = videoRepository.findById(videoId).orElseThrow();
        video.setStatus("READY");
        video.setVisibility("PUBLIC");
        video.setPublishedAt(Instant.now());
        videoRepository.save(video);

        // Register viewer
        String viewerToken = registerUser("viewer3@superemit.dev", "Viewer Three");

        // 3. Likes & Dislikes
        mockMvc.perform(post("/api/v1/videos/" + videoId + "/reaction")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reaction", "LIKE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCount").value(1))
                .andExpect(jsonPath("$.data.userReaction").value("LIKE"));

        mockMvc.perform(post("/api/v1/videos/" + videoId + "/reaction")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reaction", "DISLIKE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCount").value(0))
                .andExpect(jsonPath("$.data.dislikeCount").value(1))
                .andExpect(jsonPath("$.data.userReaction").value("DISLIKE"));

        mockMvc.perform(post("/api/v1/videos/" + videoId + "/reaction")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reaction", "DISLIKE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dislikeCount").value(0))
                .andExpect(jsonPath("$.data.userReaction").value("NONE"));

        // 4. Comments & threaded replies
        MvcResult commentRes = mockMvc.perform(post("/api/v1/videos/" + videoId + "/comments")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("body", "Great breakdown!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.authorName").value("Viewer Three"))
                .andReturn();
        String commentId = objectMapper.readTree(commentRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        mockMvc.perform(post("/api/v1/videos/" + videoId + "/comments")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentCommentId", commentId,
                                "body", "Thanks for watching!"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/videos/" + videoId + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].body").value("Great breakdown!"))
                .andExpect(jsonPath("$.data[0].replies[0].body").value("Thanks for watching!"));

        // 5. Subscriptions & Subscriptions Feed
        mockMvc.perform(post("/api/v1/channels/" + channelId + "/subscribe")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribed").value(true))
                .andExpect(jsonPath("$.data.subscriberCount").value(1));

        mockMvc.perform(get("/api/v1/feed/subscriptions")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(videoId.toString()));

        mockMvc.perform(get("/api/v1/subscriptions/mine")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].handle").value("phase3-creator"));

        // 6. Trending & Search
        mockMvc.perform(post("/api/v1/videos/" + videoId + "/view")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCount").value(1));

        mockMvc.perform(get("/api/v1/feed/trending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(videoId.toString()));

        mockMvc.perform(get("/api/v1/search").param("q", "Distributed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.videos[0].id").value(videoId.toString()));

        mockMvc.perform(get("/api/v1/search").param("q", "phase3-creator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channels[0].handle").value("phase3-creator"));

        // 7. Playlists
        MvcResult playlistRes = mockMvc.perform(post("/api/v1/playlists")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Watch Later",
                                "visibility", "PRIVATE"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String playlistId = objectMapper.readTree(playlistRes.getResponse().getContentAsString())
                .at("/data/id").asText();

        mockMvc.perform(post("/api/v1/playlists/" + playlistId + "/items")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("videoId", videoId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.videos[0].id").value(videoId.toString()));

        // Private playlist forbidden for creator
        mockMvc.perform(get("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + creatorToken))
                .andExpect(status().isForbidden());

        // 8. Watch History
        mockMvc.perform(get("/api/v1/history")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].video.id").value(videoId.toString()));

        mockMvc.perform(delete("/api/v1/history")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/history")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        // Cleanup unsubscribe + delete comment
        mockMvc.perform(delete("/api/v1/channels/" + channelId + "/subscribe")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribed").value(false))
                .andExpect(jsonPath("$.data.subscriberCount").value(0));

        mockMvc.perform(delete("/api/v1/comments/" + commentId)
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk());
    }

    private String registerUser(String email, String displayName) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "Password123!",
                                "displayName", displayName
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.at("/data/accessToken").asText();
    }
}
