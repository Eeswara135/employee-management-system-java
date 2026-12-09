package com.ems.servlet;

import com.ems.dao.AdminDAO;
import com.ems.model.Admin;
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

/**
 * Handles admin login (POST /api/login) and current session status inspection (GET /api/login).
 */
public class LoginServlet extends HttpServlet {

    private final AdminDAO adminDAO;

    public LoginServlet() {
        this(new AdminDAO());
    }

    public LoginServlet(AdminDAO adminDAO) {
        this.adminDAO = adminDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("adminUser") != null) {
            String username = String.valueOf(session.getAttribute("adminUser"));
            String fullName = String.valueOf(session.getAttribute("adminName"));
            String json = "{\"success\":true,\"authenticated\":true,"
                    + "\"username\":" + JsonUtil.escape(username) + ","
                    + "\"fullName\":" + JsonUtil.escape(fullName) + "}";
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK, json);
            return;
        }
        RequestUtil.writeJson(response, HttpServletResponse.SC_OK,
                "{\"success\":true,\"authenticated\":false}");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = ValidationUtil.trimToNull(request.getParameter("username"));
        String password = request.getParameter("password");

        if (!ValidationUtil.isValidUsername(username) || password == null || password.isEmpty()) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    JsonUtil.messageResponse(false, "Please enter a valid username and password."));
            return;
        }

        try {
            Admin admin = adminDAO.authenticate(username, password);
            if (admin == null) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        JsonUtil.messageResponse(false, "Invalid username or password."));
                return;
            }

            // Prevent session fixation by invalidating any pre-existing session
            HttpSession existing = request.getSession(false);
            if (existing != null) {
                existing.invalidate();
            }
            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute("adminId", admin.getId());
            session.setAttribute("adminUser", admin.getUsername());
            session.setAttribute("adminName", admin.getFullName());
            session.setAttribute("adminEmail", admin.getEmail());

            String json = "{\"success\":true,\"message\":\"Login successful.\","
                    + "\"username\":" + JsonUtil.escape(admin.getUsername()) + ","
                    + "\"fullName\":" + JsonUtil.escape(admin.getFullName()) + "}";
            RequestUtil.writeJson(response, HttpServletResponse.SC_OK, json);
        } catch (SQLException e) {
            RequestUtil.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonUtil.messageResponse(false, "Database connection error. Verify MySQL is running and configured."));
        }
    }
}
