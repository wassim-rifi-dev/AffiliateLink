ALTER TABLE profile_profiles ADD COLUMN IF NOT EXISTS password VARCHAR(255);
ALTER TABLE profile_profiles ADD COLUMN IF NOT EXISTS role VARCHAR(50);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    token_hash  VARCHAR(64)  NOT NULL UNIQUE,
    user_id     BIGINT       NOT NULL,
    expires_at  TIMESTAMP    NOT NULL,
    revoked     BOOLEAN      NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    CONSTRAINT fk_refresh_tokens_profile FOREIGN KEY (user_id) REFERENCES profile_profiles (id)
);
