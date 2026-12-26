-- PropSell AI database schema.
-- Written with plain SQL types that work on PostgreSQL and H2. If you move to another database,
-- check this file and change only what that database needs.

CREATE TABLE id_counter (
    name       VARCHAR(50) PRIMARY KEY,
    next_value BIGINT NOT NULL
);
INSERT INTO id_counter (name, next_value) VALUES ('property', 1045);

CREATE TABLE properties (
    id            VARCHAR(32) PRIMARY KEY,
    property_type VARCHAR(20)  NOT NULL,
    title         VARCHAR(200) NOT NULL,
    location      VARCHAR(200) NOT NULL,
    price_m       DOUBLE PRECISION NOT NULL,
    beds          INTEGER,
    baths         INTEGER,
    area_sqft     DOUBLE PRECISION,
    perches       DOUBLE PRECISION,
    ai_match      INTEGER,
    description   VARCHAR(4000),
    image         VARCHAR(2000),
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE conversations (
    id                    VARCHAR(64) PRIMARY KEY,
    channel               VARCHAR(20)  NOT NULL,
    external_id           VARCHAR(128) NOT NULL,
    name                  VARCHAR(200) NOT NULL,
    phone                 VARCHAR(40),
    urgency               VARCHAR(10)  NOT NULL,
    buy_intent            INTEGER      NOT NULL,
    property_interest     VARCHAR(300) NOT NULL,
    unread                BOOLEAN      NOT NULL,
    ai_active             BOOLEAN      NOT NULL,
    started_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    last_message_at       TIMESTAMP WITH TIME ZONE,
    last_buyer_message_at TIMESTAMP WITH TIME ZONE,
    follow_ups_sent       INTEGER      NOT NULL,
    CONSTRAINT uq_conversation_channel_external UNIQUE (channel, external_id)
);

CREATE TABLE messages (
    conversation_id VARCHAR(64) NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sort_order      INTEGER     NOT NULL,
    message_id      VARCHAR(64) NOT NULL,
    sender          VARCHAR(10) NOT NULL,
    body            VARCHAR(4096) NOT NULL,
    sent_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    status          VARCHAR(10) NOT NULL,
    external_id     VARCHAR(128),
    PRIMARY KEY (conversation_id, sort_order)
);
CREATE INDEX idx_messages_external_id ON messages (external_id);

CREATE TABLE activity (
    conversation_id VARCHAR(64) NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sort_order      INTEGER     NOT NULL,
    activity_id     VARCHAR(64) NOT NULL,
    activity_type   VARCHAR(20) NOT NULL,
    title           VARCHAR(200) NOT NULL,
    detail          VARCHAR(1000) NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (conversation_id, sort_order)
);

CREATE TABLE conversation_profile (
    conversation_id VARCHAR(64) NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sort_order      INTEGER     NOT NULL,
    label           VARCHAR(100) NOT NULL,
    entry_value     VARCHAR(300) NOT NULL,
    PRIMARY KEY (conversation_id, sort_order)
);

CREATE TABLE conversation_listings (
    conversation_id VARCHAR(64) NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sort_order      INTEGER     NOT NULL,
    property_id     VARCHAR(32) NOT NULL,
    match_score     INTEGER     NOT NULL,
    PRIMARY KEY (conversation_id, sort_order)
);

CREATE TABLE visits (
    id             VARCHAR(64) PRIMARY KEY,
    buyer_id       VARCHAR(64),
    buyer_name     VARCHAR(200) NOT NULL,
    property_title VARCHAR(200) NOT NULL,
    visit_date     DATE        NOT NULL,
    visit_time     TIME        NOT NULL,
    status         VARCHAR(10) NOT NULL,
    urgency        VARCHAR(10) NOT NULL,
    CONSTRAINT uq_visit_slot UNIQUE (visit_date, visit_time)
);

CREATE TABLE workflows (
    id                     VARCHAR(64) PRIMARY KEY,
    name                   VARCHAR(200) NOT NULL,
    last_edited_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at           TIMESTAMP WITH TIME ZONE,
    draft_pause_on_human   BOOLEAN NOT NULL,
    draft_quiet_hours      BOOLEAN NOT NULL,
    draft_optimized_timing BOOLEAN NOT NULL,
    pub_pause_on_human     BOOLEAN NOT NULL,
    pub_quiet_hours        BOOLEAN NOT NULL,
    pub_optimized_timing   BOOLEAN NOT NULL
);

CREATE TABLE workflow_draft_steps (
    workflow_id VARCHAR(64) NOT NULL REFERENCES workflows (id) ON DELETE CASCADE,
    sort_order  INTEGER     NOT NULL,
    step_id     VARCHAR(64) NOT NULL,
    kind        VARCHAR(20) NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    stat        VARCHAR(200) NOT NULL,
    enabled     BOOLEAN     NOT NULL,
    wait_days   INTEGER     NOT NULL,
    is_trigger  BOOLEAN     NOT NULL,
    PRIMARY KEY (workflow_id, sort_order)
);

CREATE TABLE workflow_published_steps (
    workflow_id VARCHAR(64) NOT NULL REFERENCES workflows (id) ON DELETE CASCADE,
    sort_order  INTEGER     NOT NULL,
    step_id     VARCHAR(64) NOT NULL,
    kind        VARCHAR(20) NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    stat        VARCHAR(200) NOT NULL,
    enabled     BOOLEAN     NOT NULL,
    wait_days   INTEGER     NOT NULL,
    is_trigger  BOOLEAN     NOT NULL,
    PRIMARY KEY (workflow_id, sort_order)
);
