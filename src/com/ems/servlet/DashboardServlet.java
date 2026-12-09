package com.ems.servlet;

import com.ems.dao.DepartmentDAO;
import com.ems.dao.EmployeeDAO;
import com.ems.model.Department;
import com.ems.model.Employee;
import com.ems.util.JsonUtil;
import com.ems.util.RequestUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Provides summary metrics and recent employee records for the admin dashboard.
 */
public class DashboardServlet extends HttpServlet {

    private final EmployeeDAO employeeDAO;
    private final DepartmentDAO departmentDAO;

    public DashboardServlet() {
        this(new EmployeeDAO(), new DepartmentDAO());
    }

    public DashboardServlet(EmployeeDAO employeeDAO, DepartmentDAO departmentDAO) {
        this.employeeDAO = employeeDAO;
        this.departmentDAO = departmentDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("adminUser") == null) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    JsonUtil.messageResponse(false, "Unauthorized access."));
            return;
        }

        try {
            int totalEmployees = employeeDAO.countAll();
            int activeEmployees = employeeDAO.countActive();
            int totalDepartments = departmentDAO.countAll();
            List<Employee> recentEmployees = employeeDAO.findRecent(6);
            List<Department> departments = departmentDAO.findAll();

            String adminUser = String.valueOf(session.getAttribute("adminUser"));
            String adminName = String.valueOf(session.getAttribute("adminName"));

            String json = "{"
                    + "\"success\":true,"
                    + "\"adminUser\":" + JsonUtil.escape(adminUser) + ","
                    + "\"adminName\":" + JsonUtil.escape(adminName) + ","
                    + "\"totalEmployees\":" + totalEmployees + ","
                    + "\"activeEmployees\":" + activeEmployees + ","
                    + "\"totalDepartments\":" + totalDepartments + ","
                    + "\"recentEmployees\":" + JsonUtil.employeesToJson(recentEmployees) + ","
                    + "\"departments\":" + JsonUtil.departmentsToJson(departments)
                    + "}";
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK, json);
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to load dashboard metrics."));
        }
    }
}
