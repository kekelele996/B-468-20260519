package com.expense.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public final class ResponseUtil {
  private ResponseUtil() {}

  private static final ObjectMapper MAPPER = JsonUtil.mapper();

  public static void writeJson(HttpServletResponse resp, int status, Object body)
      throws IOException {
    resp.setStatus(status);
    resp.setCharacterEncoding("UTF-8");
    resp.setContentType("application/json;charset=UTF-8");
    MAPPER.writeValue(resp.getOutputStream(), body);
  }
}

