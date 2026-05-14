CREATE TABLE app_user (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(120) NOT NULL,
    quit_date       DATE,
    daily_vape_cost NUMERIC(10, 2),
    telegram_chat_id BIGINT,
    role            VARCHAR(32) NOT NULL DEFAULT 'USER',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE check_in (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    check_date  DATE NOT NULL,
    status      VARCHAR(16) NOT NULL,
    note        TEXT,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    UNIQUE (user_id, check_date)
);

CREATE TABLE craving (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    intensity   SMALLINT NOT NULL CHECK (intensity BETWEEN 1 AND 10),
    trigger     VARCHAR(64),
    note        TEXT,
    resisted    BOOLEAN NOT NULL
);

CREATE INDEX idx_check_in_user_date ON check_in (user_id, check_date DESC);
CREATE INDEX idx_craving_user_time  ON craving (user_id, occurred_at DESC);

CREATE TABLE achievement (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(64) NOT NULL UNIQUE,
    title       VARCHAR(128) NOT NULL,
    description TEXT NOT NULL,
    days_clean  INTEGER NOT NULL
);

CREATE TABLE user_achievement (
    user_id        BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    achievement_id BIGINT NOT NULL REFERENCES achievement(id),
    awarded_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, achievement_id)
);
