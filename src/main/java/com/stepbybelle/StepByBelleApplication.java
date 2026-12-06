package com.stepbybelle;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class StepByBelleApplication {

    public static void main(String[] args) {
        SpringApplication.run(StepByBelleApplication.class, args);
    }

    /** Inserts sample data the first time the app runs (only if the users table is empty). */
    @Bean
    CommandLineRunner seed(JdbcTemplate jdbc) {
        return args -> {
            // Upgrade an existing database: profile photo column, and email/phone are now required
            try {
                Integer col = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'profile_image'", Integer.class);
                if (col != null && col == 0) jdbc.execute("ALTER TABLE users ADD COLUMN profile_image VARCHAR(255) NULL");
                jdbc.update("UPDATE users SET email = '' WHERE email IS NULL");
                jdbc.update("UPDATE users SET phone = '' WHERE phone IS NULL");
                jdbc.execute("ALTER TABLE users MODIFY email VARCHAR(100) NOT NULL");
                jdbc.execute("ALTER TABLE users MODIFY phone VARCHAR(30) NOT NULL");
                jdbc.execute("ALTER TABLE users MODIFY profile_image MEDIUMTEXT NULL");
                jdbc.update("UPDATE users SET profile_image = NULL WHERE profile_image LIKE '/uploads/%'");
                jdbc.execute("ALTER TABLE boots MODIFY image MEDIUMTEXT NULL");
            } catch (Exception e) {
                System.out.println("Database upgrade skipped: " + e.getMessage());
            }

            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            if (count != null && count > 0) return;

            BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
            String adminPw = enc.encode("admin123");
            String custPw = enc.encode("customer123");
            String ins = "INSERT INTO users (username, password_hash, role, full_name, email, phone) VALUES (?,?,?,?,?,?)";
            jdbc.update(ins, "admin", adminPw, "admin", "Administrator", "admin@stepbybelle.com", "09170000000");
            jdbc.update(ins, "nikki", custPw, "customer", "Nikki Cruz", "nikki@example.com", "09171111111");
            jdbc.update(ins, "ann", custPw, "customer", "Ann Drex", "ann@example.com", "09172222222");
            jdbc.update(ins, "nicole", custPw, "customer", "Nicole Lee", "nicole@example.com", "09173333333");
            jdbc.update(ins, "mia", custPw, "customer", "Mia Santos", "mia@example.com", "09174444444");
            jdbc.update(ins, "kate", custPw, "customer", "Kate Reyes", "kate@example.com", "09175555555");

            String b = "INSERT INTO boots (name, size, price_per_day, status, description) VALUES (?,?,?,?,?)";
            jdbc.update(b, "Rodeo Boots", "37-38", 300, "Rented", "Classic brown rodeo boots with western stitching.");
            jdbc.update(b, "Mocha Boots", "40-41", 300, "Rented", "Mocha tan cowboy boots, mid-calf.");
            jdbc.update(b, "Golden Boots", "35-36", 300, "Available", "Gold-toned statement boots for events.");
            jdbc.update(b, "Belle Blue Floral", "36-37", 350, "Available", "Blue floral boots with ribbon detail.");
            jdbc.update(b, "Desert Rose", "38-39", 300, "Available", "Dusty pink suede boots.");
            jdbc.update(b, "Midnight Rider", "39-40", 320, "Available", "Black leather boots with silver accents.");
            jdbc.update(b, "Cinnamon Stitch", "37-38", 300, "Available", "Brown boots with cream stitching.");
            jdbc.update(b, "Pearl Western", "36-37", 350, "Available", "White western boots, perfect for photoshoots.");
            jdbc.update(b, "Sunset Ranger", "41-42", 320, "Available", "Burnt orange tall boots.");
            jdbc.update(b, "Lavender Lasso", "35-36", 350, "Available", "Lavender boots for themed parties.");
            jdbc.update(b, "Prairie Tan", "38-39", 280, "Available", "Everyday tan boots, easy to style.");
            jdbc.update(b, "Cherry Cowgirl", "37-38", 330, "Available", "Cherry red boots with star details.");

            String r = "INSERT INTO rentals (user_id, boot_id, rental_date, return_date, total, status, returned_at) VALUES (?,?,?,?,?,?,?)";
            jdbc.update(r, 2, 1, "2026-09-16", "2026-09-18", 600, "Rented", null);
            jdbc.update(r, 3, 2, "2026-09-22", "2026-09-23", 300, "Rented", null);
            jdbc.update(r, 4, 3, "2026-09-29", "2026-09-30", 300, "Returned", "2026-09-30 10:00:00");
        };
    }
}
