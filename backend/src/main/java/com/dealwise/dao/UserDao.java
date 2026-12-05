// src/main/java/com/dealwise/dao/UserDao.java
package com.dealwise.dao;

import javax.sql.DataSource;
import org.springframework.stereotype.Repository;

import java.sql.*;

@Repository
public class UserDao {
    private final DataSource dataSource;

    public UserDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }


    public boolean createUser(String username, String email, String password) throws SQLException {
        String sql = "INSERT INTO users (username, email, password) VALUES (?,?,?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, password);
            return ps.executeUpdate() == 1;
        }
    }

    public Account findByEmail(String email) throws SQLException {
        return find("SELECT * FROM users WHERE email = ?", email);
    }

    public Account findById(int id) throws SQLException {
        return find("SELECT * FROM users WHERE id = ?", id);
    }

    private Account find(String sql, Object value) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                return new Account(result.getInt("id"), result.getString("username"),
                        result.getString("email"), result.getString("password"),
                        result.getTimestamp("created_at"));
            }
        }
    }

    public record Account(int id, String username, String email, String passwordHash, Timestamp createdAt) {}

    public boolean updateUser(int id, String username, String email) throws SQLException {
        String sql = "UPDATE users SET username = ?, email = ? WHERE id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }
}
