package com.expense.repo;

import com.expense.entity.Expense;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepo {
  Expense save(Expense expense);

  Optional<Expense> findById(long id);

  boolean deleteById(long id);

  List<Expense> findAll();
}

