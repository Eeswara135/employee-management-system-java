package com.ems.servlet;

import com.ems.dao.DepartmentDAO;
import com.ems.model.Department;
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
 * Full CRUD endpoint for organizational departments (/api/departments).
 */
public class DepartmentServlet extends HttpServlet {

    private final DepartmentDAO departmentDAO;

    public DepartmentServlet() {
        this(new DepartmentDAO());
    }

    public DepartmentServlet(DepartmentDAO departmentDAO) {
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
                            JsonUtil.messageResponse(false, "Invalid department ID."));
                    return;
                }
                Department dept = departmentDAO.findById(id);
                if (dept == null) {
                    RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                            JsonUtil.messageResponse(false, "Department not found."));
                    return;
                }
                RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                        "{\"success\":true,\"department\":" + JsonUtil.departmentToJson(dept) + "}");
                return;
            }

            List<Department> departments = departmentDAO.findAll();
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    "{\"success\":true,\"departments\":" + JsonUtil.departmentsToJson(departments) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Unable to fetch departments."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!isAuthenticated(request, response)) {
            return;
        }

        Department dept;
        try {
            dept = ValidationUtil.validateDepartment(
                    request.getParameter("code"),
                    request.getParameter("name"),
                    request.getParameter("description")
            );
        } catch (IllegalArgumentException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, e.getMessage()));
            return;
        }

        try {
            if (departmentDAO.existsByCodeOrName(dept.getCode(), dept.getName(), null)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "A department with that code or name already exists."));
                return;
            }
            Department created = departmentDAO.create(dept);
            RequestUtil.writeJson(response, HttpServletResponse.SC_CREATED,
                    "{\"success\":true,\"message\":\"Department created successfully.\","
                  + "\"department\":" + JsonUtil.departmentToJson(created) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to create department."));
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
                    JsonUtil.messageResponse(false, "Valid department ID is required for update."));
            return;
        }

        Department dept;
        try {
            dept = ValidationUtil.validateDepartment(
                    params.get("code"),
                    params.get("name"),
                    params.get("description")
            );
            dept.setId(id);
        } catch (IllegalArgumentException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, e.getMessage()));
            return;
        }

        try {
            if (departmentDAO.findById(id) == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        JsonUtil.messageResponse(false, "Department not found."));
                return;
            }
            if (departmentDAO.existsByCodeOrName(dept.getCode(), dept.getName(), id)) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false, "Another department already uses that code or name."));
                return;
            }
            departmentDAO.update(dept);
            Department updated = departmentDAO.findById(id);
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    "{\"success\":true,\"message\":\"Department updated successfully.\","
                  + "\"department\":" + JsonUtil.departmentToJson(updated) + "}");
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to update department."));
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
                    JsonUtil.messageResponse(false, "Valid department ID is required for deletion."));
            return;
        }

        try {
            if (departmentDAO.findById(id) == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_NOT_FOUND,
                        JsonUtil.messageResponse(false, "Department not found."));
                return;
            }
            int assignedCount = departmentDAO.countEmployeesInDepartment(id);
            if (assignedCount > 0) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_CONFLICT,
                        JsonUtil.messageResponse(false,
                                "Cannot delete department while " + assignedCount
                              + " employee(s) are assigned to it. Reassign or remove them first."));
                return;
            }
            departmentDAO.delete(id);
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                    JsonUtil.messageResponse(true, "Department deleted successfully."));
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Failed to delete department."));
        }
    }
}
