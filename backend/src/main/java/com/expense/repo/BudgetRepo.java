package com.expense.repo;

import java.math.BigDecimal;
import java.util.Map;

public interface BudgetRepo {
  Map<String, BigDecimal> get(String username, String monthKey);

  Map<String, BigDecimal> save(String username, String monthKey, Map<String, BigDecimal> budgets);
}
