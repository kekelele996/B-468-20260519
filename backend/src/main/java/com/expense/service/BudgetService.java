package com.expense.service;

import com.expense.entity.Budget;
import com.expense.entity.Expense;
import com.expense.entity.ExpenseType;
import com.expense.repo.BudgetRepo;
import com.expense.repo.ExpenseRepo;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class BudgetService {

  public record BudgetOverview(
      String category,
      BigDecimal budgetAmount,
      BigDecimal spentAmount,
      BigDecimal remainingAmount,
      BigDecimal percentUsed,
      boolean isOverBudget) {}

  public record SetBudgetRequest(String category, BigDecimal amount) {}

  private static final ZoneId ZONE_ID = ZoneId.systemDefault();

  private final BudgetRepo budgetRepo;
  private final ExpenseRepo expenseRepo;

  public BudgetService(BudgetRepo budgetRepo, ExpenseRepo expenseRepo) {
    this.budgetRepo = budgetRepo;
    this.expenseRepo = expenseRepo;
  }

  public Budget setBudget(String username, SetBudgetRequest req) {
    if (req == null) {
      throw new IllegalArgumentException("VALIDATION_ERROR:请求体不能为空");
    }
    String category = req.category() == null ? "" : req.category().trim();
    if (category.isEmpty()) {
      throw new IllegalArgumentException("VALIDATION_ERROR:分类不能为空");
    }
    if (req.amount() == null || req.amount().compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("VALIDATION_ERROR:预算金额不能为负数");
    }

    Optional<Budget> existing = budgetRepo.findAll().stream()
        .filter(b -> Objects.equals(username, b.getUsername()))
        .filter(b -> Objects.equals(category, b.getCategory()))
        .findFirst();

    Budget budget;
    if (existing.isPresent()) {
      budget = existing.get();
      budget.setAmount(req.amount());
      budgetRepo.save(budget);
    } else {
      budget = new Budget();
      budget.setUsername(username);
      budget.setCategory(category);
      budget.setAmount(req.amount());
      budgetRepo.save(budget);
    }
    return budget;
  }

  public List<Budget> listByUser(String username) {
    return budgetRepo.findAll().stream()
        .filter(b -> Objects.equals(username, b.getUsername()))
        .toList();
  }

  public Optional<Budget> getByCategory(String username, String category) {
    return budgetRepo.findAll().stream()
        .filter(b -> Objects.equals(username, b.getUsername()))
        .filter(b -> Objects.equals(category, b.getCategory()))
        .findFirst();
  }

  public boolean deleteByCategory(String username, String category) {
    Optional<Budget> existing = getByCategory(username, category);
    if (existing.isEmpty()) return false;
    return budgetRepo.deleteById(existing.get().getId());
  }

  public List<BudgetOverview> getOverview(String username, Instant monthStart, Instant monthEnd) {
    List<Budget> budgets = listByUser(username);
    List<Expense> expenses = expenseRepo.findAll().stream()
        .filter(e -> Objects.equals(username, e.getUsername()))
        .filter(e -> e.getType() == ExpenseType.expense)
        .filter(e -> e.getOccurredAt() != null)
        .filter(e -> !e.getOccurredAt().isBefore(monthStart))
        .filter(e -> !e.getOccurredAt().isAfter(monthEnd))
        .toList();

    Map<String, BigDecimal> spentByCategory = new HashMap<>();
    for (Expense e : expenses) {
      String cat = e.getCategory() == null ? "" : e.getCategory().trim();
      if (cat.isEmpty()) cat = "其他";
      spentByCategory.put(cat, spentByCategory.getOrDefault(cat, BigDecimal.ZERO).add(e.getAmount()));
    }

    List<BudgetOverview> result = new ArrayList<>();
    for (Budget b : budgets) {
      BigDecimal spent = spentByCategory.getOrDefault(b.getCategory(), BigDecimal.ZERO);
      BigDecimal remaining = b.getAmount().subtract(spent);
      BigDecimal percentUsed = b.getAmount().compareTo(BigDecimal.ZERO) == 0
          ? BigDecimal.ZERO
          : spent.multiply(new BigDecimal("100")).divide(b.getAmount(), 2, java.math.RoundingMode.HALF_UP);
      boolean isOverBudget = remaining.compareTo(BigDecimal.ZERO) < 0;
      result.add(new BudgetOverview(
          b.getCategory(),
          b.getAmount(),
          spent,
          remaining,
          percentUsed,
          isOverBudget));
    }
    return result;
  }

  public static Instant[] getCurrentMonthRange() {
    ZonedDateTime now = ZonedDateTime.now(ZONE_ID);
    ZonedDateTime start = now.withDayOfMonth(1).toLocalDate().atStartOfDay(ZONE_ID);
    ZonedDateTime end = now.withDayOfMonth(now.toLocalDate().lengthOfMonth()).plusDays(1).toLocalDate().atStartOfDay(ZONE_ID).minusNanos(1);
    return new Instant[]{start.toInstant(), end.toInstant()};
  }
}
