-- phpMyAdmin SQL Dump
-- version 5.1.2
-- https://www.phpmyadmin.net/
--
-- Gép: localhost:3306
-- Létrehozás ideje: 2026. Dec 11. 10:13
-- Kiszolgáló verziója: 5.7.24
-- PHP verzió: 8.3.1

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Adatbázis: `cleanride`
--
CREATE DATABASE IF NOT EXISTS `cleanride` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `cleanride`;

DELIMITER $$
--
-- Eljárások
--
DROP PROCEDURE IF EXISTS `add_appointment_service`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `add_appointment_service` (IN `appointmentIdIn` INT, IN `serviceIdIn` INT, IN `priceIn` INT)   INSERT INTO appointment_services (appointment_id, service_id, price)
  VALUES (appointmentIdIn, serviceIdIn, priceIn)$$

DROP PROCEDURE IF EXISTS `add_appointment_slot`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `add_appointment_slot` (IN `appointmentIdIn` INT, IN `workerIdIn` INT, IN `vehicleIdIn` INT, IN `dateIn` DATE, IN `slotStartIn` TIME)   INSERT INTO appointment_slots (appointment_id, worker_id, vehicle_id, slot_date, slot_start)
  VALUES (appointmentIdIn, workerIdIn, vehicleIdIn, dateIn, slotStartIn)$$

DROP PROCEDURE IF EXISTS `consume_token_attempt`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `consume_token_attempt` (IN `idIn` INT, IN `maxIn` INT)   BEGIN
  UPDATE auth_tokens SET attempts = attempts + 1 WHERE id = idIn AND attempts < maxIn;
  SELECT ROW_COUNT();
END$$

DROP PROCEDURE IF EXISTS `count_appointments_by_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `count_appointments_by_user` (IN `userIdIn` INT)   SELECT COUNT(*) AS total FROM appointments WHERE user_id = userIdIn$$

DROP PROCEDURE IF EXISTS `count_vehicles_by_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `count_vehicles_by_user` (IN `userIdIn` INT)   SELECT COUNT(*) AS total FROM vehicles WHERE user_id = userIdIn$$

DROP PROCEDURE IF EXISTS `create_appointment`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_appointment` (IN `userIdIn` INT(11), IN `vehicleIdIn` INT(11), IN `workerIdIn` INT(11), IN `dateTimeIn` DATETIME, IN `endDateTimeIn` DATETIME, IN `notesIn` TEXT, IN `totalPriceIn` INT)   BEGIN
    INSERT INTO appointments (user_id, vehicle_id, worker_id, appointment_datetime,
                              end_datetime, notes, total_price)
    VALUES (userIdIn, vehicleIdIn, workerIdIn, datetimeIn,
            endDateTimeIn, notesIn, totalPriceIn);

    SELECT id, user_id, vehicle_id, worker_id, appointment_datetime, end_datetime,
           status, cancelled_at, notes, total_price, price_percent,
           created_at, updated_at
    FROM appointments
    WHERE id = LAST_INSERT_ID();
END$$

DROP PROCEDURE IF EXISTS `create_auth_token`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_auth_token` (IN `userIdIn` INT(11), IN `adminIdIn` INT(11), IN `typeIn` VARCHAR(30), IN `tokenHashIn` VARCHAR(255), IN `expiresAtIn` DATETIME)   BEGIN
    INSERT INTO auth_tokens (user_id, admin_id, type, token_hash, expires_at)
    VALUES (userIdIn, adminIdIn, typeIn, tokenHashIn, expiresAtIn);
END$$

DROP PROCEDURE IF EXISTS `create_email_verification_token`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_email_verification_token` (IN `userIdIn` INT, IN `tokenHashIn` VARCHAR(255), IN `expiresAtIn` DATETIME, IN `createdAtIn` DATETIME)   BEGIN
    INSERT INTO auth_tokens (user_id, admin_id, type, token_hash, expires_at, created_at)
    VALUES (userIdIn, NULL, 'emailVerification', tokenHashIn, expiresAtIn, createdAtIn);
END$$

DROP PROCEDURE IF EXISTS `create_password_reset_token`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_password_reset_token` (IN `userIdIn` INT, IN `tokenHashIn` VARCHAR(255), IN `expiresAtIn` DATETIME, IN `createdAtIn` DATETIME)   BEGIN
    INSERT INTO auth_tokens (user_id, admin_id, type, token_hash, expires_at, created_at)
    VALUES (userIdIn, NULL, 'passwordReset', tokenHashIn, expiresAtIn, createdAtIn);
END$$

DROP PROCEDURE IF EXISTS `create_service`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_service` (IN `nameIN` VARCHAR(100), IN `descriptionIn` TEXT, IN `priceIn` INT(11), IN `durationMinutesIn` INT(11))   BEGIN
 INSERT INTO services (name, description,price , duration_minutes)
  VALUES (nameIn, descriptionIn, priceIn, durationMinutesIn);

  SELECT id, name, description,price, duration_minutes, active,created_at, updated_at
  FROM services
  WHERE id = LAST_INSERT_ID();
  END$$

DROP PROCEDURE IF EXISTS `create_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_user` (IN `nameIn` VARCHAR(50), IN `emailIn` VARCHAR(100), IN `phoneIn` VARCHAR(20), IN `passwordIn` VARCHAR(255))   BEGIN
  INSERT INTO users (name, email, phone, password)
  VALUES (nameIn, emailIn, phoneIn, passwordIn);

  SELECT id, name, email, email_verified, phone, password, xp_points,
         loyalty_level, is_deleted, deleted_at, created_at, updated_at
  FROM users
  WHERE id = LAST_INSERT_ID();
END$$

DROP PROCEDURE IF EXISTS `create_vehicle`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_vehicle` (IN `user_idIn` INT(11), IN `brandIn` VARCHAR(100), IN `license_plateIn` VARCHAR(20), IN `vehicle_typeIn` VARCHAR(100))   BEGIN
    INSERT INTO vehicles (user_id, brand, license_plate, vehicle_type)
    VALUES (user_idIn, brandIn, license_plateIn, vehicle_typeIn);

    SELECT id, user_id, brand, license_plate, vehicle_type,
           is_deleted, deleted_at, created_at, updated_at
    FROM vehicles
    WHERE id = LAST_INSERT_ID();
END$$

DROP PROCEDURE IF EXISTS `create_worker`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_worker` (IN `firstNameIn` VARCHAR(50), IN `lastNameIn` VARCHAR(50), IN `phoneIn` VARCHAR(20), IN `emailIn` VARCHAR(100), IN `passwordIn` VARCHAR(255), IN `workStartIn` TIME, IN `workEndIn` TIME)   BEGIN
  INSERT INTO workers (first_name, last_name, phone, email, password, work_start, work_end)
  VALUES (firstNameIn, lastNameIn, phoneIn, emailIn, passwordIn, workStartIn, workEndIn);
  SELECT id, first_name, last_name, phone, email, password, work_start, work_end,
         is_deleted, deleted_at, created_at, updated_at
  FROM workers
  WHERE id = LAST_INSERT_ID();
END$$

DROP PROCEDURE IF EXISTS `create_worker_session`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_worker_session` (IN `workerIdIn` INT(11), IN `tokenHashIn` VARCHAR(255), IN `expiresAtIn` DATETIME)   INSERT INTO auth_tokens (worker_id, type, token_hash, expires_at)
VALUES (workerIdIn, 'session', tokenHashIn, expiresAtIn)$$

DROP PROCEDURE IF EXISTS `create_worker_time_off`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `create_worker_time_off` (IN `workerIdIn` INT(11), IN `startDateIn` DATE, IN `endDateIn` DATE, IN `reasonIn` TEXT)   BEGIN
  INSERT INTO worker_time_off (worker_id, start_date, end_date, reason)
  VALUES (workerIdIn, startDateIn, endDateIn, reasonIn);

  SELECT id, worker_id, start_date, end_date, reason, created_at
  FROM worker_time_off
  WHERE id = LAST_INSERT_ID();
END$$

DROP PROCEDURE IF EXISTS `deactivate_service`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `deactivate_service` (IN `idIn` INT(11))   UPDATE services
SET active = false
WHERE id = idIn AND active = true$$

DROP PROCEDURE IF EXISTS `delete_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `delete_user` (IN `idIn` INT)   BEGIN
    UPDATE users
    SET is_deleted = TRUE,
        deleted_at = UTC_TIMESTAMP(),
        name = 'deleted',
        email = CONCAT('deleted-', id, '@deleted.invalid'),
        phone = CONCAT('del-', id),
        password = '!'
    WHERE id = idIn AND is_deleted = FALSE;

    UPDATE vehicles
    SET is_deleted = TRUE, deleted_at = UTC_TIMESTAMP()
    WHERE user_id = idIn AND is_deleted = FALSE;
END$$

DROP PROCEDURE IF EXISTS `delete_vehicle`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `delete_vehicle` (IN `idIn` INT(11))   UPDATE vehicles
SET is_deleted = TRUE, deleted_at = NOW()
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `delete_worker`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `delete_worker` (IN `idIn` INT(11))   UPDATE workers
SET is_deleted = TRUE,
    deleted_at = UTC_TIMESTAMP(),
    email = CONCAT('deleted-worker-', id, '@deleted.invalid'),
    phone = CONCAT('delw-', id),
    password = '!'
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `end_worker_time_off`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `end_worker_time_off` (IN `idIn` INT(11), IN `endDateIn` DATE)   BEGIN
  UPDATE worker_time_off
  SET end_date = endDateIn
  WHERE id = idIn AND end_date IS NULL AND start_date <= endDateIn;
  SELECT ROW_COUNT();
END$$

DROP PROCEDURE IF EXISTS `exists_by_admin_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_admin_email` (IN `emailIn` VARCHAR(100))   SELECT id, name, email, phone, password,
        is_deleted, deleted_at, created_at, updated_at
FROM admins
WHERE email = emailIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_by_licenseplate`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_licenseplate` (IN `license_plateIn` VARCHAR(100))   SELECT id, user_id, brand, license_plate, vehicle_type,  is_deleted, deleted_at, created_at, updated_at
FROM vehicles
WHERE license_plate = license_plateIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_by_service_name`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_service_name` (IN `nameIn` VARCHAR(100))   SELECT id, name, description, price, duration_minutes, active,created_at, updated_at
FROM services
WHERE name = nameIn AND active = True$$

DROP PROCEDURE IF EXISTS `exists_by_user_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_user_email` (IN `emailIn` VARCHAR(100))   SELECT id, name, email, email_verified, phone, password, xp_points,
       loyalty_level, is_deleted, deleted_at, created_at, updated_at
FROM users
WHERE email = emailIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_by_user_phone`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_user_phone` (IN `phoneIn` VARCHAR(100))   SELECT id, name, email, email_verified, phone, password, xp_points,
       loyalty_level, is_deleted, deleted_at, created_at, updated_at
FROM users
WHERE phone = phoneIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_by_worker_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_worker_email` (IN `emailIn` VARCHAR(100))   SELECT id FROM workers WHERE email = emailIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_by_worker_phone`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_by_worker_phone` (IN `phoneIn` VARCHAR(20))   SELECT id FROM workers WHERE phone = phoneIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `exists_time_off_overlap`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_time_off_overlap` (IN `workerIdIn` INT(11), IN `startDateIn` DATE, IN `endDateIn` DATE)   SELECT id, worker_id, start_date, end_date, reason, created_at
FROM worker_time_off
WHERE worker_id = workerIdIn
  AND start_date <= COALESCE(endDateIn, DATE('9999-12-31'))
  AND COALESCE(end_date, DATE('9999-12-31')) >= startDateIn$$

DROP PROCEDURE IF EXISTS `exists_valid_auth_token_for_login`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `exists_valid_auth_token_for_login` (IN `tokenHashIn` VARCHAR(255), IN `nowIn` DATETIME)   BEGIN
    SELECT t.id
    FROM auth_tokens t
    LEFT JOIN users   u ON u.id = t.user_id
    LEFT JOIN admins  a ON a.id = t.admin_id
    LEFT JOIN workers w ON w.id = t.worker_id
    WHERE t.token_hash = tokenHashIn
      AND t.type = 'session'
      AND t.used_at IS NULL
      AND t.expires_at > nowIn
      AND ((t.user_id   IS NOT NULL AND u.is_deleted = 0)
        OR (t.admin_id  IS NOT NULL AND a.is_deleted = 0)
        OR (t.worker_id IS NOT NULL AND w.is_deleted = 0))
    LIMIT 1;
END$$

DROP PROCEDURE IF EXISTS `get_active_email_verification_token`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_active_email_verification_token` (IN `userIdIn` INT, IN `nowIn` DATETIME)   BEGIN
    SELECT id, token_hash, attempts
    FROM auth_tokens
    WHERE user_id = userIdIn
      AND type = 'emailVerification'
      AND used_at IS NULL
      AND expires_at > nowIn
    ORDER BY id DESC
    LIMIT 1;
END$$

DROP PROCEDURE IF EXISTS `get_active_password_reset_token`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_active_password_reset_token` (IN `userIdIn` INT, IN `nowIn` DATETIME)   BEGIN
    SELECT id, token_hash, attempts
    FROM auth_tokens
    WHERE user_id = userIdIn
      AND type = 'passwordReset'
      AND used_at IS NULL
      AND expires_at > nowIn
    ORDER BY id DESC
    LIMIT 1;
END$$

DROP PROCEDURE IF EXISTS `get_admin_by_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_admin_by_email` (IN `emailIN` VARCHAR(100))   BEGIN
  SELECT id, name, email,  phone, password,
          is_deleted, deleted_at, created_at, updated_at
  FROM admins
  WHERE email = emailIn AND is_deleted = FALSE;
END$$

DROP PROCEDURE IF EXISTS `get_all_active_services`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_all_active_services` ()   SELECT id, name, description, price, duration_minutes, active, created_at, updated_at
FROM services
WHERE active = TRUE$$

DROP PROCEDURE IF EXISTS `get_all_services`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_all_services` ()   SELECT id, name, description, price, duration_minutes, active, created_at, updated_at
FROM services$$

DROP PROCEDURE IF EXISTS `get_all_users`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_all_users` ()   SELECT id, name, email, email_verified, phone, password, xp_points,
       loyalty_level, is_deleted, deleted_at, created_at, updated_at
FROM users
WHERE is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `get_all_workers`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_all_workers` ()   SELECT id, first_name, last_name, phone, email, password, work_start, work_end,
       is_deleted, deleted_at, created_at, updated_at
FROM workers
WHERE is_deleted = FALSE
ORDER BY last_name, first_name$$

DROP PROCEDURE IF EXISTS `get_appointment_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_appointment_by_id` (IN `idIn` INT(11))   SELECT id, user_id, vehicle_id, worker_id, appointment_datetime,end_datetime,status,cancelled_at,notes,total_price,price_percent,created_at, updated_at
  FROM appointments
WHERE  id = idIn$$

DROP PROCEDURE IF EXISTS `get_appointment_by_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_appointment_by_user` (IN `user_idIn` INT(11))   SELECT id, user_id, vehicle_id, worker_id, appointment_datetime,end_datetime,status,cancelled_at,notes,total_price,price_percent,created_at, updated_at
  FROM appointments
WHERE  user_id = user_idIn$$

DROP PROCEDURE IF EXISTS `get_current_time_off_by_worker`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_current_time_off_by_worker` (IN `workerIdIn` INT(11), IN `todayIn` DATE)   SELECT id, worker_id, start_date, end_date, reason, created_at
FROM worker_time_off
WHERE worker_id = workerIdIn
  AND start_date <= todayIn
  AND (end_date IS NULL OR end_date >= todayIn)$$

DROP PROCEDURE IF EXISTS `get_email_verification_send_stats`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_email_verification_send_stats` (IN `userIdIn` INT, IN `hourAgoIn` DATETIME, IN `cooldownAgoIn` DATETIME)   BEGIN
    SELECT COUNT(id) AS sent_last_hour,
           COALESCE(SUM(created_at > cooldownAgoIn), 0) AS sent_in_cooldown
    FROM auth_tokens
    WHERE user_id = userIdIn
      AND type = 'emailVerification'
      AND created_at >= hourAgoIn;
END$$

DROP PROCEDURE IF EXISTS `get_password_reset_send_stats`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_password_reset_send_stats` (IN `userIdIn` INT, IN `hourAgoIn` DATETIME, IN `cooldownAgoIn` DATETIME)   BEGIN
    SELECT COUNT(id) AS sent_last_hour,
           COALESCE(SUM(created_at > cooldownAgoIn), 0) AS sent_in_cooldown
    FROM auth_tokens
    WHERE user_id = userIdIn
      AND type = 'passwordReset'
      AND created_at >= hourAgoIn;
END$$

DROP PROCEDURE IF EXISTS `get_services_by_appointment`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_services_by_appointment` (IN `appointmentIdIn` INT)   BEGIN
    SELECT service_id, price
    FROM appointment_services
    WHERE appointment_id = appointmentIdIn;
END$$

DROP PROCEDURE IF EXISTS `get_service_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_service_by_id` (IN `idIn` INT)   SELECT id, name, description, price, duration_minutes, active, created_at, updated_at
FROM services
WHERE  id = idIn And active = TRUE$$

DROP PROCEDURE IF EXISTS `get_service_by_id_all`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_service_by_id_all` (IN `idIN` INT)   SELECT id, name, description, price, duration_minutes, active, created_at, updated_at
FROM services
WHERE  id = idIn$$

DROP PROCEDURE IF EXISTS `get_shop_hours`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_shop_hours` ()   SELECT opening_time, closing_time FROM shop_hours WHERE id = 1$$

DROP PROCEDURE IF EXISTS `get_taken_slots`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_taken_slots` (IN `ClosedDateIn` DATE)   SELECT worker_id, slot_start FROM appointment_slots WHERE slot_date = ClosedDateIn$$

DROP PROCEDURE IF EXISTS `get_time_off_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_time_off_by_id` (IN `idIn` INT(11))   SELECT id, worker_id, start_date, end_date, reason, created_at
FROM worker_time_off
WHERE id = IdIn
ORDER BY start_date DESC$$

DROP PROCEDURE IF EXISTS `get_time_off_by_worker`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_time_off_by_worker` (IN `workerIdIn` INT(11))   SELECT id, worker_id, start_date, end_date, reason, created_at
FROM worker_time_off
WHERE worker_id = workerIdIn
ORDER BY start_date DESC$$

DROP PROCEDURE IF EXISTS `get_user_by_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_user_by_email` (IN `emailIn` VARCHAR(100))   BEGIN
  SELECT id, name, email, email_verified, phone, password, xp_points,
         loyalty_level, is_deleted, deleted_at, created_at, updated_at
  FROM users
  WHERE email = emailIn AND is_deleted = FALSE;
END$$

DROP PROCEDURE IF EXISTS `get_user_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_user_by_id` (IN `idIn` INT)   SELECT id, name, email, email_verified, phone, password, xp_points,
       loyalty_level, is_deleted, deleted_at, created_at, updated_at
FROM users
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `get_vehicle_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_vehicle_by_id` (IN `idIn` INT(11))   SELECT id, user_id, brand, license_plate, vehicle_type,is_deleted, deleted_at, created_at, updated_at
  FROM vehicles
WHERE  id = idIn and is_deleted = false$$

DROP PROCEDURE IF EXISTS `get_vehicle_by_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_vehicle_by_user` (IN `user_idIn` INT(11))   SELECT id, user_id, brand, license_plate, vehicle_type,is_deleted, deleted_at, created_at, updated_at
  FROM vehicles
WHERE  user_id = user_idIn and is_deleted = 0$$

DROP PROCEDURE IF EXISTS `get_worker_by_email`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_worker_by_email` (IN `emailIn` VARCHAR(100))   SELECT id, first_name, last_name, phone, email, password, work_start, work_end,
       is_deleted, deleted_at, created_at, updated_at
FROM workers
WHERE email = emailIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `get_worker_by_id`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `get_worker_by_id` (IN `idIn` INT(11))   SELECT id, first_name, last_name, phone, email, password, work_start, work_end,
       is_deleted, deleted_at, created_at, updated_at
FROM workers
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `hard_delete_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `hard_delete_user` (IN `idIn` INT)   BEGIN
    DELETE FROM auth_tokens WHERE user_id = idIn;
    DELETE FROM users WHERE id = idIn;
END$$

DROP PROCEDURE IF EXISTS `invalidate_email_verification_tokens`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `invalidate_email_verification_tokens` (IN `userIdIn` INT, IN `nowIn` DATETIME)   BEGIN
    UPDATE auth_tokens
    SET used_at = nowIn
    WHERE user_id = userIdIn
      AND type = 'emailVerification'
      AND used_at IS NULL;
END$$

DROP PROCEDURE IF EXISTS `invalidate_password_reset_tokens`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `invalidate_password_reset_tokens` (IN `userIdIn` INT, IN `nowIn` DATETIME)   BEGIN
    UPDATE auth_tokens
    SET used_at = nowIn
    WHERE user_id = userIdIn
      AND type = 'passwordReset'
      AND used_at IS NULL;
END$$

DROP PROCEDURE IF EXISTS `is_closed_days`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `is_closed_days` (IN `ClosedDateIn` DATE)   SELECT closed_date FROM closed_days WHERE closed_date = ClosedDateIn$$

DROP PROCEDURE IF EXISTS `mark_email_verified`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `mark_email_verified` (IN `idIn` INT)   UPDATE users SET email_verified = 1 WHERE id = idIn$$

DROP PROCEDURE IF EXISTS `mark_token_used`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `mark_token_used` (IN `idIn` INT, IN `nowIn` DATETIME)   BEGIN
    UPDATE auth_tokens SET used_at = nowIn WHERE id = idIn AND used_at IS NULL;
    SELECT ROW_COUNT();
END$$

DROP PROCEDURE IF EXISTS `permanent_remove_deleted_users`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `permanent_remove_deleted_users` (IN `cutoffIn` DATETIME)   BEGIN
    -- tokens first: auth_tokens has an FK to users
    DELETE FROM auth_tokens
    WHERE user_id IN (
        SELECT id FROM (
            SELECT u.id FROM users u
            WHERE u.is_deleted = 1
              AND u.deleted_at < cutoffIn
              AND NOT EXISTS (SELECT 1 FROM appointments a WHERE a.user_id = u.id)
        ) AS removable
    );

    -- vehicles go with the user (ON DELETE CASCADE)
    DELETE FROM users
    WHERE is_deleted = 1
      AND deleted_at < cutoffIn
      AND NOT EXISTS (SELECT 1 FROM appointments a WHERE a.user_id = users.id);

    SELECT ROW_COUNT() AS removed;
END$$

DROP PROCEDURE IF EXISTS `purge_expired_tokens`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `purge_expired_tokens` (IN `cutoffIn` DATETIME)   DELETE FROM auth_tokens WHERE expires_at < cutoffIn$$

DROP PROCEDURE IF EXISTS `reactivate_service`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `reactivate_service` (IN `idIn` INT(11))   UPDATE services
set active = True
WHERE id = idIn AND active = False$$

DROP PROCEDURE IF EXISTS `revoke_session`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `revoke_session` (IN `tokenHashIn` VARCHAR(255), IN `nowIn` DATETIME)   UPDATE auth_tokens
SET used_at = nowIn
WHERE token_hash = tokenHashIn AND type = 'session' AND used_at IS NULL$$

DROP PROCEDURE IF EXISTS `revoke_user_sessions`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `revoke_user_sessions` (IN `userIdIn` INT, IN `nowIn` DATETIME)   BEGIN
    UPDATE auth_tokens
    SET used_at = nowIn
    WHERE user_id = userIdIn
      AND type = 'session'
      AND used_at IS NULL;
END$$

DROP PROCEDURE IF EXISTS `revoke_worker_sessions`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `revoke_worker_sessions` (IN `workerIdIn` INT(11), IN `nowIn` DATETIME)   UPDATE auth_tokens
SET used_at = nowIn
WHERE worker_id = workerIdIn AND type = 'session' AND used_at IS NULL$$

DROP PROCEDURE IF EXISTS `update_service`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_service` (IN `idIn` INT, IN `nameIn` VARCHAR(100), IN `descriptionIn` TEXT, IN `priceIn` INT, IN `durationMinutesIn` INT)   BEGIN
  UPDATE services
  SET name = nameIn, description = descriptionIn,
      price = priceIn, duration_minutes = durationMinutesIn
  WHERE id = idIn AND active = TRUE;
END$$

DROP PROCEDURE IF EXISTS `update_shop_hours`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_shop_hours` (IN `openingIn` TIME, IN `closingIn` TIME)   UPDATE shop_hours SET opening_time = openingIn, closing_time = closingIn WHERE id = 1$$

DROP PROCEDURE IF EXISTS `update_user`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_user` (IN `idIn` INT(11), IN `nameIn` VARCHAR(50), IN `emailIn` VARCHAR(100), IN `phoneIn` VARCHAR(20))   UPDATE users
SET name = nameIn,
    email_verified = IF(email = emailIn, email_verified, 0),
    email = emailIn,
    phone = phoneIn
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `update_user_password`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_user_password` (IN `idIn` INT, IN `passwordIn` VARCHAR(255))   BEGIN
    UPDATE users SET password = passwordIn WHERE id = idIn AND is_deleted = FALSE;
END$$

DROP PROCEDURE IF EXISTS `update_user_registration`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_user_registration` (IN `idIn` INT, IN `nameIn` VARCHAR(50), IN `phoneIn` VARCHAR(20), IN `passwordIn` VARCHAR(255))   UPDATE users
    SET name = nameIn,
        phone = phoneIn,
        password = passwordIn
    WHERE id = idIn$$

DROP PROCEDURE IF EXISTS `update_vehicle`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_vehicle` (IN `idIn` INT(11), IN `brandIn` VARCHAR(100), IN `license_plateIn` VARCHAR(20), IN `vehicle_typeIn` VARCHAR(100))   BEGIN
UPDATE vehicles
 SET license_plate = license_plateIn, vehicle_type = vehicle_typeIn,brand = brandIn
WHERE id = idIn AND is_deleted = false;
END$$

DROP PROCEDURE IF EXISTS `update_worker`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_worker` (IN `idIn` INT(11), IN `firstNameIn` VARCHAR(50), IN `lastNameIn` VARCHAR(50), IN `phoneIn` VARCHAR(20), IN `emailIn` VARCHAR(100), IN `workStartIn` TIME, IN `workEndIn` TIME)   UPDATE workers
SET first_name = firstNameIn,
    last_name = lastNameIn,
    phone = phoneIn,
    email = emailIn,
    work_start = workStartIn,
    work_end = workEndIn
WHERE id = idIn AND is_deleted = FALSE$$

DROP PROCEDURE IF EXISTS `update_worker_password`$$
CREATE DEFINER=`root`@`localhost` PROCEDURE `update_worker_password` (IN `idIn` INT(11), IN `passwordIn` VARCHAR(255))   UPDATE workers SET password = passwordIn WHERE id = idIn AND is_deleted = FALSE$$

DELIMITER ;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `admins`
--

DROP TABLE IF EXISTS `admins`;
CREATE TABLE `admins` (
  `id` int(11) NOT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  `deleted_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `appointments`
--

DROP TABLE IF EXISTS `appointments`;
CREATE TABLE `appointments` (
  `id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `vehicle_id` int(11) NOT NULL,
  `worker_id` int(11) NOT NULL,
  `appointment_datetime` datetime NOT NULL,
  `end_datetime` datetime NOT NULL,
  `status` enum('pending','confirmed','in_progress','completed','cancelled','no_show') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'confirmed',
  `cancelled_at` datetime DEFAULT NULL,
  `notes` text COLLATE utf8mb4_unicode_ci,
  `total_price` int(11) NOT NULL,
  `price_percent` int(11) NOT NULL DEFAULT '100',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `appointment_services`
--

DROP TABLE IF EXISTS `appointment_services`;
CREATE TABLE `appointment_services` (
  `id` int(11) NOT NULL,
  `appointment_id` int(11) NOT NULL,
  `service_id` int(11) NOT NULL,
  `price` int(11) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `appointment_slots`
--

DROP TABLE IF EXISTS `appointment_slots`;
CREATE TABLE `appointment_slots` (
  `appointment_id` int(11) NOT NULL,
  `worker_id` int(11) NOT NULL,
  `vehicle_id` int(11) NOT NULL,
  `slot_date` date NOT NULL,
  `slot_start` time NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `auth_tokens`
--

DROP TABLE IF EXISTS `auth_tokens`;
CREATE TABLE `auth_tokens` (
  `id` int(11) NOT NULL,
  `user_id` int(11) DEFAULT NULL,
  `admin_id` int(11) DEFAULT NULL,
  `worker_id` int(11) DEFAULT NULL,
  `type` enum('emailVerification','passwordReset','session') COLLATE utf8mb4_unicode_ci NOT NULL,
  `token_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime NOT NULL,
  `used_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `attempts` int(11) NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `closed_days`
--

DROP TABLE IF EXISTS `closed_days`;
CREATE TABLE `closed_days` (
  `closed_date` date NOT NULL,
  `reason` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `coupons`
--

DROP TABLE IF EXISTS `coupons`;
CREATE TABLE `coupons` (
  `id` int(11) NOT NULL,
  `code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `discount_type` enum('percent','flat') COLLATE utf8mb4_unicode_ci NOT NULL,
  `discount_value` int(11) NOT NULL,
  `loyalty_level` enum('bronze','silver','gold','platinum','diamond') COLLATE utf8mb4_unicode_ci NOT NULL,
  `valid_from` date DEFAULT NULL,
  `valid_until` date DEFAULT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `payments`
--

DROP TABLE IF EXISTS `payments`;
CREATE TABLE `payments` (
  `id` int(11) NOT NULL,
  `appointment_id` int(11) NOT NULL,
  `coupon_id` int(11) DEFAULT NULL,
  `amount` int(11) NOT NULL,
  `discount_amount` int(11) NOT NULL DEFAULT '0',
  `payment_method` enum('cash') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'cash',
  `payment_status` enum('unpaid','paid') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'unpaid',
  `payment_date` datetime DEFAULT NULL,
  `collected_by_worker_id` int(11) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `reviews`
--

DROP TABLE IF EXISTS `reviews`;
CREATE TABLE `reviews` (
  `id` int(11) NOT NULL,
  `appointment_id` int(11) NOT NULL,
  `rating` tinyint(4) NOT NULL,
  `comment` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `services`
--

DROP TABLE IF EXISTS `services`;
CREATE TABLE `services` (
  `id` int(11) NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `price` int(11) NOT NULL,
  `duration_minutes` int(11) NOT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `shop_hours`
--

DROP TABLE IF EXISTS `shop_hours`;
CREATE TABLE `shop_hours` (
  `id` tinyint(4) NOT NULL,
  `opening_time` time NOT NULL,
  `closing_time` time NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `users`
--

DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
  `id` int(11) NOT NULL,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email_verified` tinyint(1) NOT NULL DEFAULT '0',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `xp_points` int(11) NOT NULL DEFAULT '0',
  `loyalty_level` enum('BRONZE','SILVER','GOLD','PLATINUM','DIAMOND') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BRONZE',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  `deleted_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `vehicles`
--

DROP TABLE IF EXISTS `vehicles`;
CREATE TABLE `vehicles` (
  `id` int(11) NOT NULL,
  `user_id` int(11) NOT NULL,
  `brand` enum('alfa_romeo','audi','bmw','chevrolet','citroen','cupra','dacia','ducati','fiat','ford','harley_davidson','honda','hyundai','iveco','jaguar','jeep','kawasaki','kia','land_rover','lexus','man','mazda','mercedes_benz','mini','mitsubishi','nissan','opel','peugeot','porsche','renault','scania','seat','skoda','smart','subaru','suzuki','tesla','toyota','volkswagen','volvo','yamaha','other') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `license_plate` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `vehicle_type` enum('sedan','suv','truck','van','other') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  `deleted_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `active_license_plate` varchar(20) COLLATE utf8mb4_unicode_ci GENERATED ALWAYS AS (if((`is_deleted` = 0),`license_plate`,NULL)) STORED
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `workers`
--

DROP TABLE IF EXISTS `workers`;
CREATE TABLE `workers` (
  `id` int(11) NOT NULL,
  `first_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `last_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `work_start` time NOT NULL DEFAULT '09:00:00',
  `work_end` time NOT NULL DEFAULT '16:00:00',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0',
  `deleted_at` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `worker_time_off`
--

DROP TABLE IF EXISTS `worker_time_off`;
CREATE TABLE `worker_time_off` (
  `id` int(11) NOT NULL,
  `worker_id` int(11) NOT NULL,
  `start_date` date NOT NULL,
  `end_date` date DEFAULT NULL,
  `reason` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tábla szerkezet ehhez a táblához `xp_transactions`
--

DROP TABLE IF EXISTS `xp_transactions`;
CREATE TABLE `xp_transactions` (
  `id` int(11) NOT NULL,
  `appointment_id` int(11) NOT NULL,
  `xp_earned` int(11) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Indexek a kiírt táblákhoz
--

--
-- A tábla indexei `admins`
--
ALTER TABLE `admins`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `adminmail` (`email`) USING BTREE,
  ADD UNIQUE KEY `adminphone` (`phone`) USING BTREE;

--
-- A tábla indexei `appointments`
--
ALTER TABLE `appointments`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `unique key` (`id`,`worker_id`,`vehicle_id`),
  ADD KEY `idx_appointments_date_status` (`appointment_datetime`,`status`),
  ADD KEY `idx_appointments_user` (`user_id`),
  ADD KEY `idx_appointments_vehicle` (`vehicle_id`),
  ADD KEY `idx_appointments_worker_date` (`worker_id`,`appointment_datetime`),
  ADD KEY `fk_appointments_vehicle_owner` (`vehicle_id`,`user_id`);

--
-- A tábla indexei `appointment_services`
--
ALTER TABLE `appointment_services`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_appt_services` (`appointment_id`,`service_id`),
  ADD KEY `idx_appt_services_service` (`service_id`);

--
-- A tábla indexei `appointment_slots`
--
ALTER TABLE `appointment_slots`
  ADD PRIMARY KEY (`appointment_id`,`slot_date`,`slot_start`),
  ADD UNIQUE KEY `uq_slots_worker` (`worker_id`,`slot_date`,`slot_start`),
  ADD UNIQUE KEY `uq_slots_vehicle` (`vehicle_id`,`slot_date`,`slot_start`),
  ADD KEY `fk_slots_appointment` (`appointment_id`,`worker_id`,`vehicle_id`);

--
-- A tábla indexei `auth_tokens`
--
ALTER TABLE `auth_tokens`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_user_tokens_hash` (`token_hash`),
  ADD KEY `idx_user_tokens_user_type` (`user_id`,`type`),
  ADD KEY `idx_user_tokens_admin_type` (`admin_id`,`type`),
  ADD KEY `idx_user_tokens_worker_type` (`worker_id`,`type`);

--
-- A tábla indexei `closed_days`
--
ALTER TABLE `closed_days`
  ADD PRIMARY KEY (`closed_date`);

--
-- A tábla indexei `coupons`
--
ALTER TABLE `coupons`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_coupons_code` (`code`);

--
-- A tábla indexei `payments`
--
ALTER TABLE `payments`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_payments_appointment` (`appointment_id`),
  ADD KEY `idx_payments_coupon` (`coupon_id`),
  ADD KEY `idx_payments_worker` (`collected_by_worker_id`);

--
-- A tábla indexei `reviews`
--
ALTER TABLE `reviews`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_reviews_appointment` (`appointment_id`);

--
-- A tábla indexei `services`
--
ALTER TABLE `services`
  ADD PRIMARY KEY (`id`);

--
-- A tábla indexei `shop_hours`
--
ALTER TABLE `shop_hours`
  ADD PRIMARY KEY (`id`);

--
-- A tábla indexei `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_users_email` (`email`),
  ADD UNIQUE KEY `uq_users_phone` (`phone`);

--
-- A tábla indexei `vehicles`
--
ALTER TABLE `vehicles`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_vehicles_id_user` (`id`,`user_id`),
  ADD UNIQUE KEY `uq_vehicles_active_plate` (`active_license_plate`),
  ADD KEY `idx_vehicles_user` (`user_id`);

--
-- A tábla indexei `workers`
--
ALTER TABLE `workers`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_workers_phone` (`phone`),
  ADD UNIQUE KEY `uq_workers_email` (`email`);

--
-- A tábla indexei `worker_time_off`
--
ALTER TABLE `worker_time_off`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_time_off_worker_dates` (`worker_id`,`start_date`,`end_date`);

--
-- A tábla indexei `xp_transactions`
--
ALTER TABLE `xp_transactions`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_xp_appointment` (`appointment_id`);

--
-- A kiírt táblák AUTO_INCREMENT értéke
--

--
-- AUTO_INCREMENT a táblához `admins`
--
ALTER TABLE `admins`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `appointments`
--
ALTER TABLE `appointments`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `appointment_services`
--
ALTER TABLE `appointment_services`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `auth_tokens`
--
ALTER TABLE `auth_tokens`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `coupons`
--
ALTER TABLE `coupons`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `payments`
--
ALTER TABLE `payments`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `reviews`
--
ALTER TABLE `reviews`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `services`
--
ALTER TABLE `services`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `users`
--
ALTER TABLE `users`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `vehicles`
--
ALTER TABLE `vehicles`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `workers`
--
ALTER TABLE `workers`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `worker_time_off`
--
ALTER TABLE `worker_time_off`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT a táblához `xp_transactions`
--
ALTER TABLE `xp_transactions`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Megkötések a kiírt táblákhoz
--

--
-- Megkötések a táblához `appointments`
--
ALTER TABLE `appointments`
  ADD CONSTRAINT `fk_appointments_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `fk_appointments_vehicle` FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles` (`id`),
  ADD CONSTRAINT `fk_appointments_vehicle_owner` FOREIGN KEY (`vehicle_id`,`user_id`) REFERENCES `vehicles` (`id`, `user_id`),
  ADD CONSTRAINT `fk_appointments_worker` FOREIGN KEY (`worker_id`) REFERENCES `workers` (`id`);

--
-- Megkötések a táblához `appointment_services`
--
ALTER TABLE `appointment_services`
  ADD CONSTRAINT `fk_appt_services_appointment` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`),
  ADD CONSTRAINT `fk_appt_services_service` FOREIGN KEY (`service_id`) REFERENCES `services` (`id`);

--
-- Megkötések a táblához `appointment_slots`
--
ALTER TABLE `appointment_slots`
  ADD CONSTRAINT `fk_slots_appointment` FOREIGN KEY (`appointment_id`,`worker_id`,`vehicle_id`) REFERENCES `appointments` (`id`, `worker_id`, `vehicle_id`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_slots_vehicle` FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles` (`id`),
  ADD CONSTRAINT `fk_slots_worker` FOREIGN KEY (`worker_id`) REFERENCES `workers` (`id`);

--
-- Megkötések a táblához `auth_tokens`
--
ALTER TABLE `auth_tokens`
  ADD CONSTRAINT `fk_user_tokens_admin` FOREIGN KEY (`admin_id`) REFERENCES `admins` (`id`),
  ADD CONSTRAINT `fk_user_tokens_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  ADD CONSTRAINT `fk_user_tokens_worker` FOREIGN KEY (`worker_id`) REFERENCES `workers` (`id`);

--
-- Megkötések a táblához `payments`
--
ALTER TABLE `payments`
  ADD CONSTRAINT `fk_payments_appointment` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`),
  ADD CONSTRAINT `fk_payments_coupon` FOREIGN KEY (`coupon_id`) REFERENCES `coupons` (`id`),
  ADD CONSTRAINT `fk_payments_worker` FOREIGN KEY (`collected_by_worker_id`) REFERENCES `workers` (`id`);

--
-- Megkötések a táblához `reviews`
--
ALTER TABLE `reviews`
  ADD CONSTRAINT `fk_reviews_appointment` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`);

--
-- Megkötések a táblához `vehicles`
--
ALTER TABLE `vehicles`
  ADD CONSTRAINT `fk_vehicles_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;

--
-- Megkötések a táblához `worker_time_off`
--
ALTER TABLE `worker_time_off`
  ADD CONSTRAINT `fk_time_off_worker` FOREIGN KEY (`worker_id`) REFERENCES `workers` (`id`);

--
-- Megkötések a táblához `xp_transactions`
--
ALTER TABLE `xp_transactions`
  ADD CONSTRAINT `fk_xp_appointment` FOREIGN KEY (`appointment_id`) REFERENCES `appointments` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
