package com.fortal.server.controller;

import com.fortal.server.BaseIntegrationTest;
import com.fortal.server.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class CommunityChannelControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldListChannelsForOwnerAndMemberInPositionOrder()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID communityId = createCommunity(ownerId);

        jdbcTemplate.update(
                """
                INSERT INTO community_members
                    (community_id, user_id, role)
                VALUES (?, ?, 'member')
                """,
                communityId,
                memberId
        );

        // Создаём каналы не по порядку вставки.
        insertChannel(communityId, "third", 2);
        insertChannel(communityId, "second", 1);

        for (UUID userId : new UUID[]{ownerId, memberId}) {
            mockMvc.perform(get(
                            "/communities/{id}/channels",
                            communityId
                    )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    bearer(userId)
                            ))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(3))
                    .andExpect(jsonPath("$.items[0].name")
                            .value("general"))
                    .andExpect(jsonPath("$.items[0].position")
                            .value(0))
                    .andExpect(jsonPath("$.items[1].name")
                            .value("second"))
                    .andExpect(jsonPath("$.items[1].position")
                            .value(1))
                    .andExpect(jsonPath("$.items[2].name")
                            .value("third"))
                    .andExpect(jsonPath("$.items[2].position")
                            .value(2))
                    .andExpect(jsonPath("$.items[0].type")
                            .value("text"))
                    .andExpect(jsonPath("$.items[0].community_id")
                            .value(communityId.toString()))
                    .andExpect(jsonPath("$.items[0].created_at")
                            .isString());
        }
    }

    @Test
    void shouldHideChannelsFromOutsiders() throws Exception {
        UUID ownerId = createUser();
        UUID outsiderId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(outsiderId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        UUID.randomUUID()
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(
                        "/communities/not-a-uuid/channels"
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                ))
                .andExpect(status().isUnauthorized());
    }

    private UUID createUser() {
        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO users
                    (id, username, email, password_hash)
                VALUES (?, ?, ?, ?)
                """,
                id,
                "user_" + id.toString().substring(0, 8),
                id + "@example.com",
                "test_hash"
        );

        return id;
    }

    private UUID createCommunity(UUID ownerId)
            throws Exception {
        String response = mockMvc.perform(post("/communities")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Fortal Team"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private void insertChannel(
            UUID communityId,
            String name,
            int position
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO channels
                    (id, community_id, name, type, position)
                VALUES (?, ?, ?, 'text', ?)
                """,
                UUID.randomUUID(),
                communityId,
                name,
                position
        );
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
