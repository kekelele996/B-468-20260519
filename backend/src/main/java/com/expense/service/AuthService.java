package com.expense.service;

import com.expense.app.AppConstants;

public class AuthService {

  public record UserView(String username) {}

  public boolean validateCredentials(String username, String password) {
    String expectedUser =
        System.getenv().getOrDefault(AppConstants.ENV_DEMO_USERNAME, AppConstants.DEFAULT_USERNAME);
    String expectedPass =
        System.getenv().getOrDefault(AppConstants.ENV_DEMO_PASSWORD, AppConstants.DEFAULT_PASSWORD);
    return expectedUser.equals(username) && expectedPass.equals(password);
  }

  public UserView buildUserView(String username) {
    return new UserView(username);
  }
}

