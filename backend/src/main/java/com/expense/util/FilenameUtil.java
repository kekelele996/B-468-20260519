package com.expense.util;

import java.util.Locale;

public final class FilenameUtil {
  private FilenameUtil() {}

  public static String sanitizeOriginalName(String original) {
    if (original == null) return "file";
    String s = original.replace('\\', '/');
    int idx = s.lastIndexOf('/');
    if (idx >= 0) s = s.substring(idx + 1);
    s = s.trim();
    if (s.isEmpty()) return "file";
    // keep it simple: remove control chars
    s = s.replaceAll("[\\p{Cntrl}]", "");
    return s.isEmpty() ? "file" : s;
  }

  public static String extensionLower(String filename) {
    String f = sanitizeOriginalName(filename);
    int dot = f.lastIndexOf('.');
    if (dot < 0 || dot == f.length() - 1) return "";
    return f.substring(dot + 1).toLowerCase(Locale.ROOT);
  }
}

