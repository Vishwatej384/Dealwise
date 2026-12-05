package com.dealwise.controller;

import com.dealwise.dao.UserDao;
import com.dealwise.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {
    private final UserDao users;
    private final JwtService tokens;

    public ProfileController(UserDao users, JwtService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization) throws SQLException {
        var account = users.findById(tokens.userId(authorization));
        if (account == null) return AuthController.error(HttpStatus.NOT_FOUND, "User not found.");
        return ResponseEntity.ok(Map.of("success", true, "id", account.id(),
                "username", account.username(), "email", account.email(), "created_at", account.createdAt()));
    }

    @PutMapping
    public ResponseEntity<Map<String, Object>> updateProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, String> body) throws SQLException {
        int id = tokens.userId(authorization);
        String username = body.get("username");
        String email = AuthController.normalizeEmail(body.get("email"));
        if (!AuthController.validProfile(username, email)) {
            return AuthController.error(HttpStatus.BAD_REQUEST, "Enter a name and a valid email.");
        }
        try {
            if (!users.updateUser(id, username.trim(), email)) {
                return AuthController.error(HttpStatus.NOT_FOUND, "User not found.");
            }
        } catch (SQLIntegrityConstraintViolationException duplicate) {
            return AuthController.error(HttpStatus.CONFLICT, "That email is already in use.");
        }
        return ResponseEntity.ok(Map.of("success", true, "username", username.trim(), "email", email));
    }
}
