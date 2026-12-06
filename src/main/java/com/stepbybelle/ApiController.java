package com.stepbybelle;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** All JSON endpoints used by the website (same API for admin and customer pages). */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder enc = new BCryptPasswordEncoder();

    public ApiController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private ResponseEntity<Map<String, Object>> err(HttpStatus status, String msg) {
        return ResponseEntity.status(status).body(Map.of("error", msg));
    }

    private Map<String, Object> ok(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private String str(Map<String, ?> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : v.toString().trim();
    }

    /** Email and phone are required. Returns an error response, or null if both are fine. */
    private ResponseEntity<Map<String, Object>> checkContact(String email, String phone) {
        if (email.isEmpty() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            return err(HttpStatus.BAD_REQUEST, "A valid email is required.");
        if (!phone.matches("09\\d{9}"))
            return err(HttpStatus.BAD_REQUEST, "Phone number is required: 11 digits starting with 09.");
        return null;
    }

    private Map<String, Object> currentUser(HttpSession session) {
        Object uid = session.getAttribute("uid");
        if (uid == null) return null;
        List<Map<String, Object>> l = jdbc.queryForList(
                "SELECT id, username, role, full_name, email, phone, profile_image FROM users WHERE id = ?", uid);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Returns an error response if not allowed, or null if the user may continue. */
    private ResponseEntity<Map<String, Object>> guard(HttpSession session, boolean adminOnly) {
        Map<String, Object> u = currentUser(session);
        if (u == null) return err(HttpStatus.UNAUTHORIZED, "Please log in first.");
        if (adminOnly && !"admin".equals(u.get("role")))
            return err(HttpStatus.FORBIDDEN, "You do not have permission to do that.");
        return null;
    }

    private long insert(String sql, Object... args) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        }, kh);
        return kh.getKey().longValue();
    }

    private static String rentalCode(Object id) {
        return "R" + (5000 + ((Number) id).intValue());
    }

    private static final String RENTAL_SQL =
            "SELECT r.id, r.user_id, r.boot_id, r.rental_date, r.return_date, r.total, r.status, r.returned_at, "
                    + "u.full_name AS customer, b.name AS boot, b.size AS boot_size "
                    + "FROM rentals r JOIN users u ON u.id = r.user_id JOIN boots b ON b.id = r.boot_id ";

    private List<Map<String, Object>> withCodes(List<Map<String, Object>> list) {
        for (Map<String, Object> r : list) r.put("code", rentalCode(r.get("id")));
        return list;
    }

    private static LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // auth
    // ------------------------------------------------------------------
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String username = str(body, "username");
        String password = body.get("password") == null ? "" : body.get("password").toString();
        List<Map<String, Object>> l = jdbc.queryForList("SELECT * FROM users WHERE username = ?", username);
        if (l.isEmpty() || !enc.matches(password, (String) l.get(0).get("password_hash")))
            return err(HttpStatus.UNAUTHORIZED, "Wrong username or password.");
        Map<String, Object> u = l.get(0);

        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = request.getSession(true);
        session.setAttribute("uid", ((Number) u.get("id")).longValue());
        boolean remember = Boolean.TRUE.equals(body.get("remember"));
        session.setMaxInactiveInterval(remember ? 60 * 60 * 24 * 30 : 60 * 60 * 2);

        String role = (String) u.get("role");
        return ResponseEntity.ok(ok("role", role, "redirect", "admin".equals(role) ? "/admin.html" : "/customer.html"));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String username = str(body, "username");
        String password = body.get("password") == null ? "" : body.get("password").toString();
        String fullName = str(body, "full_name");
        if (!username.matches("[A-Za-z0-9._]{3,50}"))
            return err(HttpStatus.BAD_REQUEST, "Username must be at least 3 characters (letters, numbers, . or _).");
        if (password.length() < 6) return err(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters.");
        if (fullName.isEmpty()) return err(HttpStatus.BAD_REQUEST, "Full name is required.");
        var badContact = checkContact(str(body, "email"), str(body, "phone"));
        if (badContact != null) return badContact;        
        Integer taken = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        if (taken != null && taken > 0) return err(HttpStatus.CONFLICT, "That username is already taken.");

        long id = insert("INSERT INTO users (username, password_hash, role, full_name, email, phone) VALUES (?,?,?,?,?,?)",
                username, enc.encode(password), "customer", fullName, str(body, "email"), str(body, "phone"));

        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate();
        request.getSession(true).setAttribute("uid", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(ok("role", "customer", "redirect", "/customer.html"));
    }

    /** A logged-in user (customer or admin) uploads their own profile photo. Any readable picture works. */
    @PostMapping("/me/photo")
    public ResponseEntity<?> uploadPhoto(HttpSession session,
                                         @RequestParam(value = "image", required = false) MultipartFile image) {
        var bad = guard(session, false);
        if (bad != null) return bad;
        try {
            String data = saveImage(image);
            if (data == null) return err(HttpStatus.BAD_REQUEST, "Please choose an image.");
            jdbc.update("UPDATE users SET profile_image = ? WHERE id = ?", data, session.getAttribute("uid"));
            return ResponseEntity.ok(ok("profile_image", data));
        } catch (IllegalArgumentException e) {
            return err(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            return err(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image.");
        }
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();
        return ok("ok", true);
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        Map<String, Object> u = currentUser(session);
        if (u == null) return err(HttpStatus.UNAUTHORIZED, "Please log in first.");
        return ResponseEntity.ok(u);
    }

    // ------------------------------------------------------------------
    // dashboard
    // ------------------------------------------------------------------
    @GetMapping("/stats")
    public ResponseEntity<?> stats(HttpSession session) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total_boots", jdbc.queryForObject("SELECT COUNT(*) FROM boots", Integer.class));
        m.put("available", jdbc.queryForObject("SELECT COUNT(*) FROM boots WHERE status='Available'", Integer.class));
        m.put("rented", jdbc.queryForObject("SELECT COUNT(*) FROM boots WHERE status='Rented'", Integer.class));
        m.put("customers", jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='customer'", Integer.class));
        m.put("revenue", jdbc.queryForObject("SELECT COALESCE(SUM(total),0) FROM rentals", BigDecimal.class));
        m.put("recent", withCodes(jdbc.queryForList(RENTAL_SQL + "ORDER BY r.id DESC LIMIT 5")));
        return ResponseEntity.ok(m);
    }

    /** Lets the admin see that the website is really connected to the MySQL database. */
    @GetMapping("/health")
    public ResponseEntity<?> health(HttpSession session) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("connected", true);
            m.put("database", jdbc.queryForObject("SELECT DATABASE()", String.class));
            m.put("version", jdbc.queryForObject("SELECT VERSION()", String.class));
            m.put("users", jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
            m.put("boots", jdbc.queryForObject("SELECT COUNT(*) FROM boots", Integer.class));
            m.put("rentals", jdbc.queryForObject("SELECT COUNT(*) FROM rentals", Integer.class));
            return ResponseEntity.ok(m);
        } catch (Exception e) {
            return err(HttpStatus.SERVICE_UNAVAILABLE, "Cannot reach the database.");
        }
    }

    // ------------------------------------------------------------------
    // boots
    // ------------------------------------------------------------------
    @GetMapping("/boots")
    public ResponseEntity<?> boots(HttpSession session,
                                   @RequestParam(defaultValue = "") String q,
                                   @RequestParam(defaultValue = "") String status,
                                   @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(name = "per_page", defaultValue = "5") int perPage) {
        var bad = guard(session, false);
        if (bad != null) return bad;
        page = Math.max(page, 1);
        perPage = Math.min(Math.max(perPage, 1), 50);

        StringBuilder where = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (!q.isBlank()) {
            where.append(" WHERE (name LIKE ? OR size LIKE ? OR description LIKE ?)");
            String like = "%" + q.trim() + "%";
            args.add(like); args.add(like); args.add(like);
        }
        if (status.equals("Available") || status.equals("Rented")) {
            where.append(where.length() == 0 ? " WHERE " : " AND ").append("status = ?");
            args.add(status);
        }
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM boots" + where, Integer.class, args.toArray());
        int t = total == null ? 0 : total;

        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(perPage);
        pageArgs.add((page - 1) * perPage);
        List<Map<String, Object>> items = jdbc.queryForList(
                "SELECT * FROM boots" + where + " ORDER BY id LIMIT ? OFFSET ?", pageArgs.toArray());
        for (Map<String, Object> b : items) b.put("code", "B" + (1000 + ((Number) b.get("id")).intValue()));

        return ResponseEntity.ok(ok("items", items, "total", t, "page", page,
                "pages", Math.max((t + perPage - 1) / perPage, 1)));
    }

    /** Resizes an uploaded boot photo and returns it as text so it is saved in the database. */
    private String saveImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        BufferedImage src = ImageIO.read(file.getInputStream());
        if (src == null) throw new IllegalArgumentException("Please choose a JPG or PNG image.");
        double scale = Math.min(1.0, 600.0 / Math.max(src.getWidth(), src.getHeight()));
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        boolean alpha = src.getColorModel().hasAlpha();
        BufferedImage out = new BufferedImage(w, h, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (!alpha) { g.setColor(Color.WHITE); g.fillRect(0, 0, w, h); }
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(out, alpha ? "png" : "jpg", bos);
        return "data:image/" + (alpha ? "png" : "jpeg") + ";base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
    }

    private BigDecimal parsePrice(String s) {
        try {
            BigDecimal p = new BigDecimal(s);
            return p.signum() < 0 ? null : p;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    @PostMapping("/boots")
    public ResponseEntity<?> addBoot(HttpSession session,
                                     @RequestParam Map<String, String> form,
                                     @RequestParam(value = "image", required = false) MultipartFile image) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        String name = str(form, "name"), size = str(form, "size");
        BigDecimal price = parsePrice(form.get("price_per_day"));
        if (name.isEmpty() || size.isEmpty() || price == null)
            return err(HttpStatus.BAD_REQUEST, "Name, size and a valid price per day are required.");
        try {
            String img = saveImage(image);
            long id = insert("INSERT INTO boots (name, size, price_per_day, description, image) VALUES (?,?,?,?,?)",
                    name, size, price, str(form, "description"), img);
            return ResponseEntity.status(HttpStatus.CREATED).body(ok("id", id));
        } catch (IllegalArgumentException e) {
            return err(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            return err(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image.");
        }
    }

    @PostMapping("/boots/{id}")
    public ResponseEntity<?> updateBoot(HttpSession session, @PathVariable int id,
                                        @RequestParam Map<String, String> form,
                                        @RequestParam(value = "image", required = false) MultipartFile image) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        List<Map<String, Object>> old = jdbc.queryForList("SELECT * FROM boots WHERE id = ?", id);
        if (old.isEmpty()) return err(HttpStatus.NOT_FOUND, "Boot not found.");
        String name = str(form, "name"), size = str(form, "size");
        BigDecimal price = parsePrice(form.get("price_per_day"));
        if (name.isEmpty() || size.isEmpty() || price == null)
            return err(HttpStatus.BAD_REQUEST, "Name, size and a valid price per day are required.");
        try {
            String img = saveImage(image);
            if (img == null) img = (String) old.get(0).get("image");
            jdbc.update("UPDATE boots SET name=?, size=?, price_per_day=?, description=?, image=? WHERE id=?",
                    name, size, price, str(form, "description"), img, id);
            return ResponseEntity.ok(ok("ok", true));
        } catch (IllegalArgumentException e) {
            return err(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            return err(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image.");
        }
    }

    @DeleteMapping("/boots/{id}")
    public ResponseEntity<?> deleteBoot(HttpSession session, @PathVariable int id) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        List<Map<String, Object>> l = jdbc.queryForList("SELECT status FROM boots WHERE id = ?", id);
        if (l.isEmpty()) return err(HttpStatus.NOT_FOUND, "Boot not found.");
        if ("Rented".equals(l.get(0).get("status")))
            return err(HttpStatus.CONFLICT, "This boot is currently rented and cannot be deleted.");
        jdbc.update("DELETE FROM boots WHERE id = ?", id);
        return ResponseEntity.ok(ok("ok", true));
    }

    // ------------------------------------------------------------------
    // customers (admin only)
    // ------------------------------------------------------------------
    @GetMapping("/customers")
    public ResponseEntity<?> customers(HttpSession session, @RequestParam(defaultValue = "") String q) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        String sql = "SELECT u.id, u.username, u.full_name, u.email, u.phone, u.created_at, "
                + "(SELECT COUNT(*) FROM rentals r WHERE r.user_id = u.id) AS rental_count "
                + "FROM users u WHERE u.role = 'customer'";
        List<Object> args = new ArrayList<>();
        if (!q.isBlank()) {
            sql += " AND (u.full_name LIKE ? OR u.username LIKE ? OR u.email LIKE ?)";
            String like = "%" + q.trim() + "%";
            args.add(like); args.add(like); args.add(like);
        }
        return ResponseEntity.ok(ok("items", jdbc.queryForList(sql + " ORDER BY u.id", args.toArray())));
    }

    @PostMapping("/customers")
    public ResponseEntity<?> addCustomer(HttpSession session, @RequestBody Map<String, Object> body) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        String username = str(body, "username"), fullName = str(body, "full_name");
        String password = body.get("password") == null ? "" : body.get("password").toString();
        if (username.length() < 3 || fullName.isEmpty() || password.length() < 6)
            return err(HttpStatus.BAD_REQUEST, "Username (3+), full name and password (6+) are required.");
        var badContact = checkContact(str(body, "email"), str(body, "phone"));
        if (badContact != null) return badContact;
        Integer taken = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        if (taken != null && taken > 0) return err(HttpStatus.CONFLICT, "That username is already taken.");
        long id = insert("INSERT INTO users (username, password_hash, role, full_name, email, phone) VALUES (?,?,?,?,?,?)",
                username, enc.encode(password), "customer", fullName, str(body, "email"), str(body, "phone"));
        return ResponseEntity.status(HttpStatus.CREATED).body(ok("id", id));
    }

    @PutMapping("/customers/{id}")
    public ResponseEntity<?> updateCustomer(HttpSession session, @PathVariable int id, @RequestBody Map<String, Object> body) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ? AND role = 'customer'", Integer.class, id);
        if (exists == null || exists == 0) return err(HttpStatus.NOT_FOUND, "Customer not found.");
        String fullName = str(body, "full_name");
        if (fullName.isEmpty()) return err(HttpStatus.BAD_REQUEST, "Full name is required.");
        var badContact = checkContact(str(body, "email"), str(body, "phone"));
        if (badContact != null) return badContact;
        String password = body.get("password") == null ? "" : body.get("password").toString();
        if (!password.isEmpty() && password.length() < 6)
            return err(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters.");
        jdbc.update("UPDATE users SET full_name=?, email=?, phone=? WHERE id=?",
                fullName, str(body, "email"), str(body, "phone"), id);
        if (!password.isEmpty())
            jdbc.update("UPDATE users SET password_hash=? WHERE id=?", enc.encode(password), id);
        return ResponseEntity.ok(ok("ok", true));
    }

    @DeleteMapping("/customers/{id}")
    public ResponseEntity<?> deleteCustomer(HttpSession session, @PathVariable int id) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        Integer active = jdbc.queryForObject(
                "SELECT COUNT(*) FROM rentals WHERE user_id = ? AND status = 'Rented'", Integer.class, id);
        if (active != null && active > 0)
            return err(HttpStatus.CONFLICT, "This customer still has an active rental.");
        int n = jdbc.update("DELETE FROM users WHERE id = ? AND role = 'customer'", id);
        if (n == 0) return err(HttpStatus.NOT_FOUND, "Customer not found.");
        return ResponseEntity.ok(ok("ok", true));
    }

    // ------------------------------------------------------------------
    // rentals & returns
    // ------------------------------------------------------------------
    @GetMapping("/rentals")
    public ResponseEntity<?> rentals(HttpSession session, @RequestParam(defaultValue = "") String status) {
        var bad = guard(session, false);
        if (bad != null) return bad;
        Map<String, Object> user = currentUser(session);
        StringBuilder sql = new StringBuilder(RENTAL_SQL);
        List<Object> args = new ArrayList<>();
        List<String> where = new ArrayList<>();
        if ("customer".equals(user.get("role"))) {   // customers only see their own rentals
            where.add("r.user_id = ?");
            args.add(user.get("id"));
        }
        if (status.equals("Rented") || status.equals("Returned")) {
            where.add("r.status = ?");
            args.add(status);
        }
        if (!where.isEmpty()) sql.append("WHERE ").append(String.join(" AND ", where)).append(" ");
        sql.append("ORDER BY r.id DESC");
        return ResponseEntity.ok(ok("items", withCodes(jdbc.queryForList(sql.toString(), args.toArray()))));
    }

    @PostMapping("/rentals")
    @Transactional
    public ResponseEntity<?> createRental(HttpSession session, @RequestBody Map<String, Object> body) {
        var bad = guard(session, false);
        if (bad != null) return bad;
        Map<String, Object> user = currentUser(session);
        boolean isCustomer = "customer".equals(user.get("role"));

        // customers can only rent for themselves; admin chooses the customer
        Object userId = isCustomer ? user.get("id") : body.get("user_id");
        LocalDate start = parseDate(str(body, "rental_date"));
        LocalDate end = parseDate(str(body, "return_date"));
        if (userId == null || str(body, "boot_id").isEmpty() || start == null || end == null)
            return err(HttpStatus.BAD_REQUEST, "Customer, boot, rental date and return date are required.");
        if (end.isBefore(start))
            return err(HttpStatus.BAD_REQUEST, "Return date cannot be earlier than the rental date.");
        if (isCustomer && start.isBefore(LocalDate.now()))
            return err(HttpStatus.BAD_REQUEST, "Rental date cannot be in the past.");

        int bootId;
        int uid;
        try {
            bootId = Integer.parseInt(str(body, "boot_id"));
            uid = Integer.parseInt(userId.toString());
        } catch (NumberFormatException e) {
            return err(HttpStatus.BAD_REQUEST, "Invalid customer or boot.");
        }
        Integer custOk = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ? AND role = 'customer'", Integer.class, uid);
        List<Map<String, Object>> boot = jdbc.queryForList("SELECT * FROM boots WHERE id = ?", bootId);
        if (custOk == null || custOk == 0 || boot.isEmpty())
            return err(HttpStatus.NOT_FOUND, "Customer or boot not found.");

        // atomic: only succeeds if the boot is still Available (prevents double booking)
        int changed = jdbc.update("UPDATE boots SET status='Rented' WHERE id = ? AND status = 'Available'", bootId);
        if (changed == 0) return err(HttpStatus.CONFLICT, "Sorry, this boot is not available right now.");

        long days = ChronoUnit.DAYS.between(start, end) + 1;
        BigDecimal total = ((BigDecimal) boot.get(0).get("price_per_day")).multiply(BigDecimal.valueOf(days));
        long id = insert("INSERT INTO rentals (user_id, boot_id, rental_date, return_date, total) VALUES (?,?,?,?,?)",
                uid, bootId, start, end, total);
        return ResponseEntity.status(HttpStatus.CREATED).body(ok("id", id, "code", rentalCode(id), "total", total));
    }

    @PostMapping("/rentals/{id}/return")
    @Transactional
    public ResponseEntity<?> returnRental(HttpSession session, @PathVariable int id) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        List<Map<String, Object>> l = jdbc.queryForList("SELECT * FROM rentals WHERE id = ?", id);
        if (l.isEmpty()) return err(HttpStatus.NOT_FOUND, "Rental not found.");
        if ("Returned".equals(l.get(0).get("status"))) return err(HttpStatus.CONFLICT, "Already returned.");
        jdbc.update("UPDATE rentals SET status='Returned', returned_at=NOW() WHERE id = ?", id);
        jdbc.update("UPDATE boots SET status='Available' WHERE id = ?", l.get(0).get("boot_id"));
        return ResponseEntity.ok(ok("ok", true));
    }

    @DeleteMapping("/rentals/{id}")
    @Transactional
    public ResponseEntity<?> deleteRental(HttpSession session, @PathVariable int id) {
        var bad = guard(session, true);
        if (bad != null) return bad;
        List<Map<String, Object>> l = jdbc.queryForList("SELECT * FROM rentals WHERE id = ?", id);
        if (l.isEmpty()) return err(HttpStatus.NOT_FOUND, "Rental not found.");
        if ("Rented".equals(l.get(0).get("status")))
            jdbc.update("UPDATE boots SET status='Available' WHERE id = ?", l.get(0).get("boot_id"));
        jdbc.update("DELETE FROM rentals WHERE id = ?", id);
        return ResponseEntity.ok(ok("ok", true));
    }
}
