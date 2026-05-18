package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.entity.Budget;
import com.expense.repo.InMemoryBudgetRepo;
import com.expense.service.AuthService;
import com.expense.service.BudgetService;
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
import java.util.List;
import java.util.Map;

@WebServlet(urlPatterns = "/api/budgets/*")
public class BudgetServlet extends HttpServlet {

  private final InMemoryBudgetRepo repo = new InMemoryBudgetRepo();
  private final BudgetService service = new BudgetService(repo);

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    List<Budget> budgets = service.listByUser(username);
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(budgets));
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    try {
      BudgetService.SetBudgetRequest body =
          JsonUtil.readJson(req, BudgetService.SetBudgetRequest.class);
      Budget saved = service.set(username, body);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success(saved));
    } catch (IllegalArgumentException e) {
      writeValidation(resp, e.getMessage());
    }
  }

  @Override
  protected void doPut(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo();
    if (path == null || path.isBlank() || "/".equals(path)) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "缺少id"));
      return;
    }
    long id = parseId(path);
    try {
      BudgetService.SetBudgetRequest body =
          JsonUtil.readJson(req, BudgetService.SetBudgetRequest.class);
      var existing = service.getOwned(username, id);
      if (existing.isEmpty()) {
        ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "预算不存在"));
        return;
      }
      Budget budget = existing.get();
      if (body.monthlyLimit() != null && body.monthlyLimit().compareTo(java.math.BigDecimal.ZERO) > 0) {
        budget.setMonthlyLimit(body.monthlyLimit());
      }
      Budget updated = repo.save(budget);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(updated));
    } catch (IllegalArgumentException e) {
      writeValidation(resp, e.getMessage());
    }
  }

  @Override
  protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo();
    if (path == null || path.isBlank() || "/".equals(path)) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "缺少id"));
      return;
    }
    long id = parseId(path);
    boolean ok = service.deleteOwned(username, id);
    if (!ok) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "预算不存在"));
      return;
    }
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(Map.of()));
  }

  private static String currentUsername(HttpServletRequest req) {
    HttpSession session = req.getSession(false);
    Object user = session == null ? null : session.getAttribute(AppConstants.SESSION_USER);
    if (user instanceof AuthService.UserView uv) {
      return uv.username();
    }
    return "admin";
  }

  private static long parseId(String pathInfo) {
    String raw = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
    int slash = raw.indexOf('/');
    if (slash >= 0) raw = raw.substring(0, slash);
    try {
      return Long.parseLong(raw);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("VALIDATION_ERROR:非法id");
    }
  }

  private static void writeValidation(HttpServletResponse resp, String msg) throws IOException {
    String message = msg;
    String code = "VALIDATION_ERROR";
    if (msg != null && msg.contains(":")) {
      String[] parts = msg.split(":", 2);
      code = parts[0];
      message = parts[1];
    }
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(code, message));
  }
}
