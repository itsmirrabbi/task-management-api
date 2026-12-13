-- Fill missing timestamps without deleting existing tasks.
-- These values represent the migration time, not historical dates.
UPDATE task
SET
    created_at = COALESCE(created_at, CURRENT_TIMESTAMP(6)),
    updated_at = COALESCE(updated_at, CURRENT_TIMESTAMP(6))
WHERE created_at IS NULL
   OR updated_at IS NULL;


-- Apply task table constraints.
ALTER TABLE task
    MODIFY COLUMN title VARCHAR(100) NOT NULL,
    MODIFY COLUMN description VARCHAR(1000) DEFAULT NULL,
    MODIFY COLUMN completed BIT(1) NOT NULL,
    MODIFY COLUMN created_at DATETIME(6) NOT NULL,
    MODIFY COLUMN updated_at DATETIME(6) NOT NULL;


-- Apply user table constraints.
ALTER TABLE `user`
    MODIFY COLUMN username VARCHAR(50) NOT NULL,
    MODIFY COLUMN password VARCHAR(255) NOT NULL,
    ADD CONSTRAINT uk_user_username UNIQUE (username);
