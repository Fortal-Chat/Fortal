package com.fortal.server.repository;

import com.fortal.server.dto.MemberResponse;
import com.fortal.server.dto.PublicUserResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class CommunityMemberRepository {
    public final JdbcTemplate jdbcTemplate;

    public CommunityMemberRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MemberResponse> findAllByCommunity(
            UUID communityId
    ) {
        String sql = """
                SELECT
                    u.id AS user_id,
                    u.username,
                    cm.role,
                    cm.joined_at
                FROM community_members cm
                JOIN users u
                    ON u.id = cm.user_id
                WHERE cm.community_id = ?
                ORDER BY
                    CASE WHEN cm.role = 'owner'
                        THEN 0
                        ELSE 1
                    END,
                    cm.joined_at, cm.user_id
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MemberResponse(
                        new PublicUserResponse(
                                rs.getObject(
                                        "user_id",
                                        UUID.class
                                ),
                                rs.getString("username")
                        ),
                        rs.getString("role"),
                        rs.getTimestamp("joined_at").toInstant()
                ),
                communityId
        );
    }

    public int deleteMember(
            UUID communityId,
            UUID userId
    ) {
        String sql = """
                DELETE FROM community_members
                WHERE community_id = ?
                    AND user_id = ?
                    AND role = 'member'
                """;
        return jdbcTemplate.update(
                sql,
                communityId,
                userId
        );
    }
}
