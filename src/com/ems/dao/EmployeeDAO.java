package com.ems.dao;

import com.ems.database.DBConnection;
import com.ems.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for CRUD, search, filter, and dashboard statistics on the employee table.
 * All queries strictly use PreparedStatements.
 */
public class EmployeeDAO {

    private static final String BASE_SELECT =
            "SELECT e.id, e.emp_code, e.full_name, e.email, e.phone, e.gender, e.date_of_birth, "
          + "e.department_id, d.name AS department_name, d.code AS department_code, "
          + "e.designation, e.salary, e.joining_date, e.address, e.status, e.created_at, e.updated_at "
          + "FROM employee e "
          + "INNER JOIN department d ON e.department_id = d.id ";

    public List<Employee> findEmployees(String searchQuery, Integer departmentId, String statusFilter)
            throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> params = new ArrayList<>();
        List<String> conditions = new ArrayList<>();

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String likePattern = "%" + searchQuery.trim() + "%";
            conditions.add("(e.full_name LIKE ? OR e.emp_code LIKE ?)");
            params.add(likePattern);
            params.add(likePattern);
        }
        if (departmentId != null && departmentId > 0) {
            conditions.add("e.department_id = ?");
            params.add(departmentId);
        }
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            conditions.add("e.status = ?");
            params.add(statusFilter.trim());
        }

        if (!conditions.isEmpty()) {
            sql.append("WHERE ").append(String.join(" AND ", conditions)).append(' ');
        }
        sql.append("ORDER BY e.created_at DESC, e.id DESC");

        List<Employee> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Integer intVal) {
                    ps.setInt(i + 1, intVal);
                } else {
                    ps.setString(i + 1, param.toString());
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Employee findById(int id) throws SQLException {
        String sql = BASE_SELECT + "WHERE e.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public boolean existsByEmpCode(String empCode, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM employee WHERE UPPER(emp_code) = UPPER(?) LIMIT 1"
                : "SELECT 1 FROM employee WHERE UPPER(emp_code) = UPPER(?) AND id <> ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, empCode);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByEmail(String email, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM employee WHERE LOWER(email) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM employee WHERE LOWER(email) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Employee create(Employee emp) throws SQLException {
        String sql = "INSERT INTO employee "
                   + "(emp_code, full_name, email, phone, gender, date_of_birth, "
                   + "department_id, designation, salary, joining_date, address, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindEmployeeParams(ps, emp);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    emp.setId(keys.getInt(1));
                }
            }
        }
        return findById(emp.getId());
    }

    public boolean update(Employee emp) throws SQLException {
        String sql = "UPDATE employee SET "
                   + "emp_code = ?, full_name = ?, email = ?, phone = ?, gender = ?, date_of_birth = ?, "
                   + "department_id = ?, designation = ?, salary = ?, joining_date = ?, address = ?, status = ? "
                   + "WHERE id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEmployeeParams(ps, emp);
            ps.setInt(13, emp.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM employee WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM employee";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int countActive() throws SQLException {
        String sql = "SELECT COUNT(*) FROM employee WHERE status = 'Active'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<Employee> findRecent(int limit) throws SQLException {
        String sql = BASE_SELECT + "ORDER BY e.created_at DESC, e.id DESC LIMIT ?";
        List<Employee> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private void bindEmployeeParams(PreparedStatement ps, Employee emp) throws SQLException {
        ps.setString(1, emp.getEmpCode());
        ps.setString(2, emp.getFullName());
        ps.setString(3, emp.getEmail());
        ps.setString(4, emp.getPhone());
        ps.setString(5, emp.getGender());
        ps.setDate(6, emp.getDateOfBirth());
        ps.setInt(7, emp.getDepartmentId());
        ps.setString(8, emp.getDesignation());
        ps.setBigDecimal(9, emp.getSalary());
        ps.setDate(10, emp.getJoiningDate());
        ps.setString(11, emp.getAddress());
        ps.setString(12, emp.getStatus());
    }

    private Employee mapRow(ResultSet rs) throws SQLException {
        Employee e = new Employee();
        e.setId(rs.getInt("id"));
        e.setEmpCode(rs.getString("emp_code"));
        e.setFullName(rs.getString("full_name"));
        e.setEmail(rs.getString("email"));
        e.setPhone(rs.getString("phone"));
        e.setGender(rs.getString("gender"));
        e.setDateOfBirth(rs.getDate("date_of_birth"));
        e.setDepartmentId(rs.getInt("department_id"));
        e.setDepartmentName(rs.getString("department_name"));
        e.setDepartmentCode(rs.getString("department_code"));
        e.setDesignation(rs.getString("designation"));
        e.setSalary(rs.getBigDecimal("salary"));
        e.setJoiningDate(rs.getDate("joining_date"));
        e.setAddress(rs.getString("address"));
        e.setStatus(rs.getString("status"));
        e.setCreatedAt(rs.getTimestamp("created_at"));
        e.setUpdatedAt(rs.getTimestamp("updated_at"));
        return e;
    }
}
