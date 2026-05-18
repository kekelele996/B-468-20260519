package com.expense.filter;

import com.expense.app.AppConstants;
import com.expense.util.ApiResponse;
import com.expense.util.ResponseUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter("/api/*")
public class AuthFilter implements Filter {

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    HttpServletResponse resp = (HttpServletResponse) response;

    String path = req.getRequestURI();
    if (path.startsWith(req.getContextPath() + "/api/auth/login")
        || path.startsWith(req.getContextPath() + "/api/auth/status")) {
      chain.doFilter(request, response);
      return;
    }

    HttpSession session = req.getSession(false);
    Object user = session == null ? null : session.getAttribute(AppConstants.SESSION_USER);
    if (user == null) {
      ResponseUtil.writeJson(
          resp,
          HttpServletResponse.SC_UNAUTHORIZED,
          ApiResponse.error("UNAUTHORIZED", "请先登录"));
      return;
    }

    chain.doFilter(request, response);
  }
}

