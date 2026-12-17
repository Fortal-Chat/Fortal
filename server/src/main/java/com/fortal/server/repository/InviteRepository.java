package com.fortal.server.repository;

import com.fortal.server.dto.InviteResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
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

    public Optional<InviteResponse> findActiveByCode(
            String code
    ){
        String sql = """
                SELECT
                    i.code,
                    i.expires_at,
                    c.id AS community_id,
                    c.name AS community_name
                FROM invites i
                JOIN communities c
                    ON c.id = i.community_id
                WHERE i.code = ?
                    AND i.expires_at > CURRENT_TIMESTAMP
                """;
        return  jdbcTemplate.query(
                sql,
                rs -> {
                    if(!rs.next()) return Optional.empty();
                    return Optional.of(
                            new InviteResponse(
                                   rs.getString("code"),
                                   new InviteResponse.InviteCommunity(
                                           rs.getObject(
                                                   "community_id",
                                                   UUID.class
                                           ),
                                           rs.getString("community_name")
                                   ),
                                    rs.getTimestamp("expires_at").toInstant()
                            )
                    );
                },
                code
        );
    }
}
