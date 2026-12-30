-- =============================================================================
-- PoultryHub Safe Performance Indexes Script (MySQL 8+)
-- Does NOT drop any tables or delete/modify existing data.
-- Run against the corresponding local MySQL microservice databases.
-- Note: MySQL does not support "CREATE INDEX IF NOT EXISTS", so each statement
-- is intended to be executed once during schema optimization.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. poultry_auth_db
-- -----------------------------------------------------------------------------
-- Note: `users.email` already has UNIQUE KEY `email`, so `idx_users_email` is redundant
-- and can optionally be dropped in a maintenance window.
-- `farmers.user_id` already has UNIQUE KEY `user_id`, so `idx_farmers_user` is redundant.
-- No new indexes required on poultry_auth_db.

-- -----------------------------------------------------------------------------
-- 2. poultry_operations_db
-- -----------------------------------------------------------------------------
USE poultry_operations_db;

-- Farmer active/history batch lookups: WHERE farmer_id = ? AND status = ? ORDER BY start_date DESC
CREATE INDEX idx_batches_farmer_status_start ON batches (farmer_id, status, start_date);

-- CEO multi-farm report filtering: WHERE farm_id = ? AND status = ?
CREATE INDEX idx_batches_farm_status ON batches (farm_id, status);

-- CEO active/completed batch listings: WHERE status = ? ORDER BY start_date
CREATE INDEX idx_batches_status_start ON batches (status, start_date);

-- Batch child-table chronological queries (eliminates filesort on remote MySQL)
CREATE INDEX idx_sales_batch_date ON sales (batch_id, sale_date);
CREATE INDEX idx_expenses_batch_date ON expenses (batch_id, expense_date);
CREATE INDEX idx_feed_loads_batch_date ON feed_loads (batch_id, load_date);
CREATE INDEX idx_vaccines_batch_date ON vaccines (batch_id, given_date);
CREATE INDEX idx_remarks_batch_date ON remarks (batch_id, remark_date);

-- Note: `daily_records` already has UNIQUE KEY `uq_daily_batch_date (batch_id, record_date)`,
-- which covers both point lookups and ordered range scans by batch_id, record_date.

-- -----------------------------------------------------------------------------
-- 3. poultry_ai_db
-- -----------------------------------------------------------------------------
USE poultry_ai_db;

-- AI chat conversation history sidebar: WHERE user_id = ? ORDER BY updated_at DESC
CREATE INDEX idx_chat_conv_user_updated ON chat_conversations (user_id, updated_at);
