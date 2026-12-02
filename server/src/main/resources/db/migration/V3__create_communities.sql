CREATE TABLE communities (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    owner_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT communities_owner_fk FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT communities_name_length_check CHECK (char_length(name) BETWEEN 2 AND 100)
);

CREATE TABLE community_members (
    community_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role VARCHAR(10) NOT NULL,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT community_members_pk PRIMARY KEY (community_id, user_id),
    CONSTRAINT community_members_community_fk FOREIGN KEY (community_id) REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT community_members_user_fk FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT community_members_role_check CHECK (role IN ('owner', 'member'))
);

CREATE UNIQUE INDEX community_members_one_owner_idx ON community_members (community_id) WHERE role = 'owner';

CREATE INDEX community_members_user_joined_idx ON community_members (user_id, joined_at, community_id);

CREATE TABLE channels (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    name VARCHAR(32) NOT NULL,
    type VARCHAR(16) NOT NULL DEFAULT 'text',
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT channels_community_fk FOREIGN KEY (community_id) REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT channels_name_unique UNIQUE (community_id, name),
    CONSTRAINT channels_position_unique UNIQUE (community_id, position),
    CONSTRAINT channels_position_check CHECK (position >= 0),
    CONSTRAINT channels_type_check CHECK (type = 'text'),
    CONSTRAINT channels_name_check CHECK (name ~ '^[a-z0-9_-]{1,32}$')
);
