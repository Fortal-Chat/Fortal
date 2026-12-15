package com.fortal.server.repository;

import com.fortal.server.dto.ChannelResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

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
                ORDER BY position ASC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ChannelResponse(
                        rs.getObject("id", UUID.class),
                        rs.getObject("community_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getInt("position"),
                        rs.getTimestamp("created_at").toInstant()
                ),
                communityId
        );
    }
}
