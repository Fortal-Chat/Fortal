package com.fortal.server.repository;

import com.fortal.server.dto.ChannelResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Repository
public class ChannelRepository {
    private final JdbcTemplate jdbcTemplate;

    public ChannelRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ChannelResponse> findAllByCommunity(
            UUID communityId
    ) {
        String sql = """
                SELECT
                    id,
                    community_id,
                    name,
                    type,
                    position,
                    created_at
                FROM channels
                WHERE community_id = ?
                ORDER BY position
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapChannel(rs),
                communityId
        );
    }


    public boolean lockCommunity(UUID communityId) {
        String sql = """
            SELECT id
            FROM communities
            WHERE id = ?
            FOR UPDATE
            """;

        return Boolean.TRUE.equals(
                jdbcTemplate.query(
                        sql,
                        ResultSet::next,
                        communityId
                )
        );
    }

    public int nextPosition(UUID communityId) {
        String sql = """
            SELECT COALESCE(MAX(position), -1) + 1
            FROM channels
            WHERE community_id = ?
            """;

        return requireNonNull(
                jdbcTemplate.queryForObject(
                        sql,
                        Integer.class,
                        communityId
                ),
                "Next channel position must not be null"
        );
    }

    public void save(
            UUID channelId,
            UUID communityId,
            String name,
            int position
    ) {
        String sql = """
            INSERT INTO channels (
                id,
                community_id,
                name,
                type,
                position
            )
            VALUES (?, ?, ?, 'text', ?)
            """;

        jdbcTemplate.update(
                sql,
                channelId,
                communityId,
                name,
                position
        );
    }

    public Optional<ChannelResponse> findById(UUID channelId) {
        String sql = """
            SELECT
                id,
                community_id,
                name,
                type,
                position,
                created_at
            FROM channels
            WHERE id = ?
            """;

        return jdbcTemplate.query(
                sql,
                rs -> {
                    if (!rs.next()) {
                        return Optional.empty();
                    }

                    return Optional.of(mapChannel(rs));
                },
                channelId
        );
    }


    public int updateName(UUID channelId, String name) {
        String sql = """
            UPDATE channels
            SET name = ?
            WHERE id = ?
            """;

        return jdbcTemplate.update(
                sql,
                name,
                channelId
        );
    }

    public int deleteById(UUID channelId) {
        String sql = """
            DELETE FROM channels
            WHERE id = ?
            """;

        return jdbcTemplate.update(sql, channelId);
    }

    public List<Integer> findPositionsAfter(
            UUID communityId,
            int position
    ) {
        String sql = """
            SELECT position
            FROM channels
            WHERE community_id = ?
              AND position > ?
            ORDER BY position
            """;

        return jdbcTemplate.queryForList(
                sql,
                Integer.class,
                communityId,
                position
        );
    }

    public int decrementPosition(
            UUID communityId,
            int oldPosition
    ) {
        String sql = """
            UPDATE channels
            SET position = position - 1
            WHERE community_id = ?
              AND position = ?
            """;

        return jdbcTemplate.update(
                sql,
                communityId,
                oldPosition
        );
    }


    private ChannelResponse mapChannel(
            ResultSet rs
    ) throws SQLException {
        return new ChannelResponse(
                rs.getObject("id", UUID.class),
                rs.getObject("community_id", UUID.class),
                rs.getString("name"),
                rs.getString("type"),
                rs.getInt("position"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
