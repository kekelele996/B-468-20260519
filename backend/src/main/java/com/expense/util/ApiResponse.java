package com.expense.util;

public class ApiResponse<T> {
  private boolean ok;
  private String code;
  private String message;
  private T data;

  public static <T> ApiResponse<T> success(T data) {
    ApiResponse<T> res = new ApiResponse<>();
    res.ok = true;
    res.data = data;
    return res;
  }

  public static <T> ApiResponse<T> error(String code, String message) {
    ApiResponse<T> res = new ApiResponse<>();
    res.ok = false;
    res.code = code;
    res.message = message;
    return res;
  }

  public boolean isOk() {
    return ok;
  }

  public void setOk(boolean ok) {
    this.ok = ok;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public T getData() {
    return data;
  }

  public void setData(T data) {
    this.data = data;
  }
}

