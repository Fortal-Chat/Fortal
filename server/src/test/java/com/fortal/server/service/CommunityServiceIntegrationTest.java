
package com.fortal.server.service;

import com.fortal.server.BaseIntegrationTest;
import com.fortal.server.dto.CommunityResponse;
import com.fortal.server.repository.CommunityRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

class CommunityServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private CommunityService communityService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private CommunityRepository communityRepository;

    @Test
    void shouldCreateCommunityWithOwnerAndDefaultChannel() {
        UUID userId = createUser();

        CommunityResponse community =
                communityService.create(userId, "  Fortal Team  ");

        assertEquals("Fortal Team", community.name());
        assertEquals(userId, community.ownerId());
        assertNotNull(community.id());
        assertNotNull(community.createdAt());

        String role = jdbcTemplate.queryForObject(
                """
                SELECT role FROM community_members
                WHERE community_id = ? AND user_id = ?
                """,
                String.class,
                community.id(),
                userId
        );

        assertEquals("owner", role);

        String channelName = jdbcTemplate.queryForObject(
                """
                SELECT name FROM channels
                WHERE community_id = ? AND position = 0
                  AND type = 'text'
                """,
                String.class,
                community.id()
        );

        assertEquals("general", channelName);
    }

    @Test
    void shouldRejectInvalidNames() {
        UUID userId = createUser();

        for (String name : List.of(
                "a",
                "   ",
                "a".repeat(101)
        )) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> communityService.create(userId, name)
            );
        }

        assertEquals(0, count(
                "SELECT COUNT(*) FROM communities WHERE owner_id = ?",
                userId
        ));
    }

    @Test
    void shouldListOnlyUserCommunitiesInJoiningOrder() {
        UUID userA = createUser();
        UUID userB = createUser();

        CommunityResponse first =
                communityService.create(userA, "First");

        CommunityResponse second =
                communityService.create(userA, "Second");

        communityService.create(userB, "Private");

        // Фиксируем даты для детерминированной сортировки.
        jdbcTemplate.update(
                """
                UPDATE community_members
                SET joined_at = ?
                WHERE community_id = ?
                """,
                Timestamp.from(Instant.parse("2026-01-02T00:00:00Z")),
                first.id()
        );

        jdbcTemplate.update(
                """
                UPDATE community_members
                SET joined_at = ?
                WHERE community_id = ?
                """,
                Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")),
                second.id()
        );

        List<UUID> ids = communityService.listForUser(userA)
                .stream()
                .map(CommunityResponse::id)
                .toList();

        assertEquals(List.of(second.id(), first.id()), ids);
    }

    @Test
    void shouldRollbackWhenChannelCreationFails() {
        UUID userId = createUser();

        doThrow(new IllegalStateException("Channel insert failed"))
                .when(communityRepository)
                .saveDefaultChannel(any(UUID.class), any(UUID.class));

        assertThrows(
                IllegalStateException.class,
                () -> communityService.create(userId, "Rollback Test")
        );

        assertEquals(0, count(
                "SELECT COUNT(*) FROM communities WHERE owner_id = ?",
                userId
        ));

        assertEquals(0, count(
                "SELECT COUNT(*) FROM community_members WHERE user_id = ?",
                userId
        ));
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

    private int count(String sql, UUID id) {
        return jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                id
        );
    }
}
