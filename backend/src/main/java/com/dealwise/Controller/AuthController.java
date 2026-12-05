package com.dealwise.controller;

import com.dealwise.dao.UserDao;
import com.dealwise.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserDao users;
    private final JwtService tokens;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    public AuthController(UserDao users, JwtService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    @PostMapping("/signup")
    public ResponseEntity<Map<String, Object>> signup(@RequestBody Map<String, String> body) throws SQLException {
        String username = body.getOrDefault("username", "");
        String email = normalizeEmail(body.get("email"));
        String password = body.get("password");
        if (!validProfile(username, email) || password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return error(HttpStatus.BAD_REQUEST, "Enter a name, valid email and a password of 8 to 72 bytes.");
        }
        try {
            users.createUser(username.trim(), email, passwords.encode(password));
        } catch (SQLIntegrityConstraintViolationException duplicate) {
            return error(HttpStatus.CONFLICT, "That email is already in use.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("success", true));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) throws SQLException {
        String password = body.get("password");
        var account = users.findByEmail(normalizeEmail(body.get("email")));
        if (account == null || password == null || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwords.matches(password, account.passwordHash())) {
            return error(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        return ResponseEntity.ok(Map.of(
                "success", true, "token", tokens.issue(account.id()), "username", account.username()));
    }

    static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    static boolean validProfile(String username, String email) {
        return username != null && !username.isBlank() && username.trim().length() <= 100
                && email.length() <= 254 && email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    }

    static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("success", false, "message", message));
    }
}
