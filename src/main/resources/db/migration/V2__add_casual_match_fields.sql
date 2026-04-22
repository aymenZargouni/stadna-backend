-- Add match type and casual match specific fields to matches table
ALTER TABLE matches 
ADD COLUMN match_type VARCHAR(20) DEFAULT 'TOURNAMENT' NOT NULL,
ADD COLUMN creator_user_id BIGINT,
ADD COLUMN skill_level VARCHAR(20),
ADD COLUMN is_private BOOLEAN DEFAULT FALSE,
ADD COLUMN match_code VARCHAR(20),
ADD COLUMN description VARCHAR(500);

-- Create indexes for better query performance
CREATE INDEX idx_match_type ON matches(match_type);
CREATE INDEX idx_creator_user_id ON matches(creator_user_id);
CREATE INDEX idx_skill_level ON matches(skill_level);
CREATE INDEX idx_is_private ON matches(is_private);

-- Update existing records to TOURNAMENT type
UPDATE matches SET match_type = 'TOURNAMENT' WHERE match_type IS NULL;
