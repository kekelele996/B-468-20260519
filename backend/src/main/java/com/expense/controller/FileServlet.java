package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.repo.InMemoryExpenseRepo;
import com.expense.repo.InMemoryFileRepo;
import com.expense.service.AuthService;
import com.expense.service.FileService;
import com.expense.util.ApiResponse;
import com.expense.util.FilenameUtil;
import com.expense.util.ResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@WebServlet(urlPatterns = "/api/files/*")
public class FileServlet extends HttpServlet {

  private final FileService fileService = new FileService(new InMemoryFileRepo());
  private final InMemoryExpenseRepo expenseRepo = new InMemoryExpenseRepo();

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);
    String path = req.getPathInfo(); // /{id}/download
    if (path == null || path.isBlank()) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
      return;
    }

    String raw = path.startsWith("/") ? path.substring(1) : path;
    String[] parts = raw.split("/");
    if (parts.length < 2 || !"download".equals(parts[1])) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "未知路径"));
      return;
    }

    long id;
    try {
      id = Long.parseLong(parts[0]);
    } catch (NumberFormatException e) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "非法文件id"));
      return;
    }

    Optional<com.expense.entity.FileInfo> fiOpt = fileService.getOwned(username, id);
    if (fiOpt.isEmpty()) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "文件不存在"));
      return;
    }
    var fi = fiOpt.get();

    // 若文件已关联到某条记录，则要求该记录也归属于当前用户
    if (fi.getExpenseId() != null) {
      boolean owned =
          expenseRepo
              .findById(fi.getExpenseId())
              .filter(e -> username.equals(e.getUsername()))
              .isPresent();
      if (!owned) {
        ResponseUtil.writeJson(
            resp, HttpServletResponse.SC_FORBIDDEN, ApiResponse.error("FORBIDDEN", "无权访问该文件"));
        return;
      }
    }

    Path p = fileService.resolvePath(fi);
    if (!Files.exists(p)) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("NOT_FOUND", "文件已丢失"));
      return;
    }

    String downloadName = FilenameUtil.sanitizeOriginalName(fi.getOriginalName());
    String encoded = URLEncoder.encode(downloadName, StandardCharsets.UTF_8);
    resp.setStatus(HttpServletResponse.SC_OK);
    resp.setContentType(fi.getMimeType() == null ? "application/octet-stream" : fi.getMimeType());
    resp.setHeader("Content-Length", String.valueOf(fi.getSize()));
    resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);

    try (OutputStream out = resp.getOutputStream()) {
      Files.copy(p, out);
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

