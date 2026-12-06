-- StepByBelle Boots Rental - MySQL schema

CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('admin','customer') NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100) NOT NULL,
    phone         VARCHAR(30)  NOT NULL,
    profile_image MEDIUMTEXT,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS boots (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    size          VARCHAR(20)  NOT NULL,
    price_per_day DECIMAL(10,2) NOT NULL,
    status        ENUM('Available','Rented') NOT NULL DEFAULT 'Available',
    image         MEDIUMTEXT,
    description   VARCHAR(500),
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rentals (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT NOT NULL,
    boot_id       INT NOT NULL,
    rental_date   DATE NOT NULL,
    return_date   DATE NOT NULL,
    total         DECIMAL(10,2) NOT NULL DEFAULT 0,
    status        ENUM('Rented','Returned') NOT NULL DEFAULT 'Rented',
    returned_at   DATETIME NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rental_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_rental_boot FOREIGN KEY (boot_id) REFERENCES boots(id) ON DELETE CASCADE
);
