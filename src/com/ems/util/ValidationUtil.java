package com.ems.util;

import com.ems.model.Department;
import com.ems.model.Employee;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Server-side input validation and parsing helpers for login, department, and employee requests.
 */
public final class ValidationUtil {

    private static final Pattern EMP_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,30}$");
    private static final Pattern DEPT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,20}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-()\\s]{7,20}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]{3,50}$");

    private static final Set<String> ALLOWED_GENDERS = Set.of("Male", "Female", "Other");
    private static final Set<String> ALLOWED_STATUSES = Set.of("Active", "On Leave", "Inactive", "Terminated");

    private ValidationUtil() {
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static boolean isValidUsername(String username) {
        String clean = trimToNull(username);
        return clean != null && USERNAME_PATTERN.matcher(clean).matches();
    }

    public static Integer parsePositiveInt(String raw) {
        String clean = trimToNull(raw);
        if (clean == null) {
            return null;
        }
        try {
            int val = Integer.parseInt(clean);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Validates and constructs a Department from raw request fields.
     * Throws IllegalArgumentException with clear messages if invalid.
     */
    public static Department validateDepartment(String rawCode, String rawName, String rawDescription) {
        List<String> errors = new ArrayList<>();
        String code = trimToNull(rawCode);
        String name = trimToNull(rawName);
        String description = trimToNull(rawDescription);

        if (code == null || !DEPT_CODE_PATTERN.matcher(code).matches()) {
            errors.add("Department code must be 2-20 alphanumeric, hyphen, or underscore characters.");
        }
        if (name == null || name.length() < 2 || name.length() > 100) {
            errors.add("Department name must be between 2 and 100 characters.");
        }
        if (description != null && description.length() > 255) {
            errors.add("Description must not exceed 255 characters.");
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }

        Department dept = new Department();
        dept.setCode(code.toUpperCase());
        dept.setName(name);
        dept.setDescription(description == null ? "" : description);
        return dept;
    }

    /**
     * Validates and constructs an Employee from raw request strings covering all 12 required fields.
     * Throws IllegalArgumentException with all validation errors joined cleanly.
     */
    public static Employee validateEmployee(
            String rawEmpCode,
            String rawFullName,
            String rawEmail,
            String rawPhone,
            String rawGender,
            String rawDob,
            String rawDepartmentId,
            String rawDesignation,
            String rawSalary,
            String rawJoiningDate,
            String rawAddress,
            String rawStatus) {

        List<String> errors = new ArrayList<>();

        String empCode = trimToNull(rawEmpCode);
        String fullName = trimToNull(rawFullName);
        String email = trimToNull(rawEmail);
        String phone = trimToNull(rawPhone);
        String gender = trimToNull(rawGender);
        String dobStr = trimToNull(rawDob);
        String deptIdStr = trimToNull(rawDepartmentId);
        String designation = trimToNull(rawDesignation);
        String salaryStr = trimToNull(rawSalary);
        String joinStr = trimToNull(rawJoiningDate);
        String address = trimToNull(rawAddress);
        String status = trimToNull(rawStatus);

        if (empCode == null || !EMP_CODE_PATTERN.matcher(empCode).matches()) {
            errors.add("Employee ID must be 2-30 characters (letters, numbers, hyphens, underscores).");
        }
        if (fullName == null || fullName.length() < 2 || fullName.length() > 120) {
            errors.add("Full Name must be between 2 and 120 characters.");
        }
        if (email == null || email.length() > 150 || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.add("A valid Email address is required.");
        }
        if (phone == null || !PHONE_PATTERN.matcher(phone).matches()) {
            errors.add("Phone Number must be 7-20 valid characters (digits, +, -, spaces, parentheses).");
        }
        if (gender == null || !ALLOWED_GENDERS.contains(gender)) {
            errors.add("Gender must be Male, Female, or Other.");
        }

        LocalDate dob = parseDate(dobStr);
        if (dob == null) {
            errors.add("Date of Birth must be a valid date (YYYY-MM-DD).");
        } else if (!dob.isBefore(LocalDate.now().minusYears(14))) {
            errors.add("Employee must be at least 14 years old.");
        }

        Integer departmentId = parsePositiveInt(deptIdStr);
        if (departmentId == null) {
            errors.add("A valid Department must be selected.");
        }

        if (designation == null || designation.length() < 2 || designation.length() > 100) {
            errors.add("Designation must be between 2 and 100 characters.");
        }

        BigDecimal salary = parseSalary(salaryStr);
        if (salary == null) {
            errors.add("Salary must be a non-negative numeric amount.");
        }

        LocalDate joiningDate = parseDate(joinStr);
        if (joiningDate == null) {
            errors.add("Joining Date must be a valid date (YYYY-MM-DD).");
        } else if (dob != null && !joiningDate.isAfter(dob)) {
            errors.add("Joining Date must be after Date of Birth.");
        }

        if (address == null || address.length() < 5 || address.length() > 500) {
            errors.add("Address must be between 5 and 500 characters.");
        }
        if (status == null || !ALLOWED_STATUSES.contains(status)) {
            errors.add("Employment Status must be Active, On Leave, Inactive, or Terminated.");
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }

        Employee emp = new Employee();
        emp.setEmpCode(empCode.toUpperCase());
        emp.setFullName(fullName);
        emp.setEmail(email.toLowerCase());
        emp.setPhone(phone);
        emp.setGender(gender);
        emp.setDateOfBirth(Date.valueOf(dob));
        emp.setDepartmentId(departmentId);
        emp.setDesignation(designation);
        emp.setSalary(salary);
        emp.setJoiningDate(Date.valueOf(joiningDate));
        emp.setAddress(address);
        emp.setStatus(status);
        return emp;
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (Exception e) {
            return null;
        }
    }

    private static BigDecimal parseSalary(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            BigDecimal val = new BigDecimal(raw);
            if (val.compareTo(BigDecimal.ZERO) < 0 || val.compareTo(new BigDecimal("999999999.99")) > 0) {
                return null;
            }
            return val;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
