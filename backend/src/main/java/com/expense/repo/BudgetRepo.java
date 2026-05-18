package com.expense.repo;

import com.expense.entity.Budget;
import java.util.List;
import java.util.Optional;

public interface BudgetRepo {
  Budget save(Budget budget);

  Optional<Budget> findById(long id);

  List<Budget> findByUsername(String username);

  Optional<Budget> findByUsernameAndCategory(String username, String category);

  boolean deleteById(long id);
}
