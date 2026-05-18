package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.service.AuthService;
import com.expense.util.ApiResponse;
import com.expense.util.JsonUtil;
import com.expense.util.ResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@WebServlet(urlPatterns = "/api/auth/*")
public class AuthServlet extends HttpServlet {

  private final AuthService authService = new AuthService();

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String path = req.getPathInfo();
    if (path == null || "/login".equals(path)) {
      handleLogin(req, resp);
    } else if ("/logout".equals(path)) {
      handleLogout(req, resp);
    } else {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
    }
  }

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String path = req.getPathInfo();
    if (path == null || "/status".equals(path)) {
      handleStatus(req, resp);
    } else {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
    }
  }

  private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    Map<?, ?> body = JsonUtil.mapper().readValue(req.getInputStream(), Map.class);
    Object u = body.get("username");
    Object p = body.get("password");
    String username = u == null ? "" : u.toString().trim();
    String password = p == null ? "" : p.toString();

    if (username.isEmpty() || password.isEmpty()) {
      ResponseUtil.writeJson(
          resp,
          HttpServletResponse.SC_BAD_REQUEST,
          ApiResponse.error("VALIDATION_ERROR", "用户名和密码不能为空"));
      return;
    }

    if (!authService.validateCredentials(username, password)) {
      ResponseUtil.writeJson(
          resp,
          HttpServletResponse.SC_UNAUTHORIZED,
          ApiResponse.error("INVALID_CREDENTIALS", "用户名或密码错误"));
      return;
    }

    HttpSession session = req.getSession(true);
    session.setAttribute(AppConstants.SESSION_USER, authService.buildUserView(username));
    session.setAttribute(AppConstants.SESSION_LOGIN_AT, Instant.now());

    ResponseUtil.writeJson(
        resp,
        HttpServletResponse.SC_OK,
        ApiResponse.success(authService.buildUserView(username)));
  }

  private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    HttpSession session = req.getSession(false);
    if (session != null) {
      session.invalidate();
    }
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(Map.of()));
  }

  private void handleStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    HttpSession session = req.getSession(false);
    Object user = session == null ? null : session.getAttribute(AppConstants.SESSION_USER);
    if (user == null) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_OK, Map.of("loggedIn", Boolean.FALSE));
    } else {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_OK, Map.of("loggedIn", Boolean.TRUE, "user", user));
    }
  }
}

