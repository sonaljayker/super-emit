CREATE INDEX IF NOT EXISTS idx_videos_title_trgm ON videos USING GIN (title gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_videos_tags_trgm ON videos USING GIN (tags_csv gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_channels_name_trgm ON channels USING GIN (name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_channels_handle_trgm ON channels USING GIN (handle gin_trgm_ops);
