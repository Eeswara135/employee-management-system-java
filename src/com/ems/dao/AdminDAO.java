package com.ems.dao;

import com.ems.database.DBConnection;
import com.ems.model.Admin;
import com.ems.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data Access Object for Admin authentication using PreparedStatements and PBKDF2 verification.
 */
public class AdminDAO {

    /**
     * Finds an admin by username and verifies the supplied plain-text password.
     * Returns the Admin object if valid, or null if credentials do not match.
     */
    public Admin authenticate(String username, String plainPassword) throws SQLException {
        String sql = "SELECT id, username, password_hash, full_name, email, created_at "
                   + "FROM admin WHERE username = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String storedHash = rs.getString("password_hash");
                if (!PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                    return null;
                }
                Admin admin = new Admin();
                admin.setId(rs.getInt("id"));
                admin.setUsername(rs.getString("username"));
                admin.setFullName(rs.getString("full_name"));
                admin.setEmail(rs.getString("email"));
                admin.setCreatedAt(rs.getTimestamp("created_at"));
                return admin;
            }
        }
    }
}
