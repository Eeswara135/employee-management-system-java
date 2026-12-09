package com.ems;

import com.ems.dao.AdminDAO;
import com.ems.dao.DepartmentDAO;
import com.ems.dao.EmployeeDAO;
import com.ems.filter.AuthFilter;
import com.ems.model.Admin;
import com.ems.model.Department;
import com.ems.model.Employee;
import com.ems.servlet.DashboardServlet;
import com.ems.servlet.DepartmentServlet;
import com.ems.servlet.EmployeeServlet;
import com.ems.servlet.LoginServlet;
import com.ems.servlet.LogoutServlet;
import com.ems.util.JsonUtil;
import com.ems.util.PasswordUtil;
import com.ems.util.ValidationUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java verification suite (no Maven, Gradle, or JUnit required).
 * Tests PasswordUtil, ValidationUtil, JsonUtil, AuthFilter, and all 5 Servlets.
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("Running Employee Management System Test Suite...");

        testPasswordUtil();
        testValidationUtil();
        testJsonUtil();
        testAuthFilter();
        testLoginAndLogoutServlets();
        testDepartmentServletCrud();
        testEmployeeServletCrudAndFilters();
        testDashboardServlet();

        System.out.println("--------------------------------------------------");
        System.out.println("Tests Passed: " + passed + " | Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void assertTrue(boolean condition, String name) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name);
        }
    }

    private static void assertEquals(Object expected, Object actual, String name) {
        boolean eq = (expected == null && actual == null) || (expected != null && expected.equals(actual));
        if (eq) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name + " -> expected: " + expected + ", actual: " + actual);
        }
    }

    private static void testPasswordUtil() {
        String seedHash = "65536:NQhQxLMi5P29Mvc8JQRGMA==:x4cr0w8JVHYzHkM8amfi8PVpz7chxz50xqXtFB3jHu0=";
        assertTrue(PasswordUtil.verifyPassword("Admin@123", seedHash), "Seed admin password hash verifies");
        assertTrue(!PasswordUtil.verifyPassword("WrongPass", seedHash), "Wrong password rejected");
        assertTrue(!PasswordUtil.verifyPassword("", seedHash), "Empty password rejected");
        assertTrue(!PasswordUtil.verifyPassword("Admin@123", "malformed"), "Malformed hash rejected");

        String freshHash = PasswordUtil.hashPassword("S3cur3!Pass");
        assertTrue(PasswordUtil.verifyPassword("S3cur3!Pass", freshHash), "Fresh PBKDF2 hash verifies");
    }

    private static void testValidationUtil() {
        Employee emp = ValidationUtil.validateEmployee(
                "emp-2001", "Alice Johnson", "ALICE@EXAMPLE.COM", "+1-555-0123",
                "Female", "1994-05-15", "1", "Software Engineer",
                "92000.50", "2024-03-01", "100 Main St, Austin, TX", "Active"
        );
        assertEquals("EMP-2001", emp.getEmpCode(), "Employee code uppercased");
        assertEquals("alice@example.com", emp.getEmail(), "Employee email lowercased");
        assertEquals(new BigDecimal("92000.50"), emp.getSalary(), "Salary parsed accurately");

        boolean caughtInvalid = false;
        try {
            ValidationUtil.validateEmployee(
                    "bad code!", "", "not-an-email", "12",
                    "Unknown", "2025-01-01", "0", "X",
                    "-50", "2020-01-01", "abc", "Retired"
            );
        } catch (IllegalArgumentException e) {
            caughtInvalid = e.getMessage().contains("Employee ID")
                    && e.getMessage().contains("Email")
                    && e.getMessage().contains("Salary");
        }
        assertTrue(caughtInvalid, "Invalid employee payload reports field errors");

        Department dept = ValidationUtil.validateDepartment("eng", "Engineering", "Core software team");
        assertEquals("ENG", dept.getCode(), "Department code uppercased");
        assertTrue(ValidationUtil.isValidUsername("admin"), "Valid username accepted");
        assertTrue(!ValidationUtil.isValidUsername("a"), "Too-short username rejected");
    }

    private static void testJsonUtil() {
        String escaped = JsonUtil.escape("Line1\n\"Quote\"\\Slash");
        assertEquals("\"Line1\\n\\\"Quote\\\"\\\\Slash\"", escaped, "JSON special characters escaped");
    }

    private static void testAuthFilter() {
        try {
            AuthFilter filter = new AuthFilter();

            // 1. Unauthenticated request to /dashboard.html -> redirect to login.html
            MockExchange unauthPage = new MockExchange("GET", "/ems", "/ems/dashboard.html", null, null, null);
            boolean[] chainCalled = {false};
            FilterChain chain = (req, res) -> chainCalled[0] = true;
            filter.doFilter(unauthPage.request, unauthPage.response, chain);
            assertEquals("/ems/login.html?error=unauthorized", unauthPage.redirectLocation,
                    "AuthFilter redirects unauthenticated dashboard request");
            assertTrue(!chainCalled[0], "AuthFilter blocks filter chain on unauthorized page");

            // 2. Unauthenticated request to /api/employees -> 401 JSON
            MockExchange unauthApi = new MockExchange("GET", "/ems", "/ems/api/employees", null, null, null);
            filter.doFilter(unauthApi.request, unauthApi.response, chain);
            assertEquals(401, unauthApi.statusCode, "AuthFilter returns 401 on unauthorized API call");

            // 3. Authenticated request to /dashboard.html -> allowed
            MockSession session = new MockSession();
            session.setAttribute("adminUser", "admin");
            MockExchange authPage = new MockExchange("GET", "/ems", "/ems/dashboard.html", session, null, null);
            filter.doFilter(authPage.request, authPage.response, chain);
            assertTrue(chainCalled[0], "AuthFilter allows authenticated dashboard request");
        } catch (Exception e) {
            e.printStackTrace();
            assertTrue(false, "AuthFilter test threw exception: " + e.getMessage());
        }
    }

    private static void testLoginAndLogoutServlets() {
        try {
            AdminDAO stubAdminDao = new AdminDAO() {
                @Override
                public Admin authenticate(String username, String plainPassword) {
                    if ("admin".equals(username) && "Admin@123".equals(plainPassword)) {
                        return new Admin(1, "admin", "", "System Administrator", "admin@ems.local",
                                Timestamp.from(Instant.now()));
                    }
                    return null;
                }
            };

            LoginServlet loginServlet = new LoginServlet(stubAdminDao);
            LogoutServlet logoutServlet = new LogoutServlet();

            // Invalid credentials -> 401
            Map<String, String> badParams = Map.of("username", "admin", "password", "wrong");
            MockExchange badLogin = new MockExchange("POST", "/ems", "/ems/api/login", null, badParams, null);
            invokeServlet(loginServlet, "doPost", badLogin);
            assertEquals(401, badLogin.statusCode, "LoginServlet rejects invalid password with 401");

            // Valid credentials -> 200 and session created
            Map<String, String> goodParams = Map.of("username", "admin", "password", "Admin@123");
            MockExchange goodLogin = new MockExchange("POST", "/ems", "/ems/api/login", null, goodParams, null);
            invokeServlet(loginServlet, "doPost", goodLogin);
            assertEquals(200, goodLogin.statusCode, "LoginServlet accepts valid credentials with 200");
            assertTrue(goodLogin.session != null && "admin".equals(goodLogin.session.getAttribute("adminUser")),
                    "LoginServlet sets adminUser in session");

            // Logout invalidates session
            MockExchange logout = new MockExchange("POST", "/ems", "/ems/api/logout", goodLogin.session, null, null);
            invokeServlet(logoutServlet, "doPost", logout);
            assertEquals(200, logout.statusCode, "LogoutServlet returns 200");
            assertTrue(goodLogin.session.invalidated, "LogoutServlet invalidates session");
        } catch (Exception e) {
            e.printStackTrace();
            assertTrue(false, "Login/Logout test threw exception: " + e.getMessage());
        }
    }

    private static void testDepartmentServletCrud() {
        try {
            StubDepartmentDAO deptDao = new StubDepartmentDAO();
            DepartmentServlet servlet = new DepartmentServlet(deptDao);
            MockSession session = authenticatedSession();

            // Create department
            MockExchange createEx = new MockExchange("POST", "/ems", "/ems/api/departments", session,
                    Map.of("code", "ENG", "name", "Engineering", "description", "Software team"), null);
            invokeServlet(servlet, "doPost", createEx);
            assertEquals(201, createEx.statusCode, "DepartmentServlet creates department (201)");

            // Duplicate department blocked -> 409
            MockExchange dupEx = new MockExchange("POST", "/ems", "/ems/api/departments", session,
                    Map.of("code", "ENG", "name", "Engineering", "description", "Dup"), null);
            invokeServlet(servlet, "doPost", dupEx);
            assertEquals(409, dupEx.statusCode, "DepartmentServlet prevents duplicate code/name (409)");

            // Update department
            MockExchange updateEx = new MockExchange("PUT", "/ems", "/ems/api/departments", session,
                    null, "id=1&code=ENG&name=Product+Engineering&description=Updated");
            invokeServlet(servlet, "doPut", updateEx);
            assertEquals(200, updateEx.statusCode, "DepartmentServlet updates department (200)");
            assertEquals("Product Engineering", deptDao.findById(1).getName(), "Department name updated in DAO");

            // Prevent deleting department with assigned employees
            deptDao.assignedCountOverride = 2;
            MockExchange blockedDel = new MockExchange("DELETE", "/ems", "/ems/api/departments", session,
                    Map.of("id", "1"), null);
            invokeServlet(servlet, "doDelete", blockedDel);
            assertEquals(409, blockedDel.statusCode, "DepartmentServlet blocks deleting non-empty department (409)");

            // Delete empty department
            deptDao.assignedCountOverride = 0;
            MockExchange okDel = new MockExchange("DELETE", "/ems", "/ems/api/departments", session,
                    Map.of("id", "1"), null);
            invokeServlet(servlet, "doDelete", okDel);
            assertEquals(200, okDel.statusCode, "DepartmentServlet deletes empty department (200)");
        } catch (Exception e) {
            e.printStackTrace();
            assertTrue(false, "DepartmentServlet test threw exception: " + e.getMessage());
        }
    }

    private static void testEmployeeServletCrudAndFilters() {
        try {
            StubDepartmentDAO deptDao = new StubDepartmentDAO();
            deptDao.seedDepartment(1, "ENG", "Engineering");
            deptDao.seedDepartment(2, "HR", "Human Resources");

            StubEmployeeDAO empDao = new StubEmployeeDAO();
            EmployeeServlet servlet = new EmployeeServlet(empDao, deptDao);
            MockSession session = authenticatedSession();

            Map<String, String> empParams = new HashMap<>();
            empParams.put("empCode", "EMP-101");
            empParams.put("fullName", "John Carter");
            empParams.put("email", "john.carter@company.com");
            empParams.put("phone", "+1-555-0144");
            empParams.put("gender", "Male");
            empParams.put("dateOfBirth", "1992-08-14");
            empParams.put("departmentId", "1");
            empParams.put("designation", "Backend Engineer");
            empParams.put("salary", "95000.00");
            empParams.put("joiningDate", "2024-02-01");
            empParams.put("address", "123 Congress Ave, Austin, TX");
            empParams.put("status", "Active");

            // Create employee
            MockExchange createEx = new MockExchange("POST", "/ems", "/ems/api/employees", session, empParams, null);
            invokeServlet(servlet, "doPost", createEx);
            assertEquals(201, createEx.statusCode, "EmployeeServlet creates employee (201)");

            // Duplicate Employee ID blocked -> 409
            Map<String, String> dupCode = new HashMap<>(empParams);
            dupCode.put("email", "other@company.com");
            MockExchange dupCodeEx = new MockExchange("POST", "/ems", "/ems/api/employees", session, dupCode, null);
            invokeServlet(servlet, "doPost", dupCodeEx);
            assertEquals(409, dupCodeEx.statusCode, "EmployeeServlet rejects duplicate Employee ID (409)");

            // Duplicate Email blocked -> 409
            Map<String, String> dupEmail = new HashMap<>(empParams);
            dupEmail.put("empCode", "EMP-102");
            MockExchange dupEmailEx = new MockExchange("POST", "/ems", "/ems/api/employees", session, dupEmail, null);
            invokeServlet(servlet, "doPost", dupEmailEx);
            assertEquals(409, dupEmailEx.statusCode, "EmployeeServlet rejects duplicate Email (409)");

            // Search by name & filter by department
            MockExchange searchEx = new MockExchange("GET", "/ems", "/ems/api/employees", session,
                    Map.of("search", "Carter", "departmentId", "1"), null);
            invokeServlet(servlet, "doGet", searchEx);
            assertEquals(200, searchEx.statusCode, "EmployeeServlet search/filter returns 200");
            assertTrue(searchEx.body.toString().contains("EMP-101"), "Search result contains EMP-101");

            // Update employee via PUT form body
            String putBody = "id=1&empCode=EMP-101&fullName=John+Carter&email=john.carter@company.com"
                    + "&phone=%2B1-555-0144&gender=Male&dateOfBirth=1992-08-14&departmentId=2"
                    + "&designation=HR+Systems+Lead&salary=102000.00&joiningDate=2024-02-01"
                    + "&address=123+Congress+Ave%2C+Austin%2C+TX&status=Active";
            MockExchange updateEx = new MockExchange("PUT", "/ems", "/ems/api/employees", session, null, putBody);
            invokeServlet(servlet, "doPut", updateEx);
            assertEquals(200, updateEx.statusCode, "EmployeeServlet updates employee (200)");
            assertEquals(2, empDao.findById(1).getDepartmentId(), "Employee department updated");

            // Delete employee
            MockExchange deleteEx = new MockExchange("DELETE", "/ems", "/ems/api/employees", session,
                    Map.of("id", "1"), null);
            invokeServlet(servlet, "doDelete", deleteEx);
            assertEquals(200, deleteEx.statusCode, "EmployeeServlet deletes employee (200)");
            assertEquals(0, empDao.countAll(), "Employee removed from DAO");
        } catch (Exception e) {
            e.printStackTrace();
            assertTrue(false, "EmployeeServlet test threw exception: " + e.getMessage());
        }
    }

    private static void testDashboardServlet() {
        try {
            StubDepartmentDAO deptDao = new StubDepartmentDAO();
            deptDao.seedDepartment(1, "ENG", "Engineering");
            StubEmployeeDAO empDao = new StubEmployeeDAO();
            Employee e = new Employee();
            e.setId(1);
            e.setEmpCode("EMP-1");
            e.setFullName("Test User");
            e.setEmail("test@company.com");
            e.setPhone("1234567");
            e.setGender("Male");
            e.setDateOfBirth(Date.valueOf("1995-01-01"));
            e.setDepartmentId(1);
            e.setDepartmentName("Engineering");
            e.setDepartmentCode("ENG");
            e.setDesignation("Developer");
            e.setSalary(new BigDecimal("80000.00"));
            e.setJoiningDate(Date.valueOf("2025-01-01"));
            e.setAddress("Austin");
            e.setStatus("Active");
            empDao.create(e);

            DashboardServlet servlet = new DashboardServlet(empDao, deptDao);
            MockExchange ex = new MockExchange("GET", "/ems", "/ems/api/dashboard", authenticatedSession(), null, null);
            invokeServlet(servlet, "doGet", ex);
            assertEquals(200, ex.statusCode, "DashboardServlet returns 200");
            String body = ex.body.toString();
            assertTrue(body.contains("\"totalEmployees\":1")
                    && body.contains("\"activeEmployees\":1")
                    && body.contains("\"totalDepartments\":1"),
                    "DashboardServlet returns accurate totals");
        } catch (Exception e) {
            e.printStackTrace();
            assertTrue(false, "DashboardServlet test threw exception: " + e.getMessage());
        }
    }

    private static void invokeServlet(Object servlet, String methodName, MockExchange ex) throws Exception {
        Method m = servlet.getClass().getDeclaredMethod(methodName, HttpServletRequest.class, HttpServletResponse.class);
        m.setAccessible(true);
        m.invoke(servlet, ex.request, ex.response);
    }

    private static MockSession authenticatedSession() {
        MockSession s = new MockSession();
        s.setAttribute("adminUser", "admin");
        s.setAttribute("adminName", "System Administrator");
        return s;
    }

    // ==================== In-memory Stub DAOs ====================
    private static class StubDepartmentDAO extends DepartmentDAO {
        private final Map<Integer, Department> store = new LinkedHashMap<>();
        private int seq = 1;
        int assignedCountOverride = 0;

        void seedDepartment(int id, String code, String name) {
            Department d = new Department(id, code, name, "");
            store.put(id, d);
            seq = Math.max(seq, id + 1);
        }

        @Override
        public List<Department> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Department findById(int id) {
            return store.get(id);
        }

        @Override
        public boolean existsByCodeOrName(String code, String name, Integer excludeId) {
            return store.values().stream().anyMatch(d ->
                    (excludeId == null || d.getId() != excludeId)
                    && (d.getCode().equalsIgnoreCase(code) || d.getName().equalsIgnoreCase(name)));
        }

        @Override
        public Department create(Department d) {
            d.setId(seq++);
            store.put(d.getId(), d);
            return d;
        }

        @Override
        public boolean update(Department d) {
            if (!store.containsKey(d.getId())) return false;
            store.put(d.getId(), d);
            return true;
        }

        @Override
        public int countEmployeesInDepartment(int departmentId) {
            return assignedCountOverride;
        }

        @Override
        public boolean delete(int id) {
            return store.remove(id) != null;
        }

        @Override
        public int countAll() {
            return store.size();
        }
    }

    private static class StubEmployeeDAO extends EmployeeDAO {
        private final Map<Integer, Employee> store = new LinkedHashMap<>();
        private int seq = 1;

        @Override
        public List<Employee> findEmployees(String searchQuery, Integer departmentId, String statusFilter) {
            return store.values().stream().filter(e -> {
                if (searchQuery != null && !searchQuery.isEmpty()) {
                    String q = searchQuery.toLowerCase();
                    if (!e.getFullName().toLowerCase().contains(q)
                            && !e.getEmpCode().toLowerCase().contains(q)) {
                        return false;
                    }
                }
                if (departmentId != null && e.getDepartmentId() != departmentId) {
                    return false;
                }
                if (statusFilter != null && !statusFilter.isEmpty() && !e.getStatus().equals(statusFilter)) {
                    return false;
                }
                return true;
            }).toList();
        }

        @Override
        public Employee findById(int id) {
            return store.get(id);
        }

        @Override
        public boolean existsByEmpCode(String empCode, Integer excludeId) {
            return store.values().stream().anyMatch(e ->
                    (excludeId == null || e.getId() != excludeId)
                    && e.getEmpCode().equalsIgnoreCase(empCode));
        }

        @Override
        public boolean existsByEmail(String email, Integer excludeId) {
            return store.values().stream().anyMatch(e ->
                    (excludeId == null || e.getId() != excludeId)
                    && e.getEmail().equalsIgnoreCase(email));
        }

        @Override
        public Employee create(Employee emp) {
            emp.setId(seq++);
            if (emp.getDepartmentName() == null) emp.setDepartmentName("Engineering");
            if (emp.getDepartmentCode() == null) emp.setDepartmentCode("ENG");
            store.put(emp.getId(), emp);
            return emp;
        }

        @Override
        public boolean update(Employee emp) {
            if (!store.containsKey(emp.getId())) return false;
            emp.setDepartmentName("Engineering");
            emp.setDepartmentCode("ENG");
            store.put(emp.getId(), emp);
            return true;
        }

        @Override
        public boolean delete(int id) {
            return store.remove(id) != null;
        }

        @Override
        public int countAll() {
            return store.size();
        }

        @Override
        public int countActive() {
            return (int) store.values().stream().filter(e -> "Active".equals(e.getStatus())).count();
        }

        @Override
        public List<Employee> findRecent(int limit) {
            return new ArrayList<>(store.values());
        }
    }

    // ==================== Minimal Servlet API Dynamic Proxies ====================
    private static class MockSession {
        private final Map<String, Object> attrs = new HashMap<>();
        boolean invalidated = false;

        HttpSession proxy() {
            return (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class[]{HttpSession.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "getAttribute" -> attrs.get(args[0]);
                        case "setAttribute" -> {
                            attrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "invalidate" -> {
                            invalidated = true;
                            attrs.clear();
                            yield null;
                        }
                        case "setMaxInactiveInterval" -> null;
                        default -> null;
                    }
            );
        }

        Object getAttribute(String key) {
            return attrs.get(key);
        }

        void setAttribute(String key, Object value) {
            attrs.put(key, value);
        }
    }

    private static class MockExchange {
        final HttpServletRequest request;
        final HttpServletResponse response;
        final StringWriter body = new StringWriter();
        final PrintWriter writer = new PrintWriter(body, true);
        int statusCode = 200;
        String redirectLocation;
        MockSession session;

        MockExchange(String httpMethod, String contextPath, String uri,
                     MockSession initialSession, Map<String, String> params, String rawFormBody) {
            this.session = initialSession;
            Map<String, String[]> paramMap = new HashMap<>();
            if (params != null) {
                params.forEach((k, v) -> paramMap.put(k, new String[]{v}));
            }

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class[]{HttpServletRequest.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "getMethod" -> httpMethod;
                        case "getContextPath" -> contextPath;
                        case "getRequestURI" -> uri;
                        case "getParameter" -> {
                            String[] vals = paramMap.get(args[0]);
                            yield (vals != null && vals.length > 0) ? vals[0] : null;
                        }
                        case "getParameterMap" -> paramMap;
                        case "getContentType" -> rawFormBody != null ? "application/x-www-form-urlencoded" : null;
                        case "getReader" -> new BufferedReader(new StringReader(rawFormBody != null ? rawFormBody : ""));
                        case "getSession" -> {
                            if (args == null || args.length == 0 || Boolean.TRUE.equals(args[0])) {
                                if (this.session == null || this.session.invalidated) {
                                    this.session = new MockSession();
                                }
                                yield this.session.proxy();
                            } else {
                                yield (this.session != null && !this.session.invalidated)
                                        ? this.session.proxy() : null;
                            }
                        }
                        default -> null;
                    }
            );

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class[]{HttpServletResponse.class},
                    (p, method, args) -> switch (method.getName()) {
                        case "setStatus" -> {
                            this.statusCode = (Integer) args[0];
                            yield null;
                        }
                        case "sendRedirect" -> {
                            this.statusCode = 302;
                            this.redirectLocation = (String) args[0];
                            yield null;
                        }
                        case "getWriter" -> writer;
                        case "setContentType", "setCharacterEncoding", "setHeader", "setDateHeader" -> null;
                        default -> null;
                    }
            );
        }
    }
}
