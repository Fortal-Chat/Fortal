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
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class CommunityInviteControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldCreateInviteAsOwner() throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        String response = mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                ))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.community.id")
                        .value(communityId.toString()))
                .andExpect(jsonPath("$.community.name")
                        .value("Fortal Team"))
                .andExpect(jsonPath("$.expires_at").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String code = JsonPath.read(response, "$.code");
        String expiresAt = JsonPath.read(
                response,
                "$.expires_at"
        );

        assertTrue(code.matches("[A-Za-z0-9]{8}"));

        assertTrue(
                Instant.parse(expiresAt).isAfter(
                        Instant.now().plus(6, ChronoUnit.DAYS)
                )
        );

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM invites
                WHERE code = ?
                  AND community_id = ?
                  AND created_by = ?
                """,
                Integer.class,
                code,
                communityId,
                ownerId
        );

        assertEquals(1, count);
    }

    @Test
    void shouldAllowMembersButRejectOutsiders()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID outsiderId = createUser();

        UUID communityId = createCommunity(ownerId);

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

        mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(memberId)
                                ))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").isString());

        mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(outsiderId)
                                ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(
                        post("/communities/{id}/invites", communityId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        post("/communities/not-a-uuid/invites")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));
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
        String response = mockMvc.perform(
                        post("/communities")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"name":"Fortal Team"}
                                        """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(
                JsonPath.read(response, "$.id")
        );
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
