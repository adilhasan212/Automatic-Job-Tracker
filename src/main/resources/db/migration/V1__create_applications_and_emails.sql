CREATE TABLE applications (
    id          BIGSERIAL PRIMARY KEY,
    company     VARCHAR(255) NOT NULL,
    role        VARCHAR(255),
    status      VARCHAR(20)  NOT NULL
                CHECK (status IN ('APPLIED', 'INTERVIEW', 'REJECTED', 'OFFER', 'UNKNOWN')),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_applications_company_lower ON applications (LOWER(company));

CREATE TABLE emails (
    id                BIGSERIAL PRIMARY KEY,
    gmail_message_id  VARCHAR(255)  NOT NULL UNIQUE,
    application_id    BIGINT        NOT NULL REFERENCES applications (id) ON DELETE CASCADE,
    sender            VARCHAR(255)  NOT NULL,
    subject           VARCHAR(1000),
    received_at       TIMESTAMPTZ   NOT NULL,
    detected_type     VARCHAR(20)   NOT NULL
                      CHECK (detected_type IN ('APPLIED', 'INTERVIEW', 'REJECTED', 'OFFER', 'UNKNOWN'))
);

CREATE INDEX idx_emails_application_id ON emails (application_id);
