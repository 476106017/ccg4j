-- Add missing columns to user_account table
ALTER TABLE user_account ADD COLUMN IF NOT EXISTS activity_score INTEGER DEFAULT 0;
ALTER TABLE user_account ADD COLUMN IF NOT EXISTS last_login_date DATE;
ALTER TABLE user_account ADD COLUMN IF NOT EXISTS last_daily_win_date DATE;

-- Ensure test user exists
INSERT INTO user_account (username, password, tickets, arcane_dust, match_rating)
VALUES ('zengdm', '123456', 100, 1000, 1200)
ON CONFLICT (username) DO NOTHING;
