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
import static org.junit.jupiter.api.Assertions.assertEquals;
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


    @Test
    void shouldCreateChannelAtNextPosition() throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(post(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"name":"random"}
                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.community_id")
                        .value(communityId.toString()))
                .andExpect(jsonPath("$.name").value("random"))
                .andExpect(jsonPath("$.type").value("text"))
                .andExpect(jsonPath("$.position").value(1))
                .andExpect(jsonPath("$.created_at").isString());

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].name")
                        .value("general"))
                .andExpect(jsonPath("$.items[1].name")
                        .value("random"))
                .andExpect(jsonPath("$.items[1].position")
                        .value(1));
    }


    @Test
    void shouldRejectInvalidAndDuplicateChannelNames()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        String[] invalidBodies = {
                "{\"name\":\"General\"}",
                "{\"name\":\"a b\"}",
                "{\"name\":\"\"}",
                "{\"name\":\"a\"}".replace(
                        "\"a\"", "\"" + "a".repeat(33) + "\""
                ),
                "{}",
                "{\"name\":null}",
                "{invalid json}"
        };

        for (String json : invalidBodies) {
            mockMvc.perform(post(
                            "/communities/{id}/channels",
                            communityId
                    )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    bearer(ownerId)
                            )
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code")
                            .value("validation_error"));
        }

        // 'general' уже существует в новом сообществе
        mockMvc.perform(post(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"name":"general"}
                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("channel_name_taken"));

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM channels WHERE community_id = ?",
                Integer.class,
                communityId
        );

        assertEquals(1, count);
    }


    @Test
    void shouldAllowOnlyOwnerToCreateChannels()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID outsiderId = createUser();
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

        for (UUID userId : new UUID[]{memberId, outsiderId}) {
            int expectedStatus = userId.equals(memberId)
                    ? 403
                    : 404;

            String expectedCode = userId.equals(memberId)
                    ? "forbidden"
                    : "not_found";

            mockMvc.perform(post(
                            "/communities/{id}/channels",
                            communityId
                    )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    bearer(userId)
                            )
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                        {"name":"random"}
                        """))
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.error.code")
                            .value(expectedCode));
        }

        mockMvc.perform(post(
                        "/communities/{id}/channels",
                        communityId
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"name":"random"}
                    """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(
                        "/communities/not-a-uuid/channels"
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"name":"random"}
                    """))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRenameChannelAsOwner() throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        UUID channelId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM channels
                WHERE community_id = ? AND name = 'general'
                """,
                UUID.class,
                communityId
        );

        mockMvc.perform(patch("/channels/{id}", channelId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"lobby"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(channelId.toString()))
                .andExpect(jsonPath("$.name").value("lobby"))
                .andExpect(jsonPath("$.position").value(0))
                .andExpect(jsonPath("$.community_id")
                        .value(communityId.toString()));

        String savedName = jdbcTemplate.queryForObject(
                "SELECT name FROM channels WHERE id = ?",
                String.class,
                channelId
        );

        assertEquals("lobby", savedName);
    }


    @Test
    void shouldDeleteMiddleChannelAndCompactPositions()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        insertChannel(communityId, "second", 1);
        insertChannel(communityId, "third", 2);

        UUID secondId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM channels
                WHERE community_id = ? AND name = 'second'
                """,
                UUID.class,
                communityId
        );

        mockMvc.perform(delete("/channels/{id}", secondId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].name").value("general"))
                .andExpect(jsonPath("$.items[0].position").value(0))
                .andExpect(jsonPath("$.items[1].name").value("third"))
                .andExpect(jsonPath("$.items[1].position").value(1));

        Integer deletedCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM channels WHERE id = ?",
                Integer.class,
                secondId
        );

        assertEquals(0, deletedCount);
    }


    @Test
    void shouldDeleteFirstChannelAndCompactPositions()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        insertChannel(communityId, "second", 1);
        insertChannel(communityId, "third", 2);

        UUID generalId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM channels
                WHERE community_id = ? AND name = 'general'
                """,
                UUID.class,
                communityId
        );

        mockMvc.perform(delete("/channels/{id}", generalId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].name").value("second"))
                .andExpect(jsonPath("$.items[0].position").value(0))
                .andExpect(jsonPath("$.items[1].name").value("third"))
                .andExpect(jsonPath("$.items[1].position").value(1));
    }


    @Test
    void shouldRejectChannelChangesByNonOwner() throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID outsiderId = createUser();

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

        UUID channelId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM channels
                WHERE community_id = ? AND name = 'general'
                """,
                UUID.class,
                communityId
        );

        for (UUID userId : new UUID[]{memberId, outsiderId}) {
            int expectedStatus = userId.equals(memberId) ? 403 : 404;
            String expectedCode = userId.equals(memberId)
                    ? "forbidden"
                    : "not_found";

            mockMvc.perform(patch("/channels/{id}", channelId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"name":"changed"}
                                """))
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.error.code")
                            .value(expectedCode));

            mockMvc.perform(delete("/channels/{id}", channelId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().is(expectedStatus))
                    .andExpect(jsonPath("$.error.code")
                            .value(expectedCode));
        }

        mockMvc.perform(patch("/channels/{id}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"changed"}
                            """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/channels/{id}", channelId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/channels/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/channels/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"changed"}
                            """))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRejectInvalidAndDuplicateChannelRename()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        insertChannel(communityId, "second", 1);

        UUID channelId = jdbcTemplate.queryForObject(
                """
                SELECT id FROM channels
                WHERE community_id = ? AND name = 'second'
                """,
                UUID.class,
                communityId
        );

        String[] invalidBodies = {
                "{\"name\":\"General\"}",
                "{\"name\":\"a b\"}",
                "{\"name\":\"\"}",
                "{\"name\":\"" + "a".repeat(33) + "\"}",
                "{}",
                "{\"name\":null}",
                "{invalid json}"
        };

        for (String body : invalidBodies) {
            mockMvc.perform(patch("/channels/{id}", channelId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code")
                            .value("validation_error"));
        }

        mockMvc.perform(patch("/channels/{id}", channelId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name":"general"}
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("channel_name_taken"));

        assertEquals("second", jdbcTemplate.queryForObject(
                "SELECT name FROM channels WHERE id = ?",
                String.class,
                channelId
        ));
    }


    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
