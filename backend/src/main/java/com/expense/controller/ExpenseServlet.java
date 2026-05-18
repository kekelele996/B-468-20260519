package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.entity.Expense;
import com.expense.repo.InMemoryBudgetRepo;
import com.expense.repo.InMemoryExpenseRepo;
import com.expense.repo.InMemoryFileRepo;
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
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@WebServlet(urlPatterns = "/api/expenses/*")
public class ExpenseServlet extends HttpServlet {

  private final InMemoryExpenseRepo repo = new InMemoryExpenseRepo();
  private final FileService fileService = new FileService(new InMemoryFileRepo());
  private final ExpenseService service = new ExpenseService(repo, fileService);
  private final DemoSeed seed = new DemoSeed(repo, new InMemoryBudgetRepo());

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    seed.seedIfEmpty(username);

    String path = req.getPathInfo();
    if (path == null || "/".equals(path) || path.isEmpty()) {
      handleList(req, resp, username);
    } else {
      long id = parseId(path);
      Optional<Expense> e = service.getOwned(username, id);
      if (e.isEmpty()) {
        ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "记录不存在"));
        return;
      }
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(e.get()));
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    try {
      ExpenseService.CreateExpenseRequest body =
          JsonUtil.readJson(req, ExpenseService.CreateExpenseRequest.class);
      Expense created = service.create(username, body);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success(created));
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
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "记录不存在"));
      return;
    }
    ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(Map.of()));
  }

  private void handleList(HttpServletRequest req, HttpServletResponse resp, String username)
      throws IOException {
    Instant from = ExpenseService.parseInstantOrNull(req.getParameter("from"));
    Instant to = ExpenseService.parseInstantOrNull(req.getParameter("to"));
    String type = req.getParameter("type");
    String category = req.getParameter("category");
    String keyword = req.getParameter("keyword");
    int page = parseInt(req.getParameter("page"), 1);
    int pageSize = parseInt(req.getParameter("pageSize"), 10);
    String sortBy = defaultIfBlank(req.getParameter("sortBy"), "occurredAt");
    String order = defaultIfBlank(req.getParameter("order"), "desc");

    try {
      ExpenseService.PageResult<Expense> result =
          service.listOwned(username, from, to, type, category, keyword, page, pageSize, sortBy, order);
      ResponseUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(result));
    } catch (IllegalArgumentException e) {
      writeValidation(resp, e.getMessage());
    }
  }

  private static String currentUsername(HttpServletRequest req) {
    HttpSession session = req.getSession(false);
    Object user = session == null ? null : session.getAttribute(AppConstants.SESSION_USER);
    if (user instanceof com.expense.service.AuthService.UserView uv) {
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

  private static int parseInt(String v, int def) {
    if (v == null || v.isBlank()) return def;
    try {
      return Integer.parseInt(v);
    } catch (NumberFormatException e) {
      return def;
    }
  }

  private static String defaultIfBlank(String v, String def) {
    return (v == null || v.isBlank()) ? def : v;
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

