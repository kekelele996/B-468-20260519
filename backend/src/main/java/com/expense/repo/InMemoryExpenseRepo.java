package com.expense.repo;

import com.expense.entity.Expense;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryExpenseRepo implements ExpenseRepo {

  @Override
  public Expense save(Expense expense) {
    if (expense.getId() <= 0) {
      expense.setId(InMemoryStore.nextExpenseId());
    }
    InMemoryStore.EXPENSES.put(expense.getId(), expense);
    return expense;
  }

  @Override
  public Optional<Expense> findById(long id) {
    return Optional.ofNullable(InMemoryStore.EXPENSES.get(id));
  }

  @Override
  public boolean deleteById(long id) {
    return InMemoryStore.EXPENSES.remove(id) != null;
  }

  @Override
  public List<Expense> findAll() {
    return new ArrayList<>(InMemoryStore.EXPENSES.values());
  }
}

