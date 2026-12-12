CREATE TABLE `user` (
                        `id` BIGINT NOT NULL AUTO_INCREMENT,
                        `password` VARCHAR(255) DEFAULT NULL,
                        `username` VARCHAR(255) DEFAULT NULL,
                        PRIMARY KEY (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


CREATE TABLE `task` (
                        `id` BIGINT NOT NULL AUTO_INCREMENT,
                        `completed` BIT(1) NOT NULL,
                        `created_at` DATETIME(6) DEFAULT NULL,
                        `description` VARCHAR(255) DEFAULT NULL,
                        `title` VARCHAR(255) DEFAULT NULL,
                        `updated_at` DATETIME(6) DEFAULT NULL,
                        `user_id` BIGINT NOT NULL,
                        PRIMARY KEY (`id`),
                        KEY `FK2hsytmxysatfvt0p1992cw449` (`user_id`),
                        CONSTRAINT `FK2hsytmxysatfvt0p1992cw449`
                            FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
