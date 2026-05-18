package com.expense.repo;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class InMemoryBudgetRepo implements BudgetRepo {

  @Override
  public Map<String, BigDecimal> get(String username, String monthKey) {
    return new LinkedHashMap<>(InMemoryBudgetStore.getBudgets(username, monthKey));
  }

  @Override
  public Map<String, BigDecimal> save(String username, String monthKey, Map<String, BigDecimal> budgets) {
    InMemoryBudgetStore.setBudgets(username, monthKey, budgets);
    return get(username, monthKey);
  }
}
