package com.expense.service;

import com.expense.entity.Expense;
import com.expense.entity.ExpenseType;
import com.expense.repo.BudgetRepo;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class BudgetService {

  public record BudgetItem(String category, BigDecimal budget, BigDecimal spent, BigDecimal remaining, BigDecimal usedPercent) {}

  public record BudgetResult(String month, BigDecimal totalBudget, BigDecimal totalSpent, BigDecimal totalRemaining, List<BudgetItem> items) {}

  public record SaveBudgetRequest(String month, List<BudgetCategory> categories) {}

  public record BudgetCategory(String category, BigDecimal budget) {}

  public static final Set<String> INCOME_CATEGORIES = Set.of("工资", "奖金");

  private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

  private final ZoneId zoneId;
  private final BudgetRepo budgetRepo;
  private final ExpenseService expenseService;

  public BudgetService(BudgetRepo budgetRepo, ExpenseService expenseService) {
    this(budgetRepo, expenseService, ZoneId.systemDefault());
  }

  public BudgetService(BudgetRepo budgetRepo, ExpenseService expenseService, ZoneId zoneId) {
    this.budgetRepo = budgetRepo;
    this.expenseService = expenseService;
    this.zoneId = zoneId;
  }

  public BudgetResult getMonthBudget(String username, String monthKey, List<Expense> ownedExpenses) {
    String mKey = normalizeMonthKey(monthKey);
    Map<String, BigDecimal> budgets = budgetRepo.get(username, mKey);
    List<String> categories = expenseService.discoverExpenseCategories(ownedExpenses);
    return buildResult(mKey, budgets, categories, ownedExpenses);
  }

  public BudgetResult saveMonthBudget(String username, SaveBudgetRequest body, List<Expense> ownedExpenses) {
    if (body == null || body.month == null || body.month.isBlank()) {
      throw new IllegalArgumentException("VALIDATION_ERROR:month 不能为空");
    }
    String mKey = normalizeMonthKey(body.month);
    if (!isMonthFormat(mKey)) {
      throw new IllegalArgumentException("VALIDATION_ERROR:month 格式非法，需为 yyyy-MM");
    }
    Map<String, BigDecimal> normalized = new LinkedHashMap<>();
    if (body.categories != null) {
      for (BudgetCategory c : body.categories) {
        if (c == null || c.category == null || c.category.isBlank()) continue;
        if (INCOME_CATEGORIES.contains(c.category.trim())) {
          continue;
        }
        if (c.budget == null) continue;
        if (c.budget.compareTo(BigDecimal.ZERO) < 0) {
          throw new IllegalArgumentException("VALIDATION_ERROR:预算不能为负数");
        }
        normalized.put(c.category.trim(), c.budget);
      }
    }
    budgetRepo.save(username, mKey, normalized);
    List<String> categories = expenseService.discoverExpenseCategories(ownedExpenses);
    return buildResult(mKey, normalized, categories, ownedExpenses);
  }

  private BudgetResult buildResult(
      String mKey,
      Map<String, BigDecimal> budgets,
      List<String> categories,
      List<Expense> expenses) {

    ZonedDateTime start = ZonedDateTime.ofInstant(ZonedDateTime.parse(mKey + "-01T00:00:00Z").toInstant(), zoneId).withDayOfMonth(1).toLocalDate().atStartOfDay(zoneId);
    Instant from = start.toInstant();
    Instant to = start.plusMonths(1).toInstant();

    Map<String, BigDecimal> spentMap = new LinkedHashMap<>();
    for (Expense e : expenses) {
      if (e == null || e.getOccurredAt() == null) continue;
      if (e.getType() != ExpenseType.expense) continue;
      if (e.getOccurredAt().isBefore(from) || !e.getOccurredAt().isBefore(to)) continue;
      String cat = (e.getCategory() == null || e.getCategory().isBlank()) ? "其他" : e.getCategory().trim();
      if (INCOME_CATEGORIES.contains(cat)) continue;
      spentMap.put(cat, spentMap.getOrDefault(cat, BigDecimal.ZERO).add(e.getAmount() == null ? BigDecimal.ZERO : e.getAmount()));
    }

    List<String> orderKeys = new ArrayList<>();
    Set<String> seen = new TreeSet<>();
    if (categories != null) {
      for (String c : categories) {
        if (c == null || c.isBlank()) continue;
        String t = c.trim();
        if (INCOME_CATEGORIES.contains(t)) continue;
        if (seen.add(t)) orderKeys.add(t);
      }
    }
    for (String cat : spentMap.keySet()) {
      if (INCOME_CATEGORIES.contains(cat)) continue;
      if (seen.add(cat)) orderKeys.add(cat);
    }

    BigDecimal totalBudget = BigDecimal.ZERO;
    BigDecimal totalSpent = BigDecimal.ZERO;
    List<BudgetItem> items = new ArrayList<>();
    for (String cat : orderKeys) {
      BigDecimal budget = budgets == null ? BigDecimal.ZERO : budgets.getOrDefault(cat, BigDecimal.ZERO);
      BigDecimal spent = spentMap.getOrDefault(cat, BigDecimal.ZERO);
      BigDecimal remaining = budget.subtract(spent);
      BigDecimal usedPercent = budget.compareTo(BigDecimal.ZERO) <= 0
          ? BigDecimal.ZERO
          : percent(spent, budget);
      items.add(new BudgetItem(cat, budget, spent, remaining, usedPercent));
      totalBudget = totalBudget.add(budget);
      totalSpent = totalSpent.add(spent);
    }
    BigDecimal totalRemaining = totalBudget.subtract(totalSpent);
    return new BudgetResult(mKey, totalBudget, totalSpent, totalRemaining, items);
  }

  private BigDecimal percent(BigDecimal part, BigDecimal total) {
    if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
    return part.multiply(new BigDecimal("100")).divide(total, 4, java.math.RoundingMode.HALF_UP);
  }

  private String normalizeMonthKey(String monthKey) {
    String v = monthKey == null ? null : monthKey.trim();
    if (v == null || v.isBlank()) return currentMonthKey();
    return v;
  }

  private String currentMonthKey() {
    return ZonedDateTime.now(zoneId).format(MONTH_FMT);
  }

  private static boolean isMonthFormat(String s) {
    return s != null && s.matches("\\d{4}-\\d{2}");
  }
}
