ALTER TABLE reviews
    ADD COLUMN is_moderated TINYINT(1) NOT NULL DEFAULT 1;

CREATE INDEX idx_reviews_moderated ON reviews (is_moderated);
