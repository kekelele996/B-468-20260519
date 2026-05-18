package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.entity.Expense;
import com.expense.repo.InMemoryBudgetRepo;
import com.expense.repo.InMemoryExpenseRepo;
import com.expense.service.AuthService;
import com.expense.service.BudgetService;
import com.expense.service.ChartService;
import com.expense.service.DemoSeed;
import com.expense.service.ExpenseService;
import com.expense.util.ApiResponse;
import com.expense.util.ResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Instant;
import java.util.List;

@WebServlet(urlPatterns = "/api/charts/*")
public class ChartServlet extends HttpServlet {

  private final InMemoryExpenseRepo repo = new InMemoryExpenseRepo();
  private final InMemoryBudgetRepo budgetRepo = new InMemoryBudgetRepo();
  private final DemoSeed seed = new DemoSeed(repo, budgetRepo);
  private final ChartService chartService = new ChartService();

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    seed.seedIfEmpty(username);

    String path = req.getPathInfo(); // /monthly /categories /trend
    if (path == null || path.isBlank() || "/".equals(path)) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
      return;
    }

    Instant from;
    Instant to;
    try {
      from = ExpenseService.parseInstantOrNull(req.getParameter("from"));
      to = ExpenseService.parseInstantOrNull(req.getParameter("to"));
    } catch (IllegalArgumentException e) {
      ResponseUtil.writeJson(
          resp,
          HttpServletResponse.SC_BAD_REQUEST,
          ApiResponse.error("VALIDATION_ERROR", "时间格式不合法，需为ISO-8601（如 2026-01-23T10:00:00Z）"));
      return;
    }

    List<Expense> owned =
        repo.findAll().stream().filter(e -> username.equals(e.getUsername())).toList();

    try {
      switch (path) {
        case "/monthly" -> {
          String category = req.getParameter("category");
          var result = chartService.monthly(owned, from, to, category);
          ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        }
        case "/categories" -> {
          String type = req.getParameter("type");
          int topN = parseInt(req.getParameter("topN"), 8);
          var result = chartService.categories(owned, from, to, type, topN);
          ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        }
        case "/trend" -> {
          String granularity = req.getParameter("granularity");
          String category = req.getParameter("category");
          var result = chartService.trend(owned, from, to, granularity, category);
          ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        }
        case "/budget-summary" -> {
          var budgets = budgetRepo.findByUsername(username);
          var result = chartService.budgetSummary(owned, budgets);
          ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
        }
        default -> ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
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

  private static int parseInt(String v, int def) {
    if (v == null || v.isBlank()) return def;
    try {
      return Integer.parseInt(v);
    } catch (NumberFormatException e) {
      return def;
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

