DROP DATABASE IF EXISTS `hausverwaltung_test`;
CREATE DATABASE `hausverwaltung_test` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;
USE `hausverwaltung_test`;

CREATE USER 'hausverwaltung-test'@'%' IDENTIFIED BY '1234';
GRANT ALL PRIVILEGES ON hausverwaltung_test.* TO 'hausverwaltung-test'@'%';

FLUSH PRIVILEGES;