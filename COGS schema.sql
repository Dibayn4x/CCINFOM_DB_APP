-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: cogs
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `developer_record`
--

DROP TABLE IF EXISTS `developer_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `developer_record` (
  `developer_id` int NOT NULL AUTO_INCREMENT,
  `developer_name` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`developer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `developer_record`
--

LOCK TABLES `developer_record` WRITE;
/*!40000 ALTER TABLE `developer_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `developer_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `game_record`
--

DROP TABLE IF EXISTS `game_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `game_record` (
  `game_id` int NOT NULL AUTO_INCREMENT,
  `game_name` varchar(255) DEFAULT NULL,
  `genre` varchar(255) DEFAULT NULL,
  `status` enum('Available','Unavailable') DEFAULT NULL,
  `release_date` date DEFAULT NULL,
  `developer_id` int NOT NULL,
  PRIMARY KEY (`game_id`),
  KEY `developer_id` (`developer_id`),
  CONSTRAINT `game_record_ibfk_1` FOREIGN KEY (`developer_id`) REFERENCES `developer_record` (`developer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `game_record`
--

LOCK TABLES `game_record` WRITE;
/*!40000 ALTER TABLE `game_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `game_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transaction_record`
--

DROP TABLE IF EXISTS `transaction_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transaction_record` (
  `receipt_no` int NOT NULL AUTO_INCREMENT,
  `purchase_date` date DEFAULT NULL,
  `payment_method` enum('e-wallet','card') DEFAULT NULL,
  `game_price` decimal(6,2) DEFAULT NULL,
  `transaction_status` enum('Completed','Ongoing','Cancelled') DEFAULT NULL,
  `steam_id` int NOT NULL,
  `game_id` int NOT NULL,
  PRIMARY KEY (`receipt_no`),
  KEY `steam_id` (`steam_id`),
  KEY `game_id` (`game_id`),
  CONSTRAINT `transaction_record_ibfk_1` FOREIGN KEY (`steam_id`) REFERENCES `user_record` (`steam_id`),
  CONSTRAINT `transaction_record_ibfk_2` FOREIGN KEY (`game_id`) REFERENCES `game_record` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transaction_record`
--

LOCK TABLES `transaction_record` WRITE;
/*!40000 ALTER TABLE `transaction_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `transaction_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_favorites`
--

DROP TABLE IF EXISTS `user_favorites`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_favorites` (
  `steam_id` int NOT NULL,
  `game_id` int NOT NULL,
  `date_added` date DEFAULT NULL,
  PRIMARY KEY (`steam_id`,`game_id`),
  KEY `game_id` (`game_id`),
  CONSTRAINT `user_favorites_ibfk_1` FOREIGN KEY (`steam_id`) REFERENCES `user_record` (`steam_id`),
  CONSTRAINT `user_favorites_ibfk_2` FOREIGN KEY (`game_id`) REFERENCES `game_record` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_favorites`
--

LOCK TABLES `user_favorites` WRITE;
/*!40000 ALTER TABLE `user_favorites` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_favorites` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_library`
--

DROP TABLE IF EXISTS `user_library`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_library` (
  `steam_id` int NOT NULL,
  `game_id` int NOT NULL,
  `lib_status` enum('Available','Unavailable') DEFAULT NULL,
  `date_added` date DEFAULT NULL,
  PRIMARY KEY (`steam_id`,`game_id`),
  KEY `game_id` (`game_id`),
  CONSTRAINT `user_library_ibfk_1` FOREIGN KEY (`steam_id`) REFERENCES `user_record` (`steam_id`),
  CONSTRAINT `user_library_ibfk_2` FOREIGN KEY (`game_id`) REFERENCES `game_record` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_library`
--

LOCK TABLES `user_library` WRITE;
/*!40000 ALTER TABLE `user_library` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_library` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_record`
--

DROP TABLE IF EXISTS `user_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_record` (
  `steam_id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`steam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_record`
--

LOCK TABLES `user_record` WRITE;
/*!40000 ALTER TABLE `user_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_wishlist`
--

DROP TABLE IF EXISTS `user_wishlist`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_wishlist` (
  `steam_id` int NOT NULL,
  `game_id` int NOT NULL,
  `priority` int DEFAULT NULL,
  `date_added` date DEFAULT NULL,
  PRIMARY KEY (`steam_id`,`game_id`),
  KEY `game_id` (`game_id`),
  CONSTRAINT `user_wishlist_ibfk_1` FOREIGN KEY (`steam_id`) REFERENCES `user_record` (`steam_id`),
  CONSTRAINT `user_wishlist_ibfk_2` FOREIGN KEY (`game_id`) REFERENCES `game_record` (`game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_wishlist`
--

LOCK TABLES `user_wishlist` WRITE;
/*!40000 ALTER TABLE `user_wishlist` DISABLE KEYS */;
/*!40000 ALTER TABLE `user_wishlist` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-25 11:53:54
