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
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class CommunityMemberControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldListOwnerFirstAndMembersByJoinDate()
            throws Exception {
        UUID ownerId = createUser();
        UUID earlyId = createUser();
        UUID lateId = createUser();

        UUID communityId = createCommunity(ownerId);

        // Намеренно добавляем позднего участника первым
        addMember(
                communityId,
                lateId,
                "2026-01-03T00:00:00Z"
        );

        addMember(
                communityId,
                earlyId,
                "2026-01-02T00:00:00Z"
        );

        for (UUID requesterId : new UUID[]{ownerId, earlyId}) {
            mockMvc.perform(get(
                            "/communities/{id}/members",
                            communityId
                    )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    bearer(requesterId)
                            ))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(3))
                    .andExpect(jsonPath("$.items[0].user.id")
                            .value(ownerId.toString()))
                    .andExpect(jsonPath("$.items[0].role")
                            .value("owner"))
                    .andExpect(jsonPath("$.items[1].user.id")
                            .value(earlyId.toString()))
                    .andExpect(jsonPath("$.items[1].role")
                            .value("member"))
                    .andExpect(jsonPath("$.items[2].user.id")
                            .value(lateId.toString()))
                    .andExpect(jsonPath("$.items[2].role")
                            .value("member"))
                    .andExpect(jsonPath("$.items[0].user.username")
                            .isString())
                    .andExpect(jsonPath("$.items[0].joined_at")
                            .isString())
                    .andExpect(jsonPath("$.items[0].user.email")
                            .doesNotExist())
                    .andExpect(jsonPath("$.items[1].user.email")
                            .doesNotExist())
                    .andExpect(jsonPath("$.items[2].user.email")
                            .doesNotExist());
        }
    }

    @Test
    void shouldHideMembersFromOutsiders()
            throws Exception {
        UUID ownerId = createUser();
        UUID outsiderId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(get(
                        "/communities/{id}/members",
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
                        "/communities/{id}/members",
                        UUID.randomUUID()
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        mockMvc.perform(get(
                        "/communities/not-a-uuid/members"
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));
    }

    @Test
    void shouldRequireAuthenticationForMemberList()
            throws Exception {
        mockMvc.perform(get(
                        "/communities/{id}/members",
                        UUID.randomUUID()
                ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));
    }


    @Test
    void shouldLeaveCommunityAndLoseAccess()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID communityId = createCommunity(ownerId);

        addMember(
                communityId,
                memberId,
                "2026-01-02T00:00:00Z"
        );

        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                """,
                Integer.class,
                communityId,
                memberId
        );

        assertEquals(0, count);

        // Сообщество больше не доступно
        mockMvc.perform(get("/communities/{id}", communityId)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Каналы тоже недоступны
        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound());

        // Список участников недоступен
        mockMvc.perform(get(
                        "/communities/{id}/members",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound());

        // Сообщество исчезает из личного списка
        mockMvc.perform(get("/communities")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));

        // Владелец по-прежнему видит сообщество
        mockMvc.perform(get(
                        "/communities/{id}/members",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].role")
                        .value("owner"));

        // Повторный выход возвращает 404
        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));
    }


    @Test
    void shouldRejectCommunityOwnerLeaving()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("owner_cannot_leave"));

        Integer owners = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                  AND role = 'owner'
                """,
                Integer.class,
                communityId,
                ownerId
        );

        assertEquals(1, owners);

        mockMvc.perform(get("/communities/{id}", communityId)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isOk());
    }


    @Test
    void shouldRejectInvalidLeaveRequests()
            throws Exception {
        UUID ownerId = createUser();
        UUID outsiderId = createUser();
        UUID communityId = createCommunity(ownerId);

        // Неучастник
        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(outsiderId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Несуществующее сообщество
        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        UUID.randomUUID()
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Некорректный UUID
        mockMvc.perform(delete(
                        "/communities/not-a-uuid/members/me"
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Нет JWT
        mockMvc.perform(delete(
                        "/communities/{id}/members/me",
                        communityId
                ))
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


    @Test
    void shouldRemoveMemberAndRevokeAccess()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID communityId = createCommunity(ownerId);

        addMember(
                communityId,
                memberId,
                "2026-01-02T00:00:00Z"
        );

        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        memberId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                """,
                Integer.class,
                communityId,
                memberId
        );

        assertEquals(0, count);

        // Исключённый пользователь больше
        // не видит сообщество.
        mockMvc.perform(get(
                        "/communities/{id}",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Каналы также недоступны.
        mockMvc.perform(get(
                        "/communities/{id}/channels",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound());

        // Список участников недоступен.
        mockMvc.perform(get(
                        "/communities/{id}/members",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isNotFound());

        // Сообщество исчезает из списка пользователя.
        mockMvc.perform(get("/communities")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()")
                        .value(0));

        // Владелец остаётся в сообществе.
        mockMvc.perform(get(
                        "/communities/{id}/members",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()")
                        .value(1))
                .andExpect(jsonPath("$.items[0].role")
                        .value("owner"));
    }


    @Test
    void shouldRejectRemovingOwnerOrUnknownMember()
            throws Exception {
        UUID ownerId = createUser();
        UUID communityId = createCommunity(ownerId);

        // Владелец пытается исключить себя.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        ownerId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code")
                        .value("owner_cannot_leave"));

        // Целевого пользователя нет в сообществе.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        UUID.randomUUID()
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Убеждаемся, что владелец остался.
        Integer ownerCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                  AND role = 'owner'
                """,
                Integer.class,
                communityId,
                ownerId
        );

        assertEquals(1, ownerCount);
    }


    @Test
    void shouldAllowOnlyOwnerToRemoveMembers()
            throws Exception {
        UUID ownerId = createUser();
        UUID memberId = createUser();
        UUID targetId = createUser();
        UUID outsiderId = createUser();

        UUID communityId = createCommunity(ownerId);

        addMember(
                communityId,
                memberId,
                "2026-01-02T00:00:00Z"
        );

        addMember(
                communityId,
                targetId,
                "2026-01-03T00:00:00Z"
        );

        // Обычный участник не может исключать других.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        targetId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(memberId)
                        ))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code")
                        .value("forbidden"));

        // Посторонний получает 404.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        targetId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(outsiderId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Нет токена.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        communityId,
                        targetId
                ))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("unauthorized"));

        // Некорректный UUID целевого пользователя.
        mockMvc.perform(delete(
                        "/communities/{id}/members/not-a-uuid",
                        communityId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Несуществующее сообщество.
        mockMvc.perform(delete(
                        "/communities/{id}/members/{userId}",
                        UUID.randomUUID(),
                        targetId
                )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(ownerId)
                        ))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code")
                        .value("not_found"));

        // Проверяем, что предыдущие запросы
        // не удалили целевого участника.
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM community_members
                WHERE community_id = ?
                  AND user_id = ?
                """,
                Integer.class,
                communityId,
                targetId
        );

        assertEquals(1, count);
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

    private void addMember(
            UUID communityId,
            UUID userId,
            String joinedAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO community_members (
                    community_id,
                    user_id,
                    role,
                    joined_at
                )
                VALUES (?, ?, 'member', ?)
                """,
                communityId,
                userId,
                Timestamp.from(Instant.parse(joinedAt))
        );
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtService.generateToken(userId);
    }
}
