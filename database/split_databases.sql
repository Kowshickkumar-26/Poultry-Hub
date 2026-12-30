-- =============================================================================
-- PoultryHub Monolith -> 3-Microservice MySQL Database Split Script
-- Source DB (preserved untouched): poultry_management
-- Target DBs:
--   1. poultry_auth_db       (users, farmers)
--   2. poultry_operations_db (farms, batches, daily_records, expenses,
--                             feed_loads, feed_stock, remarks, sales, vaccines)
--   3. poultry_ai_db         (knowledge_documents, chat_conversations, chat_messages)
-- =============================================================================

-- =============================================================================
-- 1. AUTHENTICATION & USER MANAGEMENT DATABASE (poultry_auth_db)
-- =============================================================================
CREATE DATABASE IF NOT EXISTS poultry_auth_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE poultry_auth_db;

CREATE TABLE IF NOT EXISTS `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`),
  KEY `idx_users_email` (`email`),
  KEY `idx_users_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `farmers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `farm_id` bigint NOT NULL COMMENT 'Logical reference to poultry_operations_db.farms.id',
  `joined_date` date NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `user_id` (`user_id`),
  KEY `idx_farmers_user` (`user_id`),
  KEY `idx_farmers_farm` (`farm_id`),
  CONSTRAINT `fk_farmers_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `poultry_auth_db`.`users`
  (`id`, `name`, `email`, `password_hash`, `role`, `phone`, `is_active`, `created_at`, `updated_at`)
SELECT `id`, `name`, `email`, `password_hash`, `role`, `phone`, `is_active`, `created_at`, `updated_at`
FROM `poultry_management`.`users`;

INSERT IGNORE INTO `poultry_auth_db`.`farmers`
  (`id`, `user_id`, `farm_id`, `joined_date`, `created_at`)
SELECT `id`, `user_id`, `farm_id`, `joined_date`, `created_at`
FROM `poultry_management`.`farmers`;

-- =============================================================================
-- 2. POULTRY OPERATIONS DATABASE (poultry_operations_db)
-- =============================================================================
CREATE DATABASE IF NOT EXISTS poultry_operations_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE poultry_operations_db;

CREATE TABLE IF NOT EXISTS `farms` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `batches` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `farm_id` bigint NOT NULL,
  `farmer_id` bigint NOT NULL COMMENT 'Logical reference to poultry_auth_db.farmers.id',
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `initial_birds` int NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE',
  `rejection_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `batch_code` (`batch_code`),
  KEY `idx_batches_farm` (`farm_id`),
  KEY `idx_batches_farmer` (`farmer_id`),
  KEY `idx_batches_status` (`status`),
  KEY `idx_batches_code` (`batch_code`),
  CONSTRAINT `fk_batches_farm` FOREIGN KEY (`farm_id`) REFERENCES `farms` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_batch_status` CHECK ((`status` in ('PENDING','ACTIVE','COMPLETED','REJECTED'))),
  CONSTRAINT `chk_batches_dates` CHECK (((`end_date` is null) or (`end_date` >= `start_date`))),
  CONSTRAINT `chk_initial_birds` CHECK ((`initial_birds` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `daily_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `record_date` date NOT NULL,
  `morning_mortality` int NOT NULL DEFAULT '0',
  `mortality` int NOT NULL DEFAULT '0',
  `cumulative_mortality` int NOT NULL DEFAULT '0',
  `cumulative_mortality_pct` decimal(5,2) DEFAULT NULL,
  `remaining_birds` int NOT NULL,
  `feed_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bag_capacity_kg` decimal(6,2) DEFAULT NULL,
  `min_feed_intake_g` decimal(8,2) DEFAULT NULL,
  `cumulative_feed_min_kg` decimal(10,2) DEFAULT NULL,
  `cumulative_feed_actual_kg` decimal(10,2) DEFAULT NULL,
  `feed_consumed_kg` decimal(8,2) NOT NULL DEFAULT '0.00',
  `min_body_weight_g` decimal(8,2) DEFAULT NULL,
  `avg_weight_g` decimal(8,2) DEFAULT NULL,
  `standard_fcr` decimal(5,3) DEFAULT NULL,
  `fcr` decimal(5,3) DEFAULT NULL,
  `feed_bags_consumed` decimal(8,2) DEFAULT NULL,
  `feed_bags_total` decimal(8,2) DEFAULT NULL,
  `feed_bags_closing_stock` decimal(8,2) DEFAULT NULL,
  `signature` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `notes` text COLLATE utf8mb4_unicode_ci,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_daily_batch_date` (`batch_id`,`record_date`),
  KEY `idx_daily_records_batch` (`batch_id`),
  KEY `idx_daily_records_date` (`record_date`),
  CONSTRAINT `fk_daily_records_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_cumulative_mortality` CHECK ((`cumulative_mortality` >= 0)),
  CONSTRAINT `chk_daily_mortality` CHECK ((`mortality` >= 0)),
  CONSTRAINT `chk_feed_consumed` CHECK ((`feed_consumed_kg` >= 0)),
  CONSTRAINT `chk_remaining_birds` CHECK ((`remaining_birds` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `expenses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `expense_date` date NOT NULL,
  `category` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_expenses_batch` (`batch_id`),
  KEY `idx_expenses_category` (`category`),
  KEY `idx_expenses_date` (`expense_date`),
  CONSTRAINT `fk_expenses_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_expenses_amount` CHECK ((`amount` > 0)),
  CONSTRAINT `chk_expenses_category` CHECK ((`category` in ('FEED','MEDICINE','LABOR','TRANSPORT','UTILITIES','MISC')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `feed_loads` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `load_date` date NOT NULL,
  `feed_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `bags` decimal(7,2) NOT NULL,
  `weight_per_bag_kg` decimal(6,2) NOT NULL DEFAULT '50.00',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_feed_loads_batch` (`batch_id`),
  KEY `idx_feed_loads_date` (`load_date`),
  CONSTRAINT `fk_feed_loads_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_feed_loads_bags` CHECK ((`bags` > 0)),
  CONSTRAINT `chk_weight_per_bag` CHECK ((`weight_per_bag_kg` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `feed_stock` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `current_bags` decimal(8,2) NOT NULL DEFAULT '0.00',
  `current_stock_kg` decimal(10,2) NOT NULL DEFAULT '0.00',
  `last_updated` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `batch_id` (`batch_id`),
  CONSTRAINT `fk_feed_stock_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE CASCADE,
  CONSTRAINT `chk_current_bags` CHECK ((`current_bags` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `remarks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `remark_date` date NOT NULL,
  `note` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_by` bigint NOT NULL COMMENT 'Logical reference to poultry_auth_db.users.id',
  `created_by_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_by_role` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_remarks_batch` (`batch_id`),
  KEY `idx_remarks_created_by` (`created_by`),
  KEY `idx_remarks_date` (`remark_date`),
  CONSTRAINT `fk_remarks_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `sales` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `sale_date` date NOT NULL,
  `trader_name` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `birds_sold` int NOT NULL,
  `total_weight_kg` decimal(10,2) NOT NULL,
  `avg_weight_per_bird_kg` decimal(6,3) GENERATED ALWAYS AS ((`total_weight_kg` / `birds_sold`)) STORED,
  `rate_per_kg` decimal(8,2) NOT NULL,
  `lifting_signature` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `revenue` decimal(12,2) GENERATED ALWAYS AS ((`total_weight_kg` * `rate_per_kg`)) STORED,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sales_batch` (`batch_id`),
  KEY `idx_sales_date` (`sale_date`),
  CONSTRAINT `fk_sales_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_sales_birds` CHECK ((`birds_sold` > 0)),
  CONSTRAINT `chk_sales_rate` CHECK ((`rate_per_kg` > 0)),
  CONSTRAINT `chk_sales_weight` CHECK ((`total_weight_kg` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vaccines` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `given_date` date NOT NULL,
  `vaccine_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `age_days` int DEFAULT NULL,
  `remarks` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_vaccines_batch` (`batch_id`),
  KEY `idx_vaccines_date` (`given_date`),
  CONSTRAINT `fk_vaccines_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `poultry_operations_db`.`farms`
  (`id`, `name`, `location`, `description`, `created_at`, `updated_at`)
SELECT `id`, `name`, `location`, `description`, `created_at`, `updated_at`
FROM `poultry_management`.`farms`;

INSERT IGNORE INTO `poultry_operations_db`.`batches`
  (`id`, `batch_code`, `farm_id`, `farmer_id`, `start_date`, `end_date`, `initial_birds`, `status`, `rejection_reason`, `created_at`, `updated_at`)
SELECT `id`, `batch_code`, `farm_id`, `farmer_id`, `start_date`, `end_date`, `initial_birds`, `status`, `rejection_reason`, `created_at`, `updated_at`
FROM `poultry_management`.`batches`;

INSERT IGNORE INTO `poultry_operations_db`.`daily_records`
  (`id`, `batch_id`, `record_date`, `morning_mortality`, `mortality`, `cumulative_mortality`, `cumulative_mortality_pct`, `remaining_birds`, `feed_type`, `bag_capacity_kg`, `min_feed_intake_g`, `cumulative_feed_min_kg`, `cumulative_feed_actual_kg`, `feed_consumed_kg`, `min_body_weight_g`, `avg_weight_g`, `standard_fcr`, `fcr`, `feed_bags_consumed`, `feed_bags_total`, `feed_bags_closing_stock`, `signature`, `notes`, `created_at`)
SELECT `id`, `batch_id`, `record_date`, `morning_mortality`, `mortality`, `cumulative_mortality`, `cumulative_mortality_pct`, `remaining_birds`, `feed_type`, `bag_capacity_kg`, `min_feed_intake_g`, `cumulative_feed_min_kg`, `cumulative_feed_actual_kg`, `feed_consumed_kg`, `min_body_weight_g`, `avg_weight_g`, `standard_fcr`, `fcr`, `feed_bags_consumed`, `feed_bags_total`, `feed_bags_closing_stock`, `signature`, `notes`, `created_at`
FROM `poultry_management`.`daily_records`;

INSERT IGNORE INTO `poultry_operations_db`.`expenses`
  (`id`, `batch_id`, `expense_date`, `category`, `amount`, `description`, `created_at`)
SELECT `id`, `batch_id`, `expense_date`, `category`, `amount`, `description`, `created_at`
FROM `poultry_management`.`expenses`;

INSERT IGNORE INTO `poultry_operations_db`.`feed_loads`
  (`id`, `batch_id`, `load_date`, `feed_type`, `bags`, `weight_per_bag_kg`, `created_at`)
SELECT `id`, `batch_id`, `load_date`, `feed_type`, `bags`, `weight_per_bag_kg`, `created_at`
FROM `poultry_management`.`feed_loads`;

INSERT IGNORE INTO `poultry_operations_db`.`feed_stock`
  (`id`, `batch_id`, `current_bags`, `current_stock_kg`, `last_updated`)
SELECT `id`, `batch_id`, `current_bags`, `current_stock_kg`, `last_updated`
FROM `poultry_management`.`feed_stock`;

INSERT IGNORE INTO `poultry_operations_db`.`remarks`
  (`id`, `batch_id`, `remark_date`, `note`, `created_by`, `created_by_name`, `created_by_role`, `created_at`)
SELECT r.`id`, r.`batch_id`, r.`remark_date`, r.`note`, r.`created_by`, u.`name`, u.`role`, r.`created_at`
FROM `poultry_management`.`remarks` r
LEFT JOIN `poultry_management`.`users` u ON r.`created_by` = u.`id`;

INSERT IGNORE INTO `poultry_operations_db`.`sales`
  (`id`, `batch_id`, `sale_date`, `trader_name`, `birds_sold`, `total_weight_kg`, `rate_per_kg`, `lifting_signature`, `created_at`)
SELECT `id`, `batch_id`, `sale_date`, `trader_name`, `birds_sold`, `total_weight_kg`, `rate_per_kg`, `lifting_signature`, `created_at`
FROM `poultry_management`.`sales`;

INSERT IGNORE INTO `poultry_operations_db`.`vaccines`
  (`id`, `batch_id`, `given_date`, `vaccine_name`, `age_days`, `remarks`, `created_at`)
SELECT `id`, `batch_id`, `given_date`, `vaccine_name`, `age_days`, `remarks`, `created_at`
FROM `poultry_management`.`vaccines`;

-- =============================================================================
-- 3. AI ASSISTANT & KNOWLEDGE DATABASE (poultry_ai_db)
-- =============================================================================
CREATE DATABASE IF NOT EXISTS poultry_ai_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE poultry_ai_db;

CREATE TABLE IF NOT EXISTS `knowledge_documents` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `doc_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `topic` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `disease` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `species` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT 'Broiler Chicken',
  `chunk_count` int NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `chat_conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT 'Logical reference to poultry_auth_db.users.id',
  `batch_id` bigint DEFAULT NULL COMMENT 'Logical reference to poultry_operations_db.batches.id',
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_chat_conv_user` (`user_id`),
  KEY `idx_chat_conv_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `chat_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `conversation_id` bigint NOT NULL,
  `sender` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `text` mediumtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `category` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `confidence` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `requires_veterinarian` tinyint(1) NOT NULL DEFAULT '0',
  `key_insights_json` json DEFAULT NULL,
  `warning_signs_json` json DEFAULT NULL,
  `sources_json` json DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_chat_msg_conv` (`conversation_id`),
  CONSTRAINT `fk_chat_msg_conv` FOREIGN KEY (`conversation_id`) REFERENCES `chat_conversations` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO `poultry_ai_db`.`knowledge_documents`
  (`id`, `doc_name`, `topic`, `source`, `disease`, `species`, `chunk_count`, `created_at`)
SELECT `id`, `doc_name`, `topic`, `source`, `disease`, `species`, `chunk_count`, `created_at`
FROM `poultry_management`.`knowledge_documents`;

INSERT IGNORE INTO `poultry_ai_db`.`chat_conversations`
  (`id`, `user_id`, `batch_id`, `title`, `created_at`, `updated_at`)
SELECT `id`, `user_id`, `batch_id`, `title`, `created_at`, `updated_at`
FROM `poultry_management`.`chat_conversations`;

INSERT IGNORE INTO `poultry_ai_db`.`chat_messages`
  (`id`, `conversation_id`, `sender`, `text`, `category`, `confidence`, `requires_veterinarian`, `key_insights_json`, `warning_signs_json`, `sources_json`, `created_at`)
SELECT `id`, `conversation_id`, `sender`, `text`, `category`, `confidence`, `requires_veterinarian`, `key_insights_json`, `warning_signs_json`, `sources_json`, `created_at`
FROM `poultry_management`.`chat_messages`;
