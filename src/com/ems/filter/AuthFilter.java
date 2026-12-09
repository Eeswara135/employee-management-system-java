package com.ems.filter;

import com.ems.util.JsonUtil;
import com.ems.util.RequestUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Enforces session-based authentication across protected HTML pages and /api/* endpoints.
 */
public class AuthFilter implements Filter {

    private static final Set<String> PROTECTED_PAGES = Set.of(
            "/dashboard.html",
            "/employees.html",
            "/departments.html"
    );

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.substring(contextPath.length());

        HttpSession session = request.getSession(false);
        boolean isAuthenticated = session != null && session.getAttribute("adminUser") != null;

        // Static assets and login endpoint are public
        if (path.startsWith("/css/") || path.startsWith("/js/") || "/api/login".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Entry paths redirect according to authentication status
        if ("/".equals(path) || "/index.html".equals(path)) {
            response.sendRedirect(contextPath + (isAuthenticated ? "/dashboard.html" : "/login.html"));
            return;
        }

        // Redirect already-logged-in admins away from login.html to dashboard
        if ("/login.html".equals(path)) {
            if (isAuthenticated) {
                response.sendRedirect(contextPath + "/dashboard.html");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // Protected HTML pages
        if (PROTECTED_PAGES.contains(path)) {
            if (!isAuthenticated) {
                response.sendRedirect(contextPath + "/login.html?error=unauthorized");
                return;
            }
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
            chain.doFilter(request, response);
            return;
        }

        // Protected API endpoints
        if (path.startsWith("/api/")) {
            if (!isAuthenticated) {
                RequestUtil.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        JsonUtil.messageResponse(false, "Unauthorized. Please log in to continue."));
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        chain.doFilter(request, response);
    }
}
