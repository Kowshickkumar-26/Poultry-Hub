-- MySQL dump 10.13  Distrib 8.0.42, for Win64 (x86_64)
--
-- Host: localhost    Database: poultry_management
-- ------------------------------------------------------
-- Server version	8.0.42

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `batches`
--

DROP TABLE IF EXISTS `batches`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `batches` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `farm_id` bigint NOT NULL,
  `farmer_id` bigint NOT NULL,
  `start_date` date DEFAULT NULL,
  `end_date` date DEFAULT NULL,
  `initial_birds` int NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING',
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
  CONSTRAINT `fk_batches_farmer` FOREIGN KEY (`farmer_id`) REFERENCES `farmers` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_batch_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'ACTIVE',_utf8mb4'COMPLETED',_utf8mb4'REJECTED'))),
  CONSTRAINT `chk_batches_dates` CHECK (((`end_date` is null) or (`end_date` >= `start_date`))),
  CONSTRAINT `chk_initial_birds` CHECK ((`initial_birds` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=154 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `batches`
--

LOCK TABLES `batches` WRITE;
/*!40000 ALTER TABLE `batches` DISABLE KEYS */;
INSERT INTO `batches` VALUES (1,'BATCH-01',1,1,'2026-10-01','2026-11-11',5000,'COMPLETED',NULL,'2026-10-01 01:30:00','2026-11-22 12:52:40'),(2,'BATCH-02',2,2,'2026-11-10',NULL,3500,'ACTIVE',NULL,'2026-11-10 01:30:00','2026-11-22 12:52:40'),(28,'BATCH-03',43,43,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 15:42:11','2026-12-18 15:42:11'),(29,'BATCH-04',44,44,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 15:42:12','2026-12-18 15:42:12'),(31,'BATCH-05',46,46,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 15:42:13','2026-12-18 15:42:13'),(33,'BATCH-06',48,48,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 15:42:15','2026-12-18 15:42:15'),(58,'BATCH-07',87,87,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(59,'BATCH-08',88,88,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(61,'BATCH-09',90,90,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:48:08','2026-12-18 17:48:08'),(63,'BATCH-10',92,92,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:48:10','2026-12-18 17:48:10'),(88,'BATCH-11',131,131,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:57:35','2026-12-18 17:57:35'),(89,'BATCH-12',132,132,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:57:36','2026-12-18 17:57:36'),(91,'BATCH-13',134,134,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:57:38','2026-12-18 17:57:38'),(93,'BATCH-14',136,136,'2026-12-18',NULL,3000,'ACTIVE',NULL,'2026-12-18 17:57:40','2026-12-18 17:57:40'),(118,'BATCH-15',175,175,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(119,'BATCH-16',176,176,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(121,'BATCH-17',178,178,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 06:54:53','2026-12-19 06:54:53'),(123,'BATCH-18',180,180,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 06:54:55','2026-12-19 06:54:55'),(148,'BATCH-19',219,219,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(149,'BATCH-20',220,220,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(151,'BATCH-21',222,222,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 08:44:40','2026-12-19 08:44:40'),(153,'BATCH-22',224,224,'2026-12-19',NULL,3000,'ACTIVE',NULL,'2026-12-19 08:44:42','2026-12-19 08:44:42');
/*!40000 ALTER TABLE `batches` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `chat_conversations`
--

DROP TABLE IF EXISTS `chat_conversations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `batch_id` bigint DEFAULT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_chat_conv_user` (`user_id`),
  KEY `idx_chat_conv_batch` (`batch_id`),
  CONSTRAINT `fk_chat_conv_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_chat_conv_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=81 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `chat_conversations`
--

LOCK TABLES `chat_conversations` WRITE;
/*!40000 ALTER TABLE `chat_conversations` DISABLE KEYS */;
INSERT INTO `chat_conversations` VALUES (1,1,2,'Give me an executive summary','2026-11-22 13:04:04','2026-11-22 13:04:04'),(2,3,2,'What are the symptoms of respiratory ...','2026-11-23 14:41:54','2026-11-23 14:41:54'),(18,1,2,'What is the ideal temperature for wee...','2026-12-18 15:46:05','2026-12-18 15:46:05'),(49,3,2,'What is the current live bird count?','2026-12-18 18:00:43','2026-12-18 18:00:43');
/*!40000 ALTER TABLE `chat_conversations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `chat_messages`
--

DROP TABLE IF EXISTS `chat_messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_messages` (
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
) ENGINE=InnoDB AUTO_INCREMENT=171 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `chat_messages`
--

LOCK TABLES `chat_messages` WRITE;
/*!40000 ALTER TABLE `chat_messages` DISABLE KEYS */;
INSERT INTO `chat_messages` VALUES (1,1,'USER','Give me an executive summary',NULL,NULL,0,NULL,NULL,NULL,'2026-11-22 13:04:07'),(2,1,'AI','**Executive Summary: BATCH-02 Operations & Health Status**\n**Date:** November 23, 2026 | **Flock Age:** Day 13\n\n**1. Flock Performance & Mortality**\n*   **Population:** 3,492 live birds (Initial: 3,500).\n*   **Mortality:** 8 birds total (0.23% cumulative). This is well within acceptable limits for this age group.\n*   **Growth:** Latest recorded average weight is **372.00 g**.\n*   **Efficiency:** Cumulative Feed Conversion Ratio (FCR) is **0.302**, indicating efficient feed utilization to date.\n\n**2. Feed Inventory & Logistics**\n*   **Current Stock:** **1,482.00 kg** (29.6 bags) remaining.\n*   **Latest Delivery:** **November 14, 2026** – 30 bags of **STARTER** feed (1,500 kg).\n*   **Consumption:** Total consumed to date is 393.00 kg. Latest daily intake was 39.00 kg.\n*   **Projection:** Current stock is estimated to last **38 days**, ensuring no immediate supply chain risk.\n\n**3. Health & Biosecurity**\n*   **Vaccination Status:** Up to date.\n    *   Marek Disease (Day 1)\n    *   Newcastle B1 (Day 5)\n    *   Infectious Bronchitis (Day 10)\n*   **Clinical Observations:**\n    *   **Nov 19:** Slight post-vaccine stress noted, but flock is recovering well.\n    *   **Nov 12:** Good chick quality and uniform flock reported.\n*   **Sales:** No birds have been sold or lifted yet (0 sales, $0.00 revenue).\n\n**Action Items:**\n*   Monitor flock closely for any lingering signs of stress post-Infectious Bronchitis vaccination.\n*   Continue standard biosecurity protocols.\n*   No immediate feed delivery required; current stock covers the next 38 days.','Farm Intelligence & Operations','High',0,'[\"Batch BATCH-02 data verified from MySQL database records\"]','[]','[]','2026-11-22 13:04:07'),(3,2,'USER','What are the symptoms of respiratory disease in broilers?',NULL,NULL,0,NULL,NULL,NULL,'2026-11-23 14:41:56'),(4,2,'AI','#### 📊 RECORDED FLOCK STATUS (Batch `BATCH-02`)\n- **Flock Age:** Day 14\n- **Live Birds:** 3,492 (Initial: 3,500)\n- **Cumulative Mortality:** 8 (0.23%)\n- **Latest Avg Weight:** 372.00 g | **Cumulative FCR:** 0.302\n\n#### 📝 RECENT FLOCK OBSERVATIONS & REMARKS\n- **2026-11-19:** Slight post-vaccine stress, recovering well\n- **2026-11-12:** Good chick quality, uniform flock\n\n#### 🔍 POSSIBLE CAUSES & CLINICAL EVALUATION\n- Review ventilation, ammonia levels, and observed respiratory symptoms. Consult your technical veterinarian if mortality rises.','Health & Warning Signs','High (MySQL Database)',1,'[\"Batch BATCH-02 data verified from MySQL database records\"]','[]','[\"Official Veterinary Compendium / Cobb-Ross Management Guide (Respiratory Health)\", \"Official Veterinary Compendium / Cobb-Ross Management Guide (Viral & Critical Pathologies)\", \"Official Veterinary Compendium / Cobb-Ross Management Guide (Pharmacology & Medication Safety)\"]','2026-11-23 14:41:56'),(37,18,'USER','What is the ideal temperature for week 1 chicks?',NULL,NULL,0,NULL,NULL,NULL,'2026-12-18 15:46:07'),(38,18,'AI','The current batch (`BATCH-02`) has **3,500** initial birds placed on 2026-11-10. Currently at Day **39**, there are **3,492** remaining live birds with **8** recorded mortalities (0.23%), average weight of **372.00 g**, and **1,482 kg** of feed in stock.','Farm Intelligence & Operations','High (MySQL Database)',0,'[\"Batch BATCH-02 data verified from MySQL database records\"]','[]','[\"Official Veterinary Compendium / Cobb-Ross Management Guide (Viral & Critical Pathologies)\", \"Official Veterinary Compendium / Cobb-Ross Management Guide (Environmental & Heat Stress)\", \"Official Veterinary Compendium / Cobb-Ross Management Guide (Broiler Growth & FCR Benchmarks)\"]','2026-12-18 15:46:07'),(103,49,'USER','What is the current live bird count?',NULL,NULL,0,NULL,NULL,NULL,'2026-12-18 18:00:48'),(104,49,'AI','Current live bird count for batch `BATCH-02` is **3,492 birds** (out of 3,500 initial birds placed). Cumulative mortality is **8 birds** (0.23%).','Flock Count & Population','High (MySQL Database)',0,'[\"Batch BATCH-02 data verified from MySQL database records\"]','[]','[]','2026-12-18 18:00:48');
/*!40000 ALTER TABLE `chat_messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `daily_records`
--

DROP TABLE IF EXISTS `daily_records`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `daily_records` (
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
) ENGINE=InnoDB AUTO_INCREMENT=159 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `daily_records`
--

LOCK TABLES `daily_records` WRITE;
/*!40000 ALTER TABLE `daily_records` DISABLE KEYS */;
INSERT INTO `daily_records` VALUES (1,1,'2026-10-01',0,0,0,0.00,5000,'PRE_STARTER',25.00,13.00,65.00,65.00,65.00,42.00,46.00,0.750,0.283,2.60,20.00,17.40,'Rajan Kumar','Chicks received, healthy flock','2026-10-01 12:30:00'),(2,1,'2026-10-03',1,1,1,0.02,4999,'PRE_STARTER',25.00,22.00,109.98,112.00,47.00,72.00,78.00,0.820,0.288,4.48,20.00,15.52,'Rajan Kumar','Good appetite','2026-10-03 12:30:00'),(3,1,'2026-10-05',2,2,3,0.06,4997,'STARTER',50.00,36.00,179.89,183.00,71.00,112.00,120.00,0.900,0.305,3.66,40.00,36.34,'Rajan Kumar','Switched to starter feed','2026-10-05 12:30:00'),(4,1,'2026-10-07',1,1,4,0.08,4996,'STARTER',50.00,54.00,269.78,275.00,92.00,163.00,175.00,0.980,0.315,5.50,40.00,30.84,'Rajan Kumar','Growth on track','2026-10-07 12:30:00'),(5,1,'2026-10-10',2,3,7,0.14,4993,'STARTER',50.00,88.00,439.38,450.00,175.00,266.00,290.00,1.030,0.310,9.00,40.00,21.84,'Rajan Kumar','IBD vaccine given','2026-10-10 12:30:00'),(6,1,'2026-10-14',3,3,10,0.20,4990,'GROWER',50.00,130.00,648.70,665.00,215.00,430.00,468.00,1.100,0.302,4.30,60.00,55.70,'Rajan Kumar','Switched to grower feed','2026-10-14 12:30:00'),(7,1,'2026-10-18',2,4,14,0.28,4986,'GROWER',50.00,175.00,872.55,895.00,230.00,620.00,668.00,1.200,0.321,4.60,60.00,51.10,'Rajan Kumar','Litter in good condition','2026-10-18 12:30:00'),(8,1,'2026-10-21',3,4,18,0.36,4982,'GROWER',50.00,210.00,1046.22,1072.00,177.00,780.00,836.00,1.260,0.323,3.54,60.00,47.56,'Rajan Kumar','Weight target achieved','2026-10-21 12:30:00'),(9,1,'2026-10-25',4,5,23,0.46,4977,'GROWER',50.00,257.00,1278.57,1310.00,238.00,1012.00,1086.00,1.360,0.302,4.76,60.00,42.80,'Rajan Kumar','Good feed consumption','2026-10-25 12:30:00'),(10,1,'2026-10-28',3,4,27,0.54,4973,'FINISHER',50.00,290.00,1442.17,1480.00,170.00,1200.00,1285.00,1.420,0.316,3.40,80.00,76.60,'Rajan Kumar','Switched to finisher','2026-10-28 12:30:00'),(11,1,'2026-10-31',2,4,31,0.62,4969,'FINISHER',50.00,323.00,1605.07,1648.00,168.00,1395.00,1498.00,1.480,0.313,3.36,80.00,73.24,'Rajan Kumar','Flock looking healthy','2026-10-31 12:30:00'),(12,1,'2026-11-04',3,5,36,0.72,4964,'FINISHER',50.00,363.00,1801.68,1850.00,202.00,1640.00,1760.00,1.580,0.321,4.04,80.00,69.20,'Rajan Kumar','Pre-sale weight check done','2026-11-04 12:30:00'),(13,1,'2026-11-07',2,3,39,0.78,4961,'FINISHER',50.00,392.00,1945.11,1996.00,146.00,1800.00,1930.00,1.650,0.316,2.92,80.00,66.28,'Rajan Kumar','Partial sale planned next week','2026-11-07 12:30:00'),(14,1,'2026-11-09',2,2,41,0.82,4959,'FINISHER',50.00,410.00,2033.28,2088.00,92.00,1920.00,2060.00,1.720,0.312,1.84,80.00,64.44,'Rajan Kumar','Market rate confirmed with trader','2026-11-09 12:30:00'),(15,1,'2026-11-11',1,2,43,0.86,4957,'FINISHER',50.00,428.00,2121.44,2180.00,92.00,2050.00,2200.00,1.800,1.820,1.84,80.00,62.60,'Rajan Kumar','Batch complete, all birds sold','2026-11-11 12:30:00'),(16,2,'2026-11-10',0,0,0,0.00,3500,'PRE_STARTER',25.00,13.00,45.50,45.50,45.50,42.00,46.00,0.750,0.283,1.82,15.00,13.18,'Priya Devi','Chicks received in good health','2026-11-10 12:30:00'),(17,2,'2026-11-11',1,1,1,0.03,3499,'PRE_STARTER',25.00,16.00,55.98,57.00,11.50,52.00,56.00,0.790,0.290,2.28,15.00,12.90,'Priya Devi','Normal','2026-11-11 12:30:00'),(18,2,'2026-11-12',1,1,2,0.06,3498,'PRE_STARTER',25.00,20.00,69.96,71.00,14.00,64.00,70.00,0.820,0.288,2.84,15.00,12.06,'Priya Devi','Eating well','2026-11-12 12:30:00'),(19,2,'2026-11-13',0,0,2,0.06,3498,'PRE_STARTER',25.00,24.00,83.95,86.00,15.00,78.00,84.00,0.850,0.292,3.44,15.00,11.62,'Priya Devi','Good condition','2026-11-13 12:30:00'),(20,2,'2026-11-14',1,1,3,0.09,3497,'STARTER',50.00,36.00,125.89,129.00,43.00,112.00,120.00,0.900,0.308,2.58,30.00,27.42,'Priya Devi','Switched to starter, good transition','2026-11-14 12:30:00'),(21,2,'2026-11-15',1,1,4,0.11,3496,'STARTER',50.00,44.00,153.82,157.50,28.50,138.00,148.00,0.930,0.302,2.86,30.00,24.56,'Priya Devi','Newcastle vaccine given','2026-11-15 12:30:00'),(22,2,'2026-11-16',0,0,4,0.11,3496,'STARTER',50.00,54.00,188.78,194.00,36.50,163.00,175.00,0.980,0.318,3.88,30.00,22.68,'Priya Devi','Good growth rate','2026-11-16 12:30:00'),(23,2,'2026-11-17',1,1,5,0.14,3495,'STARTER',50.00,65.00,227.18,233.00,39.00,195.00,210.00,1.010,0.315,3.90,30.00,20.78,'Priya Devi','Feed intake normal','2026-11-17 12:30:00'),(24,2,'2026-11-18',0,0,5,0.14,3495,'STARTER',50.00,76.00,265.62,272.00,39.00,230.00,248.00,1.030,0.315,3.90,30.00,18.88,'Priya Devi','Litter moisture controlled','2026-11-18 12:30:00'),(25,2,'2026-11-19',1,2,7,0.20,3493,'STARTER',50.00,88.00,307.38,315.00,43.00,266.00,290.00,1.030,0.310,4.30,30.00,14.58,'Priya Devi','IBD vaccine given, slight stress','2026-11-19 12:30:00'),(26,2,'2026-11-20',1,1,8,0.23,3492,'STARTER',50.00,99.00,345.71,354.00,39.00,305.00,330.00,1.050,0.308,3.90,30.00,10.68,'Priya Devi','Good recovery post vaccine','2026-11-20 12:30:00'),(27,2,'2026-11-21',0,0,8,0.23,3492,'STARTER',50.00,110.00,384.12,393.00,39.00,345.00,372.00,1.080,0.302,3.90,30.00,9.78,'Priya Devi','Birds healthy, weight on track','2026-11-21 12:30:00'),(49,28,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 15:42:11'),(50,29,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 15:42:12'),(52,31,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 15:42:13'),(54,33,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 15:42:15'),(75,58,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:48:05'),(76,59,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:48:05'),(78,61,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:48:08'),(80,63,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:48:10'),(101,88,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:57:35'),(102,89,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:57:36'),(104,91,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:57:38'),(106,93,'2026-12-18',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-18 17:57:40'),(127,118,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 06:54:52'),(128,119,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 06:54:52'),(130,121,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 06:54:53'),(132,123,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 06:54:55'),(153,148,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 08:44:38'),(154,149,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 08:44:38'),(156,151,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 08:44:40'),(158,153,'2026-12-19',0,12,12,0.40,2988,'Starter',50.00,NULL,NULL,125.00,125.00,NULL,480.00,0.750,0.087,2.50,NULL,NULL,NULL,'Chicks active, slight snicking sound heard near north fan.','2026-12-19 08:44:42');
/*!40000 ALTER TABLE `daily_records` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `expenses`
--

DROP TABLE IF EXISTS `expenses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `expenses` (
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
  CONSTRAINT `chk_expenses_category` CHECK ((`category` in (_utf8mb4'FEED',_utf8mb4'MEDICINE',_utf8mb4'LABOR',_utf8mb4'TRANSPORT',_utf8mb4'UTILITIES',_utf8mb4'MISC')))
) ENGINE=InnoDB AUTO_INCREMENT=38 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `expenses`
--

LOCK TABLES `expenses` WRITE;
/*!40000 ALTER TABLE `expenses` DISABLE KEYS */;
INSERT INTO `expenses` VALUES (1,1,'2026-10-01','MISC',175000.00,'5000 day-old chicks @ Ôé╣35/chick','2026-10-01 03:30:00'),(2,1,'2026-10-01','FEED',12500.00,'Pre-starter feed 20 bags x Ôé╣625/bag','2026-10-01 03:30:00'),(3,1,'2026-10-05','FEED',64000.00,'Starter feed 40 bags x Ôé╣1600/bag','2026-10-05 03:30:00'),(4,1,'2026-10-12','FEED',98400.00,'Grower feed 60 bags x Ôé╣1640/bag','2026-10-12 03:30:00'),(5,1,'2026-10-20','FEED',98400.00,'Grower feed 60 bags x Ôé╣1640/bag','2026-10-20 03:30:00'),(6,1,'2026-10-28','FEED',132000.00,'Finisher feed 80 bags x Ôé╣1650/bag','2026-10-28 03:30:00'),(7,1,'2026-11-04','FEED',99000.00,'Finisher feed 60 bags x Ôé╣1650/bag','2026-11-04 03:30:00'),(8,1,'2026-10-01','MEDICINE',3500.00,'Vitamins and electrolytes week 1','2026-10-01 03:30:00'),(9,1,'2026-10-05','MEDICINE',2800.00,'Newcastle vaccine cost','2026-10-05 03:30:00'),(10,1,'2026-10-10','MEDICINE',3200.00,'IBD vaccine + antibiotics','2026-10-10 03:30:00'),(11,1,'2026-10-20','MEDICINE',1800.00,'Lasota booster vaccine','2026-10-20 03:30:00'),(12,1,'2026-10-15','LABOR',12000.00,'Labour charges Oct 1ÔÇô15','2026-10-15 03:30:00'),(13,1,'2026-10-31','LABOR',12000.00,'Labour charges Oct 16ÔÇô31','2026-10-31 03:30:00'),(14,1,'2026-11-11','LABOR',8000.00,'Labour charges Nov 1ÔÇô11','2026-11-11 03:30:00'),(15,1,'2026-10-15','UTILITIES',4500.00,'Electricity bill Oct','2026-10-15 03:30:00'),(16,1,'2026-11-10','UTILITIES',3200.00,'Electricity bill Nov (partial)','2026-11-10 03:30:00'),(17,1,'2026-10-05','MISC',5000.00,'Litter material ÔÇô rice husk','2026-10-05 03:30:00'),(18,1,'2026-10-28','MISC',2500.00,'Disinfectant and cleaning supplies','2026-10-28 03:30:00'),(19,2,'2026-11-10','MISC',122500.00,'3500 day-old chicks @ Ôé╣35/chick','2026-11-10 03:30:00'),(20,2,'2026-11-10','FEED',9375.00,'Pre-starter feed 15 bags x Ôé╣625/bag','2026-11-10 03:30:00'),(21,2,'2026-11-14','FEED',48000.00,'Starter feed 30 bags x Ôé╣1600/bag','2026-11-14 03:30:00'),(22,2,'2026-11-10','MEDICINE',2500.00,'Vitamins and electrolytes','2026-11-10 03:30:00'),(23,2,'2026-11-15','MEDICINE',1800.00,'Newcastle vaccine','2026-11-15 03:30:00'),(24,2,'2026-11-10','MISC',3500.00,'Litter material ÔÇô rice husk','2026-11-10 03:30:00'),(25,2,'2026-11-15','LABOR',6000.00,'Labour charges Nov 10ÔÇô15','2026-11-15 03:30:00'),(26,2,'2026-11-10','UTILITIES',1500.00,'Electricity advance','2026-11-10 03:30:00');
/*!40000 ALTER TABLE `expenses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `farmers`
--

DROP TABLE IF EXISTS `farmers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `farmers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `farm_id` bigint NOT NULL,
  `joined_date` date NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `user_id` (`user_id`),
  KEY `idx_farmers_user` (`user_id`),
  KEY `idx_farmers_farm` (`farm_id`),
  CONSTRAINT `fk_farmers_farm` FOREIGN KEY (`farm_id`) REFERENCES `farms` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_farmers_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=225 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `farmers`
--

LOCK TABLES `farmers` WRITE;
/*!40000 ALTER TABLE `farmers` DISABLE KEYS */;
INSERT INTO `farmers` VALUES (1,2,1,'2026-09-25','2026-09-25 04:30:00'),(2,3,2,'2026-11-05','2026-11-05 03:30:00'),(43,44,43,'2026-12-18','2026-12-18 15:42:11'),(44,45,44,'2026-12-18','2026-12-18 15:42:12'),(46,47,46,'2026-12-18','2026-12-18 15:42:13'),(48,49,48,'2026-12-18','2026-12-18 15:42:15'),(87,88,87,'2026-12-18','2026-12-18 17:48:05'),(88,89,88,'2026-12-18','2026-12-18 17:48:05'),(90,91,90,'2026-12-18','2026-12-18 17:48:08'),(92,93,92,'2026-12-18','2026-12-18 17:48:10'),(131,132,131,'2026-12-18','2026-12-18 17:57:35'),(132,133,132,'2026-12-18','2026-12-18 17:57:36'),(134,135,134,'2026-12-18','2026-12-18 17:57:38'),(136,137,136,'2026-12-18','2026-12-18 17:57:40'),(175,176,175,'2026-12-19','2026-12-19 06:54:52'),(176,177,176,'2026-12-19','2026-12-19 06:54:52'),(178,179,178,'2026-12-19','2026-12-19 06:54:53'),(180,181,180,'2026-12-19','2026-12-19 06:54:55'),(219,220,219,'2026-12-19','2026-12-19 08:44:38'),(220,221,220,'2026-12-19','2026-12-19 08:44:38'),(222,223,222,'2026-12-19','2026-12-19 08:44:40'),(224,225,224,'2026-12-19','2026-12-19 08:44:42');
/*!40000 ALTER TABLE `farmers` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `farms`
--

DROP TABLE IF EXISTS `farms`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `farms` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `location` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=225 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `farms`
--

LOCK TABLES `farms` WRITE;
/*!40000 ALTER TABLE `farms` DISABLE KEYS */;
INSERT INTO `farms` VALUES (1,'Rajan Poultry Farm','Coimbatore, Tamil Nadu','5000 sq ft broiler farm with automated feeders','2026-09-25 04:30:00','2026-11-22 12:52:40'),(2,'Priya Agro Farm','Madurai, Tamil Nadu','3000 sq ft broiler farm, natural ventilation','2026-11-05 03:30:00','2026-11-22 12:52:40'),(43,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 15:42:11','2026-12-18 15:42:11'),(44,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 15:42:12','2026-12-18 15:42:12'),(46,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 15:42:13','2026-12-18 15:42:13'),(48,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 15:42:15','2026-12-18 15:42:15'),(87,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(88,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(90,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:48:08','2026-12-18 17:48:08'),(92,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:48:10','2026-12-18 17:48:10'),(131,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:57:35','2026-12-18 17:57:35'),(132,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:57:36','2026-12-18 17:57:36'),(134,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:57:38','2026-12-18 17:57:38'),(136,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-18 17:57:40','2026-12-18 17:57:40'),(175,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(176,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(178,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 06:54:53','2026-12-19 06:54:53'),(180,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 06:54:55','2026-12-19 06:54:55'),(219,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(220,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(222,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 08:44:40','2026-12-19 08:44:40'),(224,'Dr. Farm Owner\'s Farm',NULL,NULL,'2026-12-19 08:44:42','2026-12-19 08:44:42');
/*!40000 ALTER TABLE `farms` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feed_loads`
--

DROP TABLE IF EXISTS `feed_loads`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `feed_loads` (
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
) ENGINE=InnoDB AUTO_INCREMENT=141 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feed_loads`
--

LOCK TABLES `feed_loads` WRITE;
/*!40000 ALTER TABLE `feed_loads` DISABLE KEYS */;
INSERT INTO `feed_loads` VALUES (1,1,'2026-10-01','PRE_STARTER',20.00,25.00,'2026-10-01 02:30:00'),(2,1,'2026-10-05','STARTER',40.00,50.00,'2026-10-05 02:30:00'),(3,1,'2026-10-12','GROWER',60.00,50.00,'2026-10-12 02:30:00'),(4,1,'2026-10-20','GROWER',60.00,50.00,'2026-10-20 02:30:00'),(5,1,'2026-10-28','FINISHER',80.00,50.00,'2026-10-28 02:30:00'),(6,1,'2026-11-04','FINISHER',60.00,50.00,'2026-11-04 02:30:00'),(7,2,'2026-11-10','PRE_STARTER',15.00,25.00,'2026-11-10 02:30:00'),(8,2,'2026-11-14','STARTER',30.00,50.00,'2026-11-14 02:30:00'),(31,28,'2026-12-18','Starter',30.00,50.00,'2026-12-18 15:42:11'),(32,29,'2026-12-18','Starter',30.00,50.00,'2026-12-18 15:42:12'),(34,31,'2026-12-18','Starter',30.00,50.00,'2026-12-18 15:42:13'),(36,33,'2026-12-18','Starter',30.00,50.00,'2026-12-18 15:42:15'),(57,58,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:48:05'),(58,59,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:48:05'),(60,61,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:48:08'),(62,63,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:48:10'),(83,88,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:57:35'),(84,89,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:57:36'),(86,91,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:57:38'),(88,93,'2026-12-18','Starter',30.00,50.00,'2026-12-18 17:57:40'),(109,118,'2026-12-19','Starter',30.00,50.00,'2026-12-19 06:54:52'),(110,119,'2026-12-19','Starter',30.00,50.00,'2026-12-19 06:54:52'),(112,121,'2026-12-19','Starter',30.00,50.00,'2026-12-19 06:54:53'),(114,123,'2026-12-19','Starter',30.00,50.00,'2026-12-19 06:54:55'),(135,148,'2026-12-19','Starter',30.00,50.00,'2026-12-19 08:44:38'),(136,149,'2026-12-19','Starter',30.00,50.00,'2026-12-19 08:44:38'),(138,151,'2026-12-19','Starter',30.00,50.00,'2026-12-19 08:44:40'),(140,153,'2026-12-19','Starter',30.00,50.00,'2026-12-19 08:44:42');
/*!40000 ALTER TABLE `feed_loads` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feed_stock`
--

DROP TABLE IF EXISTS `feed_stock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `feed_stock` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `current_bags` decimal(8,2) NOT NULL DEFAULT '0.00',
  `current_stock_kg` decimal(10,2) NOT NULL DEFAULT '0.00',
  `last_updated` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `batch_id` (`batch_id`),
  CONSTRAINT `fk_feed_stock_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE CASCADE,
  CONSTRAINT `chk_current_bags` CHECK ((`current_bags` >= 0))
) ENGINE=InnoDB AUTO_INCREMENT=154 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feed_stock`
--

LOCK TABLES `feed_stock` WRITE;
/*!40000 ALTER TABLE `feed_stock` DISABLE KEYS */;
INSERT INTO `feed_stock` VALUES (1,1,0.00,0.00,'2026-11-22 12:52:40'),(2,2,10.00,500.00,'2026-11-22 12:52:40'),(28,28,27.50,1375.00,'2026-12-18 15:42:11'),(29,29,27.50,1375.00,'2026-12-18 15:42:12'),(31,31,27.50,1375.00,'2026-12-18 15:42:13'),(33,33,27.50,1375.00,'2026-12-18 15:42:15'),(58,58,27.50,1375.00,'2026-12-18 17:48:05'),(59,59,27.50,1375.00,'2026-12-18 17:48:05'),(61,61,27.50,1375.00,'2026-12-18 17:48:08'),(63,63,27.50,1375.00,'2026-12-18 17:48:10'),(88,88,27.50,1375.00,'2026-12-18 17:57:35'),(89,89,27.50,1375.00,'2026-12-18 17:57:36'),(91,91,27.50,1375.00,'2026-12-18 17:57:38'),(93,93,27.50,1375.00,'2026-12-18 17:57:40'),(118,118,27.50,1375.00,'2026-12-19 06:54:52'),(119,119,27.50,1375.00,'2026-12-19 06:54:52'),(121,121,27.50,1375.00,'2026-12-19 06:54:53'),(123,123,27.50,1375.00,'2026-12-19 06:54:55'),(148,148,27.50,1375.00,'2026-12-19 08:44:38'),(149,149,27.50,1375.00,'2026-12-19 08:44:38'),(151,151,27.50,1375.00,'2026-12-19 08:44:40'),(153,153,27.50,1375.00,'2026-12-19 08:44:42');
/*!40000 ALTER TABLE `feed_stock` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `knowledge_documents`
--

DROP TABLE IF EXISTS `knowledge_documents`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `knowledge_documents` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `doc_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `topic` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `disease` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `species` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT 'Broiler Chicken',
  `chunk_count` int NOT NULL DEFAULT '0',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `knowledge_documents`
--

LOCK TABLES `knowledge_documents` WRITE;
/*!40000 ALTER TABLE `knowledge_documents` DISABLE KEYS */;
INSERT INTO `knowledge_documents` VALUES (1,'01_respiratory_diseases_broilers.md','Respiratory Health','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',15,'2026-09-07 12:43:18'),(2,'02_enteric_and_digestive_disorders.md','Enteric & Digestive Disorders','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',11,'2026-09-07 12:43:18'),(3,'03_immunosuppressive_and_viral.md','Viral & Critical Pathologies','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',10,'2026-09-07 12:43:19'),(4,'04_environmental_and_heat_stress.md','Environmental & Heat Stress','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',9,'2026-09-07 12:43:19'),(5,'05_broiler_growth_and_fcr_standards.md','Broiler Growth & FCR Benchmarks','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',7,'2026-09-07 12:43:19'),(6,'06_vaccination_protocols.md','Vaccination Protocols','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',7,'2026-09-07 12:43:19'),(7,'07_pharmacology_and_antimicrobial_safety.md','Pharmacology & Medication Safety','Official Veterinary Compendium / Cobb-Ross Management Guide',NULL,'Broiler Chicken',12,'2026-09-07 12:43:19');
/*!40000 ALTER TABLE `knowledge_documents` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `remarks`
--

DROP TABLE IF EXISTS `remarks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `remarks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batch_id` bigint NOT NULL,
  `remark_date` date NOT NULL,
  `note` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_by` bigint NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_remarks_batch` (`batch_id`),
  KEY `idx_remarks_created_by` (`created_by`),
  KEY `idx_remarks_date` (`remark_date`),
  CONSTRAINT `fk_remarks_batch` FOREIGN KEY (`batch_id`) REFERENCES `batches` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_remarks_user` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `remarks`
--

LOCK TABLES `remarks` WRITE;
/*!40000 ALTER TABLE `remarks` DISABLE KEYS */;
INSERT INTO `remarks` VALUES (1,1,'2026-10-05','Chicks adapting well, uniform flock size',1,'2026-10-05 04:30:00'),(2,1,'2026-10-15','Growth on track, no disease signs',1,'2026-10-15 04:30:00'),(3,1,'2026-10-28','Excellent FCR this week',1,'2026-10-28 04:30:00'),(4,1,'2026-11-07','Sale price confirmed ÔÇô Ôé╣110/kg with Murugan Traders',1,'2026-11-07 04:30:00'),(5,2,'2026-11-12','Good chick quality, uniform flock',1,'2026-11-12 04:30:00'),(6,2,'2026-11-19','Slight post-vaccine stress, recovering well',1,'2026-11-19 04:30:00');
/*!40000 ALTER TABLE `remarks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sales`
--

DROP TABLE IF EXISTS `sales`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sales` (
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
) ENGINE=InnoDB AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sales`
--

LOCK TABLES `sales` WRITE;
/*!40000 ALTER TABLE `sales` DISABLE KEYS */;
INSERT INTO `sales` (`id`, `batch_id`, `sale_date`, `trader_name`, `birds_sold`, `total_weight_kg`, `rate_per_kg`, `lifting_signature`, `created_at`) VALUES (1,1,'2026-11-10','Murugan Traders',2500,5125.00,110.00,'Murugan','2026-11-10 04:30:00'),(2,1,'2026-11-11','Selvam Poultry Co.',2457,5405.40,112.00,'Selvam','2026-11-11 04:30:00');
/*!40000 ALTER TABLE `sales` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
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
) ENGINE=InnoDB AUTO_INCREMENT=226 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Poultry CEO','ceo@poultry.local','$2a$10$kHFIMnoZZome9dE06pmTM.kHojhm41p43V3NvWzUfZEbXpUw0pYW2','CEO','9998887777',1,'2026-08-29 19:39:55','2026-12-19 08:44:07'),(2,'Rajan Kumar','rajan@poultry.local','$2a$10$JPGcjXBv.6cEGBra49mpd.1Zhrqibk6RPrSW1DJgMF8/AI02tTBca','FARMER','9876543210',1,'2026-09-25 04:30:00','2026-12-19 08:44:07'),(3,'Priya Devi','priya@poultry.local','$2a$10$TE9bg.3a9qwgVuMASC7IleXX86eSJRtyPcBgYUX6AYxHjtVBOExqK','FARMER','9988776655',1,'2026-11-05 03:30:00','2026-12-19 08:44:07'),(44,'Dr. Farm Owner','vet-ai-test-1797608531276@poultry.com','$2a$10$xrRY/6jzcjsF2pOqQf5Y5.P7a2p9qTwD2062m2BgYDXyyNL0XAS9e','FARMER','9876543210',1,'2026-12-18 15:42:11','2026-12-18 15:42:11'),(45,'Dr. Farm Owner','vet-ai-test-1797608531455@poultry.com','$2a$10$pCuvzcnENKWou4Ujmb70neGvRnm16V/2H5C2UtTyjTqFz9h8wEEuW','FARMER','9876543210',1,'2026-12-18 15:42:12','2026-12-18 15:42:12'),(47,'Dr. Farm Owner','vet-ai-test-1797608533338@poultry.com','$2a$10$5z8D/6uaaho8uNwopZPdReP2J2E0O8MbpjnShBCgxa3A/Q17ECX4y','FARMER','9876543210',1,'2026-12-18 15:42:13','2026-12-18 15:42:13'),(49,'Dr. Farm Owner','vet-ai-test-1797608535097@poultry.com','$2a$10$51WTF1OrBz5YCM.4FHXwmeLJ30ew47bc4V9Mk4RHlkXN8Ljv/oEZy','FARMER','9876543210',1,'2026-12-18 15:42:15','2026-12-18 15:42:15'),(88,'Dr. Farm Owner','vet-ai-test-1797616084786@poultry.com','$2a$10$Xr5XHAJG.NEx0hP3u5N5deAI78xnQPJDiw3RX1CRf9kApmETer2fG','FARMER','9876543210',1,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(89,'Dr. Farm Owner','vet-ai-test-1797616085139@poultry.com','$2a$10$jZY9yp4swhAvjfy8/oPH0uuaWyov7/NK5AziOWkHhKkBFDfW751Pi','FARMER','9876543210',1,'2026-12-18 17:48:05','2026-12-18 17:48:05'),(91,'Dr. Farm Owner','vet-ai-test-1797616087523@poultry.com','$2a$10$r7Tg/EJrehXq05FcntNQXO1t14yizpFTJanWTJ/PzNdxdV3BPoDG.','FARMER','9876543210',1,'2026-12-18 17:48:08','2026-12-18 17:48:08'),(93,'Dr. Farm Owner','vet-ai-test-1797616089815@poultry.com','$2a$10$nktCwB707a0l6Kxxmq7MgOJk59i5eWJT.7mqudqzTbV/I4bmuyruu','FARMER','9876543210',1,'2026-12-18 17:48:10','2026-12-18 17:48:10'),(132,'Dr. Farm Owner','vet-ai-test-1797616655185@poultry.com','$2a$10$zaBJakdZUjvtBt.vX/xHa.Ff1Ra7.maGIplAiTE4PIez45EUEF9em','FARMER','9876543210',1,'2026-12-18 17:57:35','2026-12-18 17:57:35'),(133,'Dr. Farm Owner','vet-ai-test-1797616655522@poultry.com','$2a$10$6e1o154Nb/SqhdyvmWAl3OkKadAbVsqBN8G2Gg0Y7z6.cR4SMpqLC','FARMER','9876543210',1,'2026-12-18 17:57:36','2026-12-18 17:57:36'),(135,'Dr. Farm Owner','vet-ai-test-1797616657491@poultry.com','$2a$10$koYT1ShhoOW4GDuKIBKYaubSXFjcIv4jKY0scmyU750/LOphJVnA2','FARMER','9876543210',1,'2026-12-18 17:57:38','2026-12-18 17:57:38'),(137,'Dr. Farm Owner','vet-ai-test-1797616660204@poultry.com','$2a$10$1X/icPdT/ZY1JngnY6gKOugiqxKXAr6KkiRPtUsvre944IJQYDYQu','FARMER','9876543210',1,'2026-12-18 17:57:40','2026-12-18 17:57:40'),(176,'Dr. Farm Owner','vet-ai-test-1797663291523@poultry.com','$2a$10$C7UHykJos3gogWHoTQhq0eqb6NVvtSX8O.cgWFPNs2kg.3s71dr1i','FARMER','9876543210',1,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(177,'Dr. Farm Owner','vet-ai-test-1797663291692@poultry.com','$2a$10$OFQJGZ1aBC/ArFD0xqnT5OBIC/TJji2KKKmvMrNYVx9JkCkJs0Asa','FARMER','9876543210',1,'2026-12-19 06:54:52','2026-12-19 06:54:52'),(179,'Dr. Farm Owner','vet-ai-test-1797663293297@poultry.com','$2a$10$sGaiOKNGJx0tL0F64pOc2eIgrNpEyisi3VN3fDdcrWVD//7Bkq3jG','FARMER','9876543210',1,'2026-12-19 06:54:53','2026-12-19 06:54:53'),(181,'Dr. Farm Owner','vet-ai-test-1797663294986@poultry.com','$2a$10$MscNIHqRZRHKJmGBF3fx/OEuBpB03TYGUK4TkNbkvbCqGPhjaJOAC','FARMER','9876543210',1,'2026-12-19 06:54:55','2026-12-19 06:54:55'),(220,'Dr. Farm Owner','vet-ai-test-1797669878111@poultry.com','$2a$10$bImQQWFYvamLVq0ErPetaebR8feAfeRi.S/xm92y90kJN4wtwnU2a','FARMER','9876543210',1,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(221,'Dr. Farm Owner','vet-ai-test-1797669878272@poultry.com','$2a$10$XskMFrr7/ppHMcnARU/bW.3qld4x0tq9KSIMeRkedR60MWmMxN7aW','FARMER','9876543210',1,'2026-12-19 08:44:38','2026-12-19 08:44:38'),(223,'Dr. Farm Owner','vet-ai-test-1797669880057@poultry.com','$2a$10$CLpMLK/8Ct1vpOpOD9v2FuZKpwzTEjkiO6knfaMZ5bQVNixZBB91K','FARMER','9876543210',1,'2026-12-19 08:44:40','2026-12-19 08:44:40'),(225,'Dr. Farm Owner','vet-ai-test-1797669881931@poultry.com','$2a$10$gt.o7TUfVXoqklEU00GyrOPP5a3/elnqrC6kJ.v3J.DsGDPshgNIC','FARMER','9876543210',1,'2026-12-19 08:44:42','2026-12-19 08:44:42');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `vaccines`
--

DROP TABLE IF EXISTS `vaccines`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `vaccines` (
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
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `vaccines`
--

LOCK TABLES `vaccines` WRITE;
/*!40000 ALTER TABLE `vaccines` DISABLE KEYS */;
INSERT INTO `vaccines` VALUES (1,1,'2026-10-01','Marek Disease Vaccine',1,'Given on day of arrival','2026-10-01 04:30:00'),(2,1,'2026-10-05','Newcastle (B1 strain)',5,'Eye drop method','2026-10-05 04:30:00'),(3,1,'2026-10-10','Infectious Bronchitis',10,'Drinking water method','2026-10-10 04:30:00'),(4,1,'2026-10-15','Gumboro (IBD)',15,'Drinking water, full flock done','2026-10-15 04:30:00'),(5,1,'2026-10-20','Newcastle Lasota',20,'Spray method','2026-10-20 04:30:00'),(6,1,'2026-10-28','Newcastle Lasota Booster',28,'Booster dose, all birds covered','2026-10-28 04:30:00'),(7,2,'2026-11-10','Marek Disease Vaccine',1,'Given on day of arrival','2026-11-10 04:30:00'),(8,2,'2026-11-15','Newcastle (B1 strain)',5,'Eye drop method','2026-11-15 04:30:00'),(9,2,'2026-11-20','Infectious Bronchitis',10,'Drinking water method','2026-11-20 04:30:00');
/*!40000 ALTER TABLE `vaccines` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'poultry_management'
--

--
-- Dumping routines for database 'poultry_management'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-30 10:10:09
