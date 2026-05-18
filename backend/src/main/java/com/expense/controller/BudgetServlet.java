package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.entity.Expense;
import com.expense.repo.BudgetRepo;
import com.expense.repo.InMemoryBudgetRepo;
import com.expense.repo.InMemoryExpenseRepo;
import com.expense.service.AuthService;
import com.expense.service.BudgetService;
import com.expense.service.DemoSeed;
import com.expense.service.ExpenseService;
import com.expense.service.FileService;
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
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = "/api/budgets/*")
public class BudgetServlet extends HttpServlet {

  private final InMemoryExpenseRepo expenseRepo = new InMemoryExpenseRepo();
  private final BudgetRepo budgetRepo = new InMemoryBudgetRepo();
  private final ExpenseService expenseService = new ExpenseService(expenseRepo, new FileService(new com.expense.repo.InMemoryFileRepo()));
  private final BudgetService budgetService = new BudgetService(budgetRepo, expenseService);
  private final DemoSeed seed = new DemoSeed(expenseRepo);

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    seed.seedIfEmpty(username);

    String path = req.getPathInfo();
    String month = req.getParameter("month");
    if (month == null || month.isBlank()) {
      month = null;
    }

    if (path == null || "/" .equals(path) || path.isEmpty()) {
      handleList(req, resp, username, month);
      return;
    }

    ResponseUtil.writeJson(
        resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
  }

  @Override
  protected void doPut(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo();
    if (path == null || "/" .equals(path) || path.isEmpty()) {
      handleSave(req, resp, username);
      return;
    }
    ResponseUtil.writeJson(
        resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
  }

  private void handleList(HttpServletRequest req, HttpServletResponse resp, String username, String month)
      throws IOException {
    List<Expense> owned =
        expenseRepo.findAll().stream().filter(e -> username.equals(e.getUsername())).toList();

    BudgetService.BudgetResult result = budgetService.getMonthBudget(username, month, owned);
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
  }

  private void handleSave(HttpServletRequest req, HttpServletResponse resp, String username)
      throws IOException {
    try {
      BudgetService.SaveBudgetRequest body = JsonUtil.readJson(req, BudgetService.SaveBudgetRequest.class);
      List<Expense> owned =
          expenseRepo.findAll().stream().filter(e -> username.equals(e.getUsername())).toList();

      BudgetService.BudgetResult result = budgetService.saveMonthBudget(username, body, owned);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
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
    } catch (IOException e) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "请求体格式错误"));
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
