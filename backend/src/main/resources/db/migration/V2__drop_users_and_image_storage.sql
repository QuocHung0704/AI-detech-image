ALTER TABLE analyses DROP COLUMN user_id;
ALTER TABLE analyses DROP COLUMN image_key;

DROP TABLE users;

CREATE INDEX idx_analyses_created ON analyses (created_at DESC);
