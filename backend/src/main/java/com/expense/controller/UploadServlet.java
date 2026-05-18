package com.expense.controller;

import com.expense.app.AppConstants;
import com.expense.repo.InMemoryFileRepo;
import com.expense.service.AuthService;
import com.expense.service.FileService;
import com.expense.util.ApiResponse;
import com.expense.util.ResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = "/api/upload")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 10L * 1024 * 1024,
    maxRequestSize = 12L * 1024 * 1024)
public class UploadServlet extends HttpServlet {

  private final FileService fileService = new FileService(new InMemoryFileRepo());

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
      throws ServletException, IOException {
    String username = currentUsername(req);

    Part filePart;
    try {
      filePart = req.getPart("file");
    } catch (IllegalStateException e) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, ApiResponse.error("FILE_TOO_LARGE", "文件过大"));
      return;
    }

    if (filePart == null) {
      ResponseUtil.writeJson(
          resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("VALIDATION_ERROR", "缺少文件字段 file"));
      return;
    }

    try {
      var fi =
          fileService.saveUpload(
              username,
              filePart.getSubmittedFileName(),
              filePart.getContentType(),
              filePart.getSize(),
              filePart.getInputStream());

      ResponseUtil.writeJson(
          resp,
          HttpServletResponse.SC_OK,
          ApiResponse.success(
              Map.of(
                  "fileId",
                  fi.getId(),
                  "originalName",
                  fi.getOriginalName(),
                  "size",
                  fi.getSize(),
                  "mimeType",
                  fi.getMimeType(),
                  "downloadUrl",
                  "/api/files/" + fi.getId() + "/download")));
    } catch (IllegalArgumentException e) {
      String msg = e.getMessage();
      String code = "VALIDATION_ERROR";
      String message = msg;
      if (msg != null && msg.contains(":")) {
        String[] parts = msg.split(":", 2);
        code = parts[0];
        message = parts[1];
      }
      int status =
          "FILE_TOO_LARGE".equals(code)
              ? HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
              : HttpServletResponse.SC_BAD_REQUEST;
      ResponseUtil.writeJson(resp, status, ApiResponse.error(code, message));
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

