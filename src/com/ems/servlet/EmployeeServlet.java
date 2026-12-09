package com.ems.servlet;

import com.ems.dao.DepartmentDAO;
import com.ems.dao.EmployeeDAO;
import com.ems.model.Employee;
import com.ems.util.JsonUtil;
import com.ems.util.RequestUtil;
import com.ems.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Full CRUD, search, and department/status filtering endpoint for employees (/api/employees).
 */
public class EmployeeServlet extends HttpServlet {

    private final EmployeeDAO employeeDAO;
    private final DepartmentDAO departmentDAO;

    public EmployeeServlet() {
        this(new EmployeeDAO(), new DepartmentDAO());
    }

    public EmployeeServlet(EmployeeDAO employeeDAO, DepartmentDAO departmentDAO) {
        this.employeeDAO = employeeDAO;
        this.departmentDAO = departmentDAO;
    }

    private boolean isAuthenticated(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("adminUser") == null) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    JsonUtil.messageResponse(false, "Unauthorized access."));
            return false;
        }
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAuthenticated(request, response)) {
            return;
        }

        String idParam = ValidationUtil.trimToNull(request.getParameter("id"));
        try {
            if (idParam != null) {
                Integer id = ValidationUtil.parsePositiveInt(idParam);
                if (id == null) {
                    RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                            JsonUtil.messageResponse(false, "Invalid employee record ID."));
                    return;
                }
                Employee emp = employeeDAO.findById(id);
                if (emp == null) {
                    RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                            JsonUtil.messageResponse(false, "Employee not found."));
                    return;
                }
                RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                        "{\"success\":true,\"employee\":" + JsonUtil.employeeToJson(emp) + "}");
                return;
            }

            String search = ValidationUtil.trimToNull(request.getParameter("search"));
            Integer departmentId = ValidationUtil.parsePositiveInt(request.getParameter("departmentId"));
            String status = ValidationUtil.trimToNull(request.getParameter("status"));

            List<Employee> employees = employeeDAO.findEmployees(search, departmentId, status);
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    "{\"success\":true,\"employees\":" + JsonUtil.employeesToJson(employees) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Unable to fetch employee records."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAuthenticated(request, response)) {
            return;
        }

        Employee emp;
        try {
            emp = ValidationUtil.validateEmployee(
                    request.getParameter("empCode"),
                    request.getParameter("fullName"),
                    request.getParameter("email"),
                    request.getParameter("phone"),
                    request.getParameter("gender"),
                    request.getParameter("dateOfBirth"),
                    request.getParameter("departmentId"),
                    request.getParameter("designation"),
                    request.getParameter("salary"),
                    request.getParameter("joiningDate"),
                    request.getParameter("address"),
                    request.getParameter("status")
            );
        } catch (IllegalArgumentException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, e.getMessage()));
            return;
        }

        try {
            if (departmentDAO.findById(emp.getDepartmentId()) == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                        JsonUtil.messageResponse(false, "Selected department does not exist."));
                return;
            }
            if (employeeDAO.existsByEmpCode(emp.getEmpCode(), null)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "Employee ID '" + emp.getEmpCode() + "' already exists."));
                return;
            }
            if (employeeDAO.existsByEmail(emp.getEmail(), null)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "Email '" + emp.getEmail() + "' is already registered."));
                return;
            }

            Employee created = employeeDAO.create(emp);
            RequestUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                    "{\"success\":true,\"message\":\"Employee added successfully.\","
                  + "\"employee\":" + JsonUtil.employeeToJson(created) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to save employee record."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAuthenticated(request, response)) {
            return;
        }

        Map<String, String> params = RequestUtil.parseFormParams(request);
        Integer id = ValidationUtil.parsePositiveInt(params.get("id"));
        if (id == null) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, "Valid employee record ID is required for update."));
            return;
        }

        Employee emp;
        try {
            emp = ValidationUtil.validateEmployee(
                    params.get("empCode"),
                    params.get("fullName"),
                    params.get("email"),
                    params.get("phone"),
                    params.get("gender"),
                    params.get("dateOfBirth"),
                    params.get("departmentId"),
                    params.get("designation"),
                    params.get("salary"),
                    params.get("joiningDate"),
                    params.get("address"),
                    params.get("status")
            );
            emp.setId(id);
        } catch (IllegalArgumentException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, e.getMessage()));
            return;
        }

        try {
            if (employeeDAO.findById(id) == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        JsonUtil.messageResponse(false, "Employee record not found."));
                return;
            }
            if (departmentDAO.findById(emp.getDepartmentId()) == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                        JsonUtil.messageResponse(false, "Selected department does not exist."));
                return;
            }
            if (employeeDAO.existsByEmpCode(emp.getEmpCode(), id)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "Employee ID '" + emp.getEmpCode() + "' belongs to another employee."));
                return;
            }
            if (employeeDAO.existsByEmail(emp.getEmail(), id)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "Email '" + emp.getEmail() + "' belongs to another employee."));
                return;
            }

            employeeDAO.update(emp);
            Employee updated = employeeDAO.findById(id);
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    "{\"success\":true,\"message\":\"Employee updated successfully.\","
                  + "\"employee\":" + JsonUtil.employeeToJson(updated) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to update employee record."));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAuthenticated(request, response)) {
            return;
        }

        Map<String, String> params = RequestUtil.parseFormParams(request);
        Integer id = ValidationUtil.parsePositiveInt(params.get("id"));
        if (id == null) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, "Valid employee record ID is required for deletion."));
            return;
        }

        try {
            boolean deleted = employeeDAO.delete(id);
            if (!deleted) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        JsonUtil.messageResponse(false, "Employee record not found."));
                return;
            }
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    JsonUtil.messageResponse(true, "Employee record deleted successfully."));
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to delete employee record."));
        }
    }
}
