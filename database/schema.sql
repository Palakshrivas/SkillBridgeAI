-- =====================================================================
-- SkillBridge AI - MySQL 8 reference schema (database: skillbridge)
-- Generated from the live JPA-managed schema (Hibernate ddl-auto=update).
-- Contains structure only. Seed data (roles, skills, demo accounts,
-- challenges, templates) is inserted automatically by the backend's
-- SeedDataService on first startup.
--
-- Usage:
--   mysql -u root -p < database/schema.sql
-- =====================================================================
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

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `skillbridge` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `skillbridge`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `last_message_at` datetime(6) DEFAULT NULL,
  `mode` enum('CHAT','DEBUG','EXPLAIN','HINTS','IMPROVE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_conversation_student` (`student_profile_id`),
  CONSTRAINT `FK9awcflos515ocd43ocykul6so` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `demo` bit(1) NOT NULL,
  `role` enum('ASSISTANT','SYSTEM','USER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `conversation_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_message_conversation` (`conversation_id`),
  CONSTRAINT `FKtq1w3mm8r0ioqoyvvxjs765jf` FOREIGN KEY (`conversation_id`) REFERENCES `ai_conversations` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `assessment_questions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `answered` bit(1) NOT NULL,
  `awarded_points` int DEFAULT NULL,
  `correct_option` int DEFAULT NULL,
  `difficulty` enum('EASY','HARD','MEDIUM') COLLATE utf8mb4_unicode_ci NOT NULL,
  `expected_answer` text COLLATE utf8mb4_unicode_ci,
  `options` text COLLATE utf8mb4_unicode_ci,
  `order_index` int NOT NULL,
  `points` int NOT NULL,
  `prompt` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `section` enum('PRACTICAL','THEORY') COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_answer` text COLLATE utf8mb4_unicode_ci,
  `assessment_id` bigint NOT NULL,
  `challenge_id` bigint DEFAULT NULL,
  `skill_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKljemcscn19ij7kysiqewaqp88` (`assessment_id`),
  KEY `FK20rqi37eg26go9cno9vt4bpgw` (`challenge_id`),
  KEY `FK7t9xt5x7b5ocv7mf6lx3bkd5t` (`skill_id`),
  CONSTRAINT `FK20rqi37eg26go9cno9vt4bpgw` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges` (`id`),
  CONSTRAINT `FK7t9xt5x7b5ocv7mf6lx3bkd5t` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`),
  CONSTRAINT `FKljemcscn19ij7kysiqewaqp88` FOREIGN KEY (`assessment_id`) REFERENCES `assessments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `assessment_results` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ai_generated` bit(1) NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `gap_score` double NOT NULL,
  `generated_at` datetime(6) NOT NULL,
  `missing_industry_skills` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `narrative` text COLLATE utf8mb4_unicode_ci,
  `practical_score` double NOT NULL,
  `recommended_exercises` text COLLATE utf8mb4_unicode_ci,
  `recommended_projects` text COLLATE utf8mb4_unicode_ci,
  `roadmap_summary` text COLLATE utf8mb4_unicode_ci,
  `strongest_skills` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `theory_score` double NOT NULL,
  `weakest_skills` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `assessment_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqyqeyw1kdrp1qsvyyifwyyi8c` (`assessment_id`),
  CONSTRAINT `FKp1ml4sw7ygau1bm5hhcpo2hhu` FOREIGN KEY (`assessment_id`) REFERENCES `assessments` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `assessments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `is_demo` bit(1) NOT NULL,
  `practical_score` double DEFAULT NULL,
  `started_at` datetime(6) NOT NULL,
  `status` enum('COMPLETED','IN_PROGRESS') COLLATE utf8mb4_unicode_ci NOT NULL,
  `theory_score` double DEFAULT NULL,
  `type` enum('DIAGNOSTIC','FINAL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_assessment_student` (`student_profile_id`),
  CONSTRAINT `FKng9e5jsstkobi8evcpmnp66qp` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `code_reviews` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ai_generated` bit(1) NOT NULL,
  `automated_test_details` text COLLATE utf8mb4_unicode_ci,
  `automated_test_status` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `correctness_score` double NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `error_handling_score` double NOT NULL,
  `findings` text COLLATE utf8mb4_unicode_ci,
  `language` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `naming_score` double NOT NULL,
  `overall_score` double NOT NULL,
  `performance_score` double NOT NULL,
  `readability_score` double NOT NULL,
  `security_score` double NOT NULL,
  `source_code` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `structure_score` double NOT NULL,
  `summary` text COLLATE utf8mb4_unicode_ci,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_code_review_student` (`student_profile_id`),
  CONSTRAINT `FK280mao41ypar9yd56l84gk4um` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `coding_challenges` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `category` varchar(60) COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `difficulty` enum('EASY','HARD','MEDIUM') COLLATE utf8mb4_unicode_ci NOT NULL,
  `input_format` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `output_format` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `points` int NOT NULL,
  `primary_language` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `slug` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `solution_hint` text COLLATE utf8mb4_unicode_ci,
  `starter_code` text COLLATE utf8mb4_unicode_ci,
  `title` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `skill_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKn1alwygxn429r1l4skhjqg9xp` (`slug`),
  KEY `idx_challenge_category` (`category`),
  KEY `idx_challenge_difficulty` (`difficulty`),
  KEY `FKnfw93mjpii4ujtgk8te85jqsf` (`skill_id`),
  CONSTRAINT `FKnfw93mjpii4ujtgk8te85jqsf` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `coding_submissions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `compiler_output` text COLLATE utf8mb4_unicode_ci,
  `is_demo` bit(1) NOT NULL,
  `execution_time_ms` bigint DEFAULT NULL,
  `failure_message` text COLLATE utf8mb4_unicode_ci,
  `language` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `memory_kb` bigint DEFAULT NULL,
  `passed_tests` int NOT NULL,
  `source_code` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('ACCEPTED','COMPILATION_ERROR','DEMO_NOT_EXECUTED','PROCESSING','QUEUED','RUNTIME_ERROR','TIME_LIMIT_EXCEEDED','WRONG_ANSWER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `stderr` text COLLATE utf8mb4_unicode_ci,
  `stdout` text COLLATE utf8mb4_unicode_ci,
  `submitted_at` datetime(6) NOT NULL,
  `total_tests` int NOT NULL,
  `challenge_id` bigint NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_submission_student` (`student_profile_id`),
  KEY `idx_submission_challenge` (`challenge_id`),
  CONSTRAINT `FKb5puoopr9u1kn23m01y3sulny` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`),
  CONSTRAINT `FKkcppeme1wnuen6m5e5lthxd2i` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `coding_test_cases` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `expected_output` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `explanation` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `hidden` bit(1) NOT NULL,
  `input_data` text COLLATE utf8mb4_unicode_ci,
  `order_index` int NOT NULL,
  `challenge_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKsb9ptdru6p9wrydevcjdnapcy` (`challenge_id`),
  CONSTRAINT `FKsb9ptdru6p9wrydevcjdnapcy` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `industry_simulations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `is_demo` bit(1) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `difficulty` enum('EASY','HARD','MEDIUM') COLLATE utf8mb4_unicode_ci NOT NULL,
  `expected_outcome` text COLLATE utf8mb4_unicode_ci,
  `feedback` text COLLATE utf8mb4_unicode_ci,
  `scenario_type` enum('AGILE','API','CODE_REVIEW','DEBUGGING','GIT','TESTING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `score` double DEFAULT NULL,
  `started_at` datetime(6) DEFAULT NULL,
  `status` enum('AVAILABLE','COMPLETED','IN_PROGRESS') COLLATE utf8mb4_unicode_ci NOT NULL,
  `steps_json` text COLLATE utf8mb4_unicode_ci,
  `submitted_answer` text COLLATE utf8mb4_unicode_ci,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKcmn45jll39yqkn76fydcjye5b` (`student_profile_id`),
  CONSTRAINT `FKcmn45jll39yqkn76fydcjye5b` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `learning_activities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `completed_at` datetime(6) DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `estimated_hours` double DEFAULT NULL,
  `resource_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` enum('COMPLETED','IN_PROGRESS','PENDING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` enum('COURSE','PRACTICE','PROJECT','READING','SIMULATION') COLLATE utf8mb4_unicode_ci NOT NULL,
  `week_number` int NOT NULL,
  `roadmap_id` bigint NOT NULL,
  `skill_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9g10qefwec8cj1p705p93rctx` (`roadmap_id`),
  KEY `FK5n94axlv3yofxb1gmgrqmioq6` (`skill_id`),
  CONSTRAINT `FK5n94axlv3yofxb1gmgrqmioq6` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`),
  CONSTRAINT `FK9g10qefwec8cj1p705p93rctx` FOREIGN KEY (`roadmap_id`) REFERENCES `learning_roadmaps` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `learning_roadmaps` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `active` bit(1) NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `generated_at` datetime(6) NOT NULL,
  `summary` text COLLATE utf8mb4_unicode_ci,
  `target_weeks` int NOT NULL,
  `title` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_roadmap_student` (`student_profile_id`),
  CONSTRAINT `FKli98qrqmf0vuftnxmcp8uvgt5` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `platform_settings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `description` varchar(300) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setting_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `setting_value` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKayks1ajfa52rvppxmhanlyvht` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `portfolio_profiles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `about` text COLLATE utf8mb4_unicode_ci,
  `github_username` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `headline` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `linkedin_url` varchar(300) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `public_visible` bit(1) NOT NULL,
  `show_email` bit(1) NOT NULL,
  `show_projects` bit(1) NOT NULL,
  `show_scores` bit(1) NOT NULL,
  `slug` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKsoh71u3v19ljcqn4ysid65sh0` (`slug`),
  UNIQUE KEY `UKsy8laf03uw4qndng42uyl6mck` (`student_profile_id`),
  CONSTRAINT `FK9ej57gjtt2vn5tfnbq5jrgcq1` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `progress_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `coding_score` double NOT NULL,
  `communication_score` double NOT NULL,
  `database_api_score` double NOT NULL,
  `debugging_score` double NOT NULL,
  `generated_at` datetime(6) NOT NULL,
  `period_label` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `problem_solving_score` double NOT NULL,
  `project_score` double NOT NULL,
  `readiness_score` double NOT NULL,
  `recommended_actions` text COLLATE utf8mb4_unicode_ci,
  `snapshot_json` text COLLATE utf8mb4_unicode_ci,
  `strengths` text COLLATE utf8mb4_unicode_ci,
  `weaknesses` text COLLATE utf8mb4_unicode_ci,
  `workflow_score` double NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_progress_student` (`student_profile_id`),
  CONSTRAINT `FKt8isey1abepth13dfc2ro4mx7` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_milestones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `completed_at` datetime(6) DEFAULT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `order_index` int NOT NULL,
  `status` enum('COMPLETED','IN_PROGRESS','PENDING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `weight_percent` int NOT NULL,
  `project_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKf89i5mou2qk96lrjgb8of4mdq` (`project_id`),
  CONSTRAINT `FKf89i5mou2qk96lrjgb8of4mdq` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_submissions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `ai_feedback` text COLLATE utf8mb4_unicode_ci,
  `ai_score` double DEFAULT NULL,
  `is_demo` bit(1) NOT NULL,
  `deployment_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `documentation_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `github_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `notes` text COLLATE utf8mb4_unicode_ci,
  `requirement_coverage` text COLLATE utf8mb4_unicode_ci,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `status` enum('REVIEWED','SUBMITTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `submitted_at` datetime(6) NOT NULL,
  `project_id` bigint NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK34r3v4wlh63x2urc9rmm68sul` (`project_id`),
  KEY `FKq6p3odlbeu54hf0qe61nq0pn` (`student_profile_id`),
  CONSTRAINT `FK34r3v4wlh63x2urc9rmm68sul` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `FKq6p3odlbeu54hf0qe61nq0pn` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `projects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `ai_generated` bit(1) NOT NULL,
  `api_endpoints` text COLLATE utf8mb4_unicode_ci,
  `business_use_case` text COLLATE utf8mb4_unicode_ci,
  `category` enum('AI_INTEGRATED','DATABASE','FULL_STACK','JAVA','REACT','REST_API','SPRING_BOOT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `database_schema` text COLLATE utf8mb4_unicode_ci,
  `is_demo` bit(1) NOT NULL,
  `deployment_requirements` text COLLATE utf8mb4_unicode_ci,
  `difficulty` enum('EASY','HARD','MEDIUM') COLLATE utf8mb4_unicode_ci NOT NULL,
  `evaluation_criteria` text COLLATE utf8mb4_unicode_ci,
  `functional_requirements` text COLLATE utf8mb4_unicode_ci,
  `non_functional_requirements` text COLLATE utf8mb4_unicode_ci,
  `problem_statement` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `slug` varchar(220) COLLATE utf8mb4_unicode_ci NOT NULL,
  `started_at` datetime(6) DEFAULT NULL,
  `status` enum('EVALUATED','GENERATED','IN_PROGRESS','SUBMITTED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `technologies` text COLLATE utf8mb4_unicode_ci,
  `is_template` bit(1) NOT NULL,
  `testing_requirements` text COLLATE utf8mb4_unicode_ci,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_profile_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKcxqk67qijm09gpgig8a997mb0` (`slug`),
  KEY `idx_project_student` (`student_profile_id`),
  KEY `idx_project_category` (`category`),
  CONSTRAINT `FKpgj4cobm9o4rsr3167tmqe2lw` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` enum('ADMIN','STUDENT') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `skills` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category` enum('COMMUNICATION','DATABASE','DEBUGGING','DSA','JAVA','OOP','PROBLEM_SOLVING','REACT','REST_API','SOFTWARE_FUNDAMENTALS','SPRING','SQL','TESTING','WORKFLOW') COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `industry_relevant` bit(1) NOT NULL,
  `name` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK85woe63nu9klkk9fa73vf0jd0` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `student_profiles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `branch` varchar(80) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `career_goal` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `cgpa` double DEFAULT NULL,
  `college` varchar(160) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `degree` varchar(120) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `last_active_at` datetime(6) DEFAULT NULL,
  `learning_streak` int NOT NULL,
  `onboarding_completed` bit(1) NOT NULL,
  `previous_projects` text COLLATE utf8mb4_unicode_ci,
  `programming_languages` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `semester` int DEFAULT NULL,
  `technical_skills` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKhlcwb2egnj8mj3e0mouse1lgy` (`user_id`),
  CONSTRAINT `FK32koy3tgqtaujxhfsn0b9pel2` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `student_skills` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `last_updated_at` datetime(6) DEFAULT NULL,
  `practical_evidence_count` int NOT NULL,
  `practical_score` double NOT NULL,
  `theory_evidence_count` int NOT NULL,
  `theory_score` double NOT NULL,
  `skill_id` bigint NOT NULL,
  `student_profile_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_skill` (`student_profile_id`,`skill_id`),
  KEY `FKdyl6ffxg89qebmlpcg2x3fnbw` (`skill_id`),
  CONSTRAINT `FK3llu0hfl6warqtjivwd8bfkt5` FOREIGN KEY (`student_profile_id`) REFERENCES `student_profiles` (`id`),
  CONSTRAINT `FKdyl6ffxg89qebmlpcg2x3fnbw` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_roles` (
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`user_id`,`role_id`),
  KEY `FKh8ciramu9cc9q3qcqiv4ue8a6` (`role_id`),
  CONSTRAINT `FKh8ciramu9cc9q3qcqiv4ue8a6` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`),
  CONSTRAINT `FKhfh9dx7w3ubf1co1vdev94g3f` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `is_demo` bit(1) NOT NULL,
  `email` varchar(160) COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` bit(1) NOT NULL,
  `full_name` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_users_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


