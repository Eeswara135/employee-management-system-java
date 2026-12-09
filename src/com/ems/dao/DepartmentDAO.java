package com.ems.dao;

import com.ems.database.DBConnection;
import com.ems.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD operations on the department table.
 */
public class DepartmentDAO {

    public List<Department> findAll() throws SQLException {
        String sql = "SELECT d.id, d.code, d.name, d.description, d.created_at, d.updated_at, "
                   + "COUNT(e.id) AS employee_count "
                   + "FROM department d "
                   + "LEFT JOIN employee e ON e.department_id = d.id "
                   + "GROUP BY d.id, d.code, d.name, d.description, d.created_at, d.updated_at "
                   + "ORDER BY d.name ASC";

        List<Department> departments = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                departments.add(mapRow(rs));
            }
        }
        return departments;
    }

    public Department findById(int id) throws SQLException {
        String sql = "SELECT d.id, d.code, d.name, d.description, d.created_at, d.updated_at, "
                   + "COUNT(e.id) AS employee_count "
                   + "FROM department d "
                   + "LEFT JOIN employee e ON e.department_id = d.id "
                   + "WHERE d.id = ? "
                   + "GROUP BY d.id, d.code, d.name, d.description, d.created_at, d.updated_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean existsByCodeOrName(String code, String name, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM department WHERE UPPER(code) = UPPER(?) OR LOWER(name) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM department WHERE (UPPER(code) = UPPER(?) OR LOWER(name) = LOWER(?)) AND id <> ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, name);
            if (excludeId != null) {
                ps.setInt(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Department create(Department department) throws SQLException {
        String sql = "INSERT INTO department (code, name, description) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, department.getCode());
            ps.setString(2, department.getName());
            ps.setString(3, department.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    department.setId(keys.getInt(1));
                }
            }
        }
        return findById(department.getId());
    }

    public boolean update(Department department) throws SQLException {
        String sql = "UPDATE department SET code = ?, name = ?, description = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, department.getCode());
            ps.setString(2, department.getName());
            ps.setString(3, department.getDescription());
            ps.setInt(4, department.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public int countEmployeesInDepartment(int departmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM employee WHERE department_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM department WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM department";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getInt("id"));
        d.setCode(rs.getString("code"));
        d.setName(rs.getString("name"));
        d.setDescription(rs.getString("description"));
        d.setEmployeeCount(rs.getInt("employee_count"));
        d.setCreatedAt(rs.getTimestamp("created_at"));
        d.setUpdatedAt(rs.getTimestamp("updated_at"));
        return d;
    }
}
