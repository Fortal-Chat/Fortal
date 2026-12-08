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

import java.time.Instant;
import java.sql.Timestamp;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class CommunityControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldCreateCommunity() throws Exception {
        UUID userId = createUser();

        String response = mockMvc.perform(post("/communities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "  Fortal Team  "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.name").value("Fortal Team"))
                .andExpect(jsonPath("$.owner_id").value(userId.toString()))
                .andExpect(jsonPath("$.created_at").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID communityId = UUID.fromString(
                JsonPath.read(response, "$.id")
        );

        String createdAt = JsonPath.read(response, "$.created_at");
        assertNotNull(Instant.parse(createdAt));

        Integer owners = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM community_members
                WHERE community_id = ? AND user_id = ?
                  AND role = 'owner'
                """,
                Integer.class,
                communityId,
                userId
        );

        Integer channels = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM channels
                WHERE community_id = ? AND name = 'general'
                  AND type = 'text' AND position = 0
                """,
                Integer.class,
                communityId
        );

        assertEquals(1, owners);
        assertEquals(1, channels);
    }

    @Test
    void shouldRejectRequestsWithoutToken() throws Exception {
        mockMvc.perform(post("/communities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Fortal Team"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));

        mockMvc.perform(get("/communities"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));
    }

    @Test
    void shouldRejectInvalidCommunityNames() throws Exception {
        UUID userId = createUser();

        for (String name : new String[]{
                "a",
                "   ",
                "a".repeat(101)
        }) {
            String json = """
                    {"name": "%s"}
                    """.formatted(name);

            mockMvc.perform(post("/communities")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code")
                            .value("validation_error"));
        }

        for (String json : new String[]{
                "{}",
                "{\"name\": null}",
                "{invalid json}"
        }) {
            mockMvc.perform(post("/communities")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code")
                            .value("validation_error"));
        }
    }

    @Test
    void shouldReturnEmptyList() throws Exception {
        UUID userId = createUser();

        mockMvc.perform(get("/communities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void shouldReturnOnlyMemberCommunitiesInJoiningOrder()
            throws Exception {
        UUID userA = createUser();
        UUID userB = createUser();

        UUID firstId = createCommunity(userA, "First");
        UUID secondId = createCommunity(userA, "Second");
        createCommunity(userB, "Private");

        // Фиксируем даты для устойчивой проверки порядка.
        jdbcTemplate.update(
                """
                UPDATE community_members
                SET joined_at = ?
                WHERE community_id = ?
                """,
                Timestamp.from(Instant.parse("2026-01-02T00:00:00Z")),
                firstId
        );

        jdbcTemplate.update(
                """
                UPDATE community_members
                SET joined_at = ?
                WHERE community_id = ?
                """,
                Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")),
                secondId
        );

        mockMvc.perform(get("/communities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id")
                        .value(secondId.toString()))
                .andExpect(jsonPath("$.items[1].id")
                        .value(firstId.toString()));

        mockMvc.perform(get("/communities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name")
                        .value("Private"));
    }

    private UUID createCommunity(UUID userId, String name)
            throws Exception {
        String response = mockMvc.perform(post("/communities")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s"}
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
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


    @Test
    void shouldGetCommunityForOwnerAndMember() throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();

        UUID communityId = createCommunity(
                ownerId,
                "Fortal Team"
        );

        jdbcTemplate.update(
                """
                INSERT INTO community_members (
                    community_id, user_id, role
                )
                VALUES (?, ?, 'member')
                """,
                communityId,
                memberId
        );

        for (UUID userId : java.util.List.of(ownerId, memberId)) {
            mockMvc.perform(get("/communities/{id}", communityId)
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    bearer(userId)
                            ))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id")
                            .value(communityId.toString()))
                    .andExpect(jsonPath("$.name")
                            .value("Fortal Team"))
                    .andExpect(jsonPath("$.owner_id")
                            .value(ownerId.toString()))
                    .andExpect(jsonPath("$.created_at").isString());
        }
    }

    @Test
    void shouldHideCommunityFromOutsiders() throws Exception {
        UUID ownerId = createUser();
        UUID outsiderId = createUser();

        UUID communityId = createCommunity(ownerId, "Private");

        mockMvc.perform(get("/communities/{id}", communityId)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(outsiderId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(get("/communities/{id}", UUID.randomUUID())
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(get("/communities/not-a-uuid")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));
    }

    @Test
    void shouldRequireAuthenticationForCommunityDetails()
            throws Exception {
        mockMvc.perform(get(
                        "/communities/{id}",
                        UUID.randomUUID()
                ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));
    }


    @Test
    void shouldRenameCommunityAsOwner() throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId, "Old Name");

        mockMvc.perform(patch("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "  New Name  "}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(communityId.toString()))
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.owner_id")
                        .value(ownerId.toString()))
                .andExpect(jsonPath("$.created_at").isString());

        String savedName = jdbcTemplate.queryForObject(
                "SELECT name FROM communities WHERE id = ?",
                String.class,
                communityId
        );

        assertEquals("New Name", savedName);
    }


    @Test
    void shouldRejectRenameByNonOwner() throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID outsiderId = createUser();

        UUID communityId = createCommunity(ownerId, "Original");

        jdbcTemplate.update(
                """
                INSERT INTO community_members
                    (community_id, user_id, role)
                VALUES (?, ?, 'member')
                """,
                communityId,
                memberId
        );

        String json = """
            {"name": "Changed"}
            """;

        mockMvc.perform(patch("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(memberId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code")
                        .value("forbidden"));

        mockMvc.perform(patch("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsiderId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(patch("/communities/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        assertEquals("Original", jdbcTemplate.queryForObject(
                "SELECT name FROM communities WHERE id = ?",
                String.class,
                communityId
        ));
    }


    @Test
    void shouldDeleteCommunityWithMembersAndChannels()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();

        UUID communityId = createCommunity(ownerId, "To Delete");

        jdbcTemplate.update(
                """
                INSERT INTO community_members
                    (community_id, user_id, role)
                VALUES (?, ?, 'member')
                """,
                communityId,
                memberId
        );

        mockMvc.perform(delete("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        for (String table : new String[]{
                "communities",
                "community_members",
                "channels"
        }) {
            String column = table.equals("communities")
                    ? "id"
                    : "community_id";

            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM " + table +
                            " WHERE " + column + " = ?",
                    Integer.class,
                    communityId
            );

            assertEquals(0, count, table);
        }
    }


    @Test
    void shouldRejectDeleteByNonOwner() throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID outsiderId = createUser();

        UUID communityId = createCommunity(ownerId, "Private");

        jdbcTemplate.update(
                """
                INSERT INTO community_members
                    (community_id, user_id, role)
                VALUES (?, ?, 'member')
                """,
                communityId,
                memberId
        );

        mockMvc.perform(delete("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(memberId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code")
                        .value("forbidden"));

        mockMvc.perform(delete("/communities/{id}", communityId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsiderId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(delete("/communities/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(delete("/communities/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM communities WHERE id = ?",
                Integer.class,
                communityId
        );

        assertEquals(1, count);
    }


    @Test
    void shouldRejectInvalidNamesOnRename() throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId, "Original");

        String[] invalidBodies = {
                "{\"name\":\"a\"}",
                "{\"name\":\"   \"}",
                "{\"name\":\"" + "a".repeat(101) + "\"}",
                "{}",
                "{\"name\":null}",
                "{invalid json}"
        };

        for (String json : invalidBodies) {
            mockMvc.perform(patch("/communities/{id}", communityId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code")
                            .value("validation_error"));
        }

        assertEquals("Original", jdbcTemplate.queryForObject(
                "SELECT name FROM communities WHERE id = ?",
                String.class,
                communityId
        ));
    }


    @Test
    void shouldRejectUnauthorizedAndUnknownCommunityChanges()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId, "Original");

        mockMvc.perform(patch("/communities/{id}", communityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Changed\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));

        mockMvc.perform(delete("/communities/{id}", communityId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));

        mockMvc.perform(patch("/communities/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Changed\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));
    }


    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
