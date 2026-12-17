package com.fortal.server.repository;

import com.fortal.server.dto.CommunityResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CommunityRepository {
    private final JdbcTemplate jdbcTemplate;

    public CommunityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveCommunity(
            UUID id,
            String name,
            UUID ownerId
    ) {
        String sql = """
                INSERT INTO communities (
                    id,
                    name,
                    owner_id
                )
                VALUES (?, ?, ?)
                """;
        jdbcTemplate.update(sql, id, name, ownerId);
    }

    public void saveOwner(
            UUID communityId,
            UUID userId
    ) {
        String sql = """
                INSERT INTO community_members (
                    community_id,
                    user_id,
                    role
                )
                VALUES (?, ?, 'owner')
                """;
        jdbcTemplate.update(sql, communityId, userId);
    }

    public void saveDefaultChannel(
            UUID channelId,
            UUID communityId
    ) {
        String sql = """
                INSERT INTO channels (
                    id,
                    community_id,
                    name,
                    type,
                    position
                )
                VALUES (?, ?, 'general', 'text', 0)
                """;
        jdbcTemplate.update(sql, channelId, communityId);
    }

    public Optional<CommunityResponse> findById(UUID id) {
        String sql = """
                SELECT id, name, owner_id, created_at
                FROM communities
                WHERE ID = ?
                """;
        return jdbcTemplate.query(
                sql,
                rs -> {
                    if(!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapCommunity(rs));
                },
                id
        );
    }

    public List<CommunityResponse> findAllByMember(UUID userId) {
        String sql = """
                SELECT
                    c.id,
                    c.name,
                    c.owner_id,
                    c.created_at
                FROM communities c
                JOIN community_members cm
                    ON cm.community_id = c.id
                WHERE cm.user_id = ?
                ORDER BY cm.joined_at , cm.community_id
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapCommunity(rs),
                userId
        );
    }

    public Optional<String> findRole(
            UUID communityId,
            UUID userId
    ) {
        String sql = """
                SELECT role
                FROM community_members
                WHERE community_id = ? AND user_id = ?
                """;
        return jdbcTemplate.query(
                sql,
                rs -> {
                    if(!rs.next()) return Optional.empty();
                    return Optional.of(rs.getString("role"));
                },
                communityId,
                userId
        );
    }

    public int updateName(UUID communityId, String name) {
        String sql = """
                UPDATE communities
                SET name = ?
                WHERE id = ?
                """;
        return jdbcTemplate.update(sql, name, communityId);
    }

    public int deleteById(UUID communityId) {
        String sql = """
                DELETE FROM communities
                WHERE id = ?
                """;
        return jdbcTemplate.update(sql, communityId);
    }

    public boolean addMember(
            UUID communityId,
            UUID userId
    ) {
        String sql = """
                INSERT INTO community_members (
                    community_id,
                    user_id,
                    role
                )
                VALUES (?, ?, 'member')
                ON CONFLICT ON CONSTRAINT community_members_pk DO NOTHING
                """;
        int inserted = jdbcTemplate.update(
                sql,
                communityId,
                userId
        );
        return inserted == 1;
    }

    private CommunityResponse mapCommunity(
            ResultSet rs
    ) throws SQLException {
        return new CommunityResponse(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getObject("owner_id", UUID.class),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
