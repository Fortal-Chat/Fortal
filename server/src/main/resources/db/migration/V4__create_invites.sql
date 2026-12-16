CREATE TABLE invites
(
    code         VARCHAR(8) PRIMARY KEY,
    community_id UUID        NOT NULL
        REFERENCES communities (id) ON DELETE CASCADE,
    created_by   UUID        NOT NULL
        REFERENCES users (id),
    expires_at   TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT invites_code_check
        CHECK (code ~ '^[A-Za-z0-9]{8}$')
);

CREATE INDEX invites_community_idx
    ON invites (community_id);
