-- Schema ban đầu cho GeoGuard AI.
-- gen_random_uuid() có sẵn từ PostgreSQL 13, không cần extension.

CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(150),
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE analyses (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID REFERENCES users (id) ON DELETE CASCADE,
    file_name             VARCHAR(255) NOT NULL,
    image_key             VARCHAR(500),
    mime_type             VARCHAR(50)  NOT NULL,
    risk_level            VARCHAR(10)  NOT NULL
        CHECK (risk_level IN ('NONE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    verdict               VARCHAR(20)  NOT NULL
        CHECK (verdict IN ('LANDSLIDE', 'NO_LANDSLIDE', 'UNCERTAIN', 'NOT_APPLICABLE')),
    probability           DOUBLE PRECISION NOT NULL,
    confidence            DOUBLE PRECISION NOT NULL,
    affected_area_percent DOUBLE PRECISION NOT NULL,
    conclusion            TEXT NOT NULL,
    explanation           TEXT,
    recommendations       JSONB NOT NULL DEFAULT '[]'::jsonb,
    evidence              JSONB NOT NULL DEFAULT '[]'::jsonb,
    image_notes           TEXT,
    provider              VARCHAR(30)  NOT NULL,
    model_name            VARCHAR(100),
    raw_response          JSONB,
    processing_ms         INTEGER NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_analyses_user_created ON analyses (user_id, created_at DESC);
CREATE INDEX idx_analyses_risk_level ON analyses (risk_level);

CREATE TABLE regions (
    id           BIGSERIAL PRIMARY KEY,
    analysis_id  UUID NOT NULL REFERENCES analyses (id) ON DELETE CASCADE,
    idx          INTEGER NOT NULL,
    label        VARCHAR(150) NOT NULL,
    polygon      JSONB NOT NULL,
    area_percent DOUBLE PRECISION NOT NULL,
    confidence   DOUBLE PRECISION NOT NULL,
    reason       TEXT
);

CREATE INDEX idx_regions_analysis ON regions (analysis_id);
