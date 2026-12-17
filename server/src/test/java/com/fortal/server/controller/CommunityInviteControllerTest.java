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


    @Test
    void shouldGetInviteAsAnyAuthenticatedUser()
            throws Exception {
        UUID ownerId = createUser();
        UUID otherUserId = createUser();
        UUID communityId = createCommunity(ownerId);

        String createdResponse = mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                ))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String code = JsonPath.read(
                createdResponse,
                "$.code"
        );

        String expiresAt = JsonPath.read(
                createdResponse,
                "$.expires_at"
        );

        // Пользователь ещё не состоит в сообществе.
        mockMvc.perform(get("/invites/{code}", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(otherUserId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.community.id")
                        .value(communityId.toString()))
                .andExpect(jsonPath("$.community.name")
                        .value("Fortal Team"))
                .andExpect(jsonPath("$.expires_at")
                        .value(expiresAt));
    }


    @Test
    void shouldRejectUnknownAndExpiredInvites()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(get("/invites/missing0")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("invite_not_found"));

        String response = mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                ))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String code = JsonPath.read(response, "$.code");

        // Делаем приглашение просроченным в БД.
        jdbcTemplate.update(
                """
                UPDATE invites
                SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
                WHERE code = ?
                """,
                code
        );

        mockMvc.perform(get("/invites/{code}", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("invite_not_found"));
    }


    @Test
    void shouldRequireAuthenticationAndReturnCurrentCommunityName()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        String response = mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(ownerId)
                                ))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String code = JsonPath.read(response, "$.code");

        mockMvc.perform(get("/invites/{code}", code))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));

        jdbcTemplate.update(
                """
                UPDATE communities
                SET name = 'Renamed Team'
                WHERE id = ?
                """,
                communityId
        );

        mockMvc.perform(get("/invites/{code}", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.community.name")
                        .value("Renamed Team"));
    }


    @Test
    void shouldAcceptInviteAndAddCommunityToUserList()
            throws Exception {
        UUID ownerId = createUser();
        UUID newMemberId = createUser();
        UUID communityId = createCommunity(ownerId);

        String code = createInvite(communityId, ownerId);

        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(newMemberId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(communityId.toString()))
                .andExpect(jsonPath("$.name")
                        .value("Fortal Team"))
                .andExpect(jsonPath("$.owner_id")
                        .value(ownerId.toString()))
                .andExpect(jsonPath("$.created_at").isString());

        String role = jdbcTemplate.queryForObject(
                """
                SELECT role
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                """,
                String.class,
                communityId,
                newMemberId
        );

        assertEquals("member", role);

        mockMvc.perform(get("/communities")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(newMemberId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id")
                        .value(communityId.toString()));
    }


    @Test
    void shouldRejectAlreadyMemberButAllowAnotherUser()
            throws Exception {
        UUID ownerId = createUser();
        UUID firstUserId = createUser();
        UUID secondUserId = createUser();
        UUID communityId = createCommunity(ownerId);

        String code = createInvite(communityId, ownerId);

        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(firstUserId)
                        ))
                .andExpect(status().isOk());

        // Повторное принятие тем же пользователем.
        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(firstUserId)
                        ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("already_member"));

        // Владелец тоже уже является участником.
        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("already_member"));

        // Другой пользователь может использовать тот же код.
        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(secondUserId)
                        ))
                .andExpect(status().isOk());

        Integer members = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                """,
                Integer.class,
                communityId
        );

        assertEquals(3, members);
    }


    @Test
    void shouldRejectUnknownAndExpiredInviteOnAccept()
            throws Exception {
        UUID ownerId = createUser();
        UUID newUserId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(post("/invites/missing0/accept")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(newUserId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("invite_not_found"));

        String code = createInvite(communityId, ownerId);

        jdbcTemplate.update(
                """
                UPDATE invites
                SET expires_at = CURRENT_TIMESTAMP
                                 - INTERVAL '1 second'
                WHERE code = ?
                """,
                code
        );

        mockMvc.perform(post("/invites/{code}/accept", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(newUserId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("invite_not_found"));

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                """,
                Integer.class,
                communityId,
                newUserId
        );

        assertEquals(0, count);
    }


    @Test
    void shouldDeleteInvitesWhenCommunityIsDeleted()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        String code = createInvite(communityId, ownerId);

        mockMvc.perform(delete("/communities/{id}", communityId)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNoContent());

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM invites
                WHERE code = ?
                """,
                Integer.class,
                code
        );

        assertEquals(0, count);

        mockMvc.perform(get("/invites/{code}", code)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("invite_not_found"));
    }


    @Test
    void shouldRequireAuthenticationToAcceptInvite()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        String code = createInvite(communityId, ownerId);

        mockMvc.perform(post("/invites/{code}/accept", code))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));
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

    private String createInvite(
            UUID communityId,
            UUID creatorId
    ) throws Exception {
        String response = mockMvc.perform(
                        post("/communities/{id}/invites", communityId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(creatorId)
                                ))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.code");
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
