package com.ems.util;

import com.ems.model.Department;
import com.ems.model.Employee;

import java.util.List;

/**
 * Lightweight, dependency-free JSON serialization helpers for Servlet API responses.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public static String messageResponse(boolean success, String message) {
        return "{\"success\":" + success + ",\"message\":" + escape(message) + "}";
    }

    public static String departmentToJson(Department d) {
        return "{"
                + "\"id\":" + d.getId() + ","
                + "\"code\":" + escape(d.getCode()) + ","
                + "\"name\":" + escape(d.getName()) + ","
                + "\"description\":" + escape(d.getDescription() == null ? "" : d.getDescription()) + ","
                + "\"employeeCount\":" + d.getEmployeeCount() + ","
                + "\"createdAt\":" + escape(d.getCreatedAt() != null ? d.getCreatedAt().toString() : null)
                + "}";
    }

    public static String departmentsToJson(List<Department> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(departmentToJson(list.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }

    public static String employeeToJson(Employee e) {
        return "{"
                + "\"id\":" + e.getId() + ","
                + "\"empCode\":" + escape(e.getEmpCode()) + ","
                + "\"fullName\":" + escape(e.getFullName()) + ","
                + "\"email\":" + escape(e.getEmail()) + ","
                + "\"phone\":" + escape(e.getPhone()) + ","
                + "\"gender\":" + escape(e.getGender()) + ","
                + "\"dateOfBirth\":" + escape(e.getDateOfBirth() != null ? e.getDateOfBirth().toString() : null) + ","
                + "\"departmentId\":" + e.getDepartmentId() + ","
                + "\"departmentName\":" + escape(e.getDepartmentName()) + ","
                + "\"departmentCode\":" + escape(e.getDepartmentCode()) + ","
                + "\"designation\":" + escape(e.getDesignation()) + ","
                + "\"salary\":" + (e.getSalary() != null ? e.getSalary().toPlainString() : "0.00") + ","
                + "\"joiningDate\":" + escape(e.getJoiningDate() != null ? e.getJoiningDate().toString() : null) + ","
                + "\"address\":" + escape(e.getAddress()) + ","
                + "\"status\":" + escape(e.getStatus()) + ","
                + "\"createdAt\":" + escape(e.getCreatedAt() != null ? e.getCreatedAt().toString() : null)
                + "}";
    }

    public static String employeesToJson(List<Employee> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(employeeToJson(list.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }
}
