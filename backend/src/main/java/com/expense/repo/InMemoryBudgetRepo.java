package com.expense.repo;

import com.expense.entity.Budget;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryBudgetRepo implements BudgetRepo {

  @Override
  public Budget save(Budget budget) {
    if (budget.getId() == 0) {
      budget.setId(InMemoryStore.nextBudgetId());
    }
    InMemoryStore.BUDGETS.put(budget.getId(), budget);
    return budget;
  }

  @Override
  public Optional<Budget> findById(long id) {
    return Optional.ofNullable(InMemoryStore.BUDGETS.get(id));
  }

  @Override
  public List<Budget> findAll() {
    return new ArrayList<>(InMemoryStore.BUDGETS.values());
  }

  @Override
  public boolean deleteById(long id) {
    return InMemoryStore.BUDGETS.remove(id) != null;
  }
}
