package com.fortal.server.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Repository
public class InviteRepository {
    private final JdbcTemplate jdbcTemplate;

    public InviteRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean save(
            String code,
            UUID communityId,
            UUID createdBy,
            Instant expiresAt
    ) {
        String sql = """
                INSERT INTO invites (
                    code,
                    community_id,
                    created_by,
                    expires_at
                )
                VALUES (?, ?, ?, ?)
                ON CONFLICT (code) DO NOTHING
                """;

        int inserted = jdbcTemplate.update(
                sql,
                code,
                communityId,
                createdBy,
                Timestamp.from(expiresAt)
        );
        return inserted == 1;
    }
}
