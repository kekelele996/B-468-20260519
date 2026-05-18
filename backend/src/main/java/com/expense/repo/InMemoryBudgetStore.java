package com.expense.repo;

import java.util.Map;

public final class InMemoryBudgetStore {
  private InMemoryBudgetStore() {}

  static final Map<String, Map<String, java.math.BigDecimal>> BUDGETS = new java.util.concurrent.ConcurrentHashMap<>();

  public static Map<String, java.math.BigDecimal> getBudgets(String username, String monthKey) {
    if (username == null || monthKey == null) return java.util.Map.of();
    String key = username.trim() + ":" + monthKey.trim();
    Map<String, java.math.BigDecimal> m = BUDGETS.get(key);
    if (m == null) return java.util.Map.of();
    return new java.util.LinkedHashMap<>(m);
  }

  public static void setBudgets(String username, String monthKey, Map<String, java.math.BigDecimal> budgets) {
    if (username == null || monthKey == null) return;
    if (budgets == null) return;
    String key = username.trim() + ":" + monthKey.trim();
    Map<String, java.math.BigDecimal> normalized = new java.util.LinkedHashMap<>();
    for (Map.Entry<String, java.math.BigDecimal> e : budgets.entrySet()) {
      if (e.getKey() == null || e.getKey().isBlank()) continue;
      java.math.BigDecimal val = e.getValue();
      if (val == null) continue;
      normalized.put(e.getKey().trim(), val);
    }
    BUDGETS.put(key, normalized);
  }
}
