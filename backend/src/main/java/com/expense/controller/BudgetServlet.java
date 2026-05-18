package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.entity.Budget;
import com.expense.repo.InMemoryBudgetRepo;
import com.expense.repo.InMemoryExpenseRepo;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@WebServlet(urlPatterns = "/api/budgets/*")
public class BudgetServlet extends HttpServlet {

  private final InMemoryBudgetRepo budgetRepo = new InMemoryBudgetRepo();
  private final InMemoryExpenseRepo expenseRepo = new InMemoryExpenseRepo();
  private final BudgetService budgetService = new BudgetService(budgetRepo, expenseRepo);

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo();

    try {
      if (path == null || path.isBlank() || "/".equals(path) || "/list".equals(path)) {
        var result = budgetService.listByUser(username);
        ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        return;
      }
      if ("/overview".equals(path)) {
        Instant[] range = BudgetService.getCurrentMonthRange();
        var result = budgetService.getOverview(username, range[0], range[1]);
        ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        return;
      }
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
    } catch (IllegalArgumentException e) {
      String msg = e.getMessage();
      String code = "VALIDATION_ERROR";
      String message = msg;
      if (msg != null && msg.contains(":")) {
        String[] parts = msg.split(":", 2);
        code = parts[0];
        message = parts[1];
      }
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(code, message));
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);

    try {
      Map<String, Object> payload = JsonUtil.mapper().readValue(req.getInputStream(), Map.class);
      String category = (String) payload.get("category");
      Number amountNum = (Number) payload.get("amount");
      BigDecimal amount = amountNum == null ? null : new BigDecimal(amountNum.toString());

      BudgetService.SetBudgetRequest budgetReq = new BudgetService.SetBudgetRequest(category, amount);
      Budget saved = budgetService.setBudget(username, budgetReq);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(saved));
    } catch (IllegalArgumentException e) {
      String msg = e.getMessage();
      String code = "VALIDATION_ERROR";
      String message = msg;
      if (msg != null && msg.contains(":")) {
        String[] parts = msg.split(":", 2);
        code = parts[0];
        message = parts[1];
      }
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(code, message));
    } catch (Exception e) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "请求格式错误"));
    }
  }

  @Override
  protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo();

    try {
      if (path == null || path.isBlank() || "/".equals(path)) {
        ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "请指定分类"));
        return;
      }
      String category = path.startsWith("/") ? path.substring(1) : path;
      category = java.net.URLDecoder.decode(category, "UTF-8");
      boolean deleted = budgetService.deleteByCategory(username, category);
      if (deleted) {
        ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(true));
      } else {
        ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "预算不存在"));
      }
    } catch (IllegalArgumentException e) {
      String msg = e.getMessage();
      String code = "VALIDATION_ERROR";
      String message = msg;
      if (msg != null && msg.contains(":")) {
        String[] parts = msg.split(":", 2);
        code = parts[0];
        message = parts[1];
      }
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(code, message));
    }
  }

  private static String currentUsername(HttpServletRequest req) {
    HttpSession session = req.getSession(false);
    Object user = session == null ? null : session.getAttribute(AppConstants.SESSION_USER);
    if (user instanceof AuthService.UserView uv) {
      return uv.username();
    }
    return "admin";
  }
}
