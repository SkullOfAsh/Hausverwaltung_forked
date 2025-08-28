CREATE TABLE IF NOT EXISTS `customer` (
  `id` uuid NOT NULL,
  `first_name` varchar(100) NOT NULL,
  `last_name` varchar(100) NOT NULL,
  `gender` enum('M','D','U','W') NOT NULL,
  `birth_date` date DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `reading` (
  `id` uuid NOT NULL,
  `real_id` int(11) NOT NULL AUTO_INCREMENT,
  `customer_id` uuid DEFAULT NULL,
  `date_of_reading` date NOT NULL,
  `date_of_entry` datetime NOT NULL DEFAULT '0000-00-00 00:00:00' ON UPDATE current_timestamp(),
  `kind_of_meter` enum('HEIZUNG','STROM','UNBEKANNT','WASSER') NOT NULL,
  `meter_count` double NOT NULL,
  `meter_id` varchar(100) NOT NULL,
  `comment` text DEFAULT NULL,
  `substitute` tinyint(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `real_id` (`real_id`),
  KEY `customer_id` (`customer_id`),
  CONSTRAINT `reading_ibfk_1` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
