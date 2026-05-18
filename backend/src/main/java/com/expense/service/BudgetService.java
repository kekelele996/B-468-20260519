package com.expense.service;

import com.expense.entity.Budget;
import com.expense.repo.BudgetRepo;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class BudgetService {

  public record SetBudgetRequest(String category, BigDecimal monthlyLimit) {}

  private final BudgetRepo repo;

  public BudgetService(BudgetRepo repo) {
    this.repo = repo;
  }

  public Budget set(String username, SetBudgetRequest req) {
    if (req == null) {
      throw new IllegalArgumentException("VALIDATION_ERROR:请求体不能为空");
    }
    String category = req.category() == null ? "" : req.category().trim();
    if (category.isEmpty()) {
      throw new IllegalArgumentException("VALIDATION_ERROR:分类不能为空");
    }
    if (req.monthlyLimit() == null || req.monthlyLimit().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("VALIDATION_ERROR:预算金额必须为正数");
    }

    Optional<Budget> existing = repo.findByUsernameAndCategory(username, category);
    Budget budget;
    if (existing.isPresent()) {
      budget = existing.get();
      budget.setMonthlyLimit(req.monthlyLimit());
    } else {
      budget = new Budget();
      budget.setUsername(username);
      budget.setCategory(category);
      budget.setMonthlyLimit(req.monthlyLimit());
    }
    return repo.save(budget);
  }

  public List<Budget> listByUser(String username) {
    return repo.findByUsername(username);
  }

  public Optional<Budget> getOwned(String username, long id) {
    return repo.findById(id).filter(b -> Objects.equals(username, b.getUsername()));
  }

  public boolean deleteOwned(String username, long id) {
    Optional<Budget> b = getOwned(username, id);
    if (b.isEmpty()) return false;
    return repo.deleteById(id);
  }
}
