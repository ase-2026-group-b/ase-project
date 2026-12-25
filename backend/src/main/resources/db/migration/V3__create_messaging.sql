-- Private conversations. Who takes part is stored in conversation_participants, so the same
-- tables work for two contacts and for an applicant with a whole recruiting team.
CREATE TABLE conversations (
    id         BIGSERIAL   PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL
);

-- Messages are kept permanently, so the history is available whenever a chat is opened again.
CREATE TABLE messages (
    id              BIGSERIAL     PRIMARY KEY,
    conversation_id BIGINT        NOT NULL REFERENCES conversations (id),
    sender_id       BIGINT        NOT NULL REFERENCES users (id),
    content         VARCHAR(4000) NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL
);

-- Supports loading the newest messages of one conversation.
CREATE INDEX idx_messages_conversation ON messages (conversation_id, id);

-- Membership in a conversation; last_read_message_id is the basis for the unread counter.
CREATE TABLE conversation_participants (
    id                   BIGSERIAL PRIMARY KEY,
    conversation_id      BIGINT    NOT NULL REFERENCES conversations (id),
    user_id              BIGINT    NOT NULL REFERENCES users (id),
    last_read_message_id BIGINT    NOT NULL DEFAULT 0,
    UNIQUE (conversation_id, user_id)
);

CREATE INDEX idx_conversation_participants_user ON conversation_participants (user_id);

-- Contact requests and accepted contacts. The conversation is created when a request is accepted.
CREATE TABLE contacts (
    id              BIGSERIAL   PRIMARY KEY,
    requester_id    BIGINT      NOT NULL REFERENCES users (id),
    addressee_id    BIGINT      NOT NULL REFERENCES users (id),
    status          VARCHAR(20) NOT NULL,
    conversation_id BIGINT      UNIQUE REFERENCES conversations (id),
    created_at      TIMESTAMPTZ NOT NULL,
    CHECK (requester_id <> addressee_id)
);

-- Only one contact per pair of users, no matter who sent the request.
CREATE UNIQUE INDEX uq_contacts_pair
    ON contacts (LEAST(requester_id, addressee_id), GREATEST(requester_id, addressee_id));

CREATE INDEX idx_contacts_addressee ON contacts (addressee_id);

-- Private notifications, visible only to the recipient.
-- reference_id points to the related contact, conversation or application, depending on the type.
CREATE TABLE notifications (
    id           BIGSERIAL    PRIMARY KEY,
    recipient_id BIGINT       NOT NULL REFERENCES users (id),
    type         VARCHAR(40)  NOT NULL,
    text         VARCHAR(500) NOT NULL,
    reference_id BIGINT       NOT NULL,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_notifications_recipient ON notifications (recipient_id, created_at DESC);
