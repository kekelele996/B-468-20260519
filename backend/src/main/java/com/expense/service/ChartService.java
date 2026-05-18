package com.expense.service;

import com.expense.entity.Budget;
import com.expense.entity.Expense;
import com.expense.entity.ExpenseType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ChartService {

  public record MonthlyResult(List<String> months, List<BigDecimal> income, List<BigDecimal> expense) {}

  public record CategoryItem(String category, BigDecimal amount, BigDecimal percent) {}

  public record CategoryResult(String type, BigDecimal total, List<CategoryItem> items) {}

  public record TrendSeries(String name, List<BigDecimal> data) {}

  public record TrendResult(List<String> points, List<TrendSeries> series) {}

  public record BudgetSummaryItem(
      String category,
      BigDecimal budgetLimit,
      BigDecimal spent,
      BigDecimal remaining,
      boolean overBudget) {}

  public record BudgetSummaryResult(List<BudgetSummaryItem> items) {}

  private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
  private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

  private final ZoneId zoneId;

  public ChartService() {
    this(ZoneId.systemDefault());
  }

  public ChartService(ZoneId zoneId) {
    this.zoneId = zoneId;
  }

  public MonthlyResult monthly(List<Expense> expenses, Instant from, Instant to, String category) {
    Map<String, BigDecimal> incomeByMonth = new LinkedHashMap<>();
    Map<String, BigDecimal> expenseByMonth = new LinkedHashMap<>();

    List<Expense> filtered = filter(expenses, from, to, null, category);
    if (filtered.isEmpty()) {
      return new MonthlyResult(List.of(), List.of(), List.of());
    }

    List<String> months = enumerateMonths(fromOrMin(filtered, from), toOrMax(filtered, to));
    for (String m : months) {
      incomeByMonth.put(m, BigDecimal.ZERO);
      expenseByMonth.put(m, BigDecimal.ZERO);
    }

    for (Expense e : filtered) {
      String month = toMonthKey(e.getOccurredAt());
      if (!incomeByMonth.containsKey(month)) continue;
      if (e.getType() == ExpenseType.income) {
        incomeByMonth.put(month, incomeByMonth.get(month).add(e.getAmount()));
      } else {
        expenseByMonth.put(month, expenseByMonth.get(month).add(e.getAmount()));
      }
    }

    return new MonthlyResult(
        months, new ArrayList<>(incomeByMonth.values()), new ArrayList<>(expenseByMonth.values()));
  }

  public CategoryResult categories(
      List<Expense> expenses, Instant from, Instant to, String type, int topN) {
    ExpenseType t =
        (type == null || type.isBlank())
            ? ExpenseType.expense
            : ("income".equalsIgnoreCase(type) ? ExpenseType.income : ExpenseType.expense);

    List<Expense> filtered = filter(expenses, from, to, t, null);
    Map<String, BigDecimal> sums = new LinkedHashMap<>();
    for (Expense e : filtered) {
      String cat = (e.getCategory() == null || e.getCategory().isBlank()) ? "其他" : e.getCategory().trim();
      sums.put(cat, sums.getOrDefault(cat, BigDecimal.ZERO).add(e.getAmount()));
    }

    BigDecimal total = sums.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    if (total.compareTo(BigDecimal.ZERO) == 0) {
      return new CategoryResult(t.name(), BigDecimal.ZERO, List.of());
    }

    List<Map.Entry<String, BigDecimal>> sorted =
        sums.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .collect(Collectors.toList());

    int n = Math.max(1, topN);
    List<CategoryItem> items = new ArrayList<>();
    BigDecimal other = BigDecimal.ZERO;
    for (int i = 0; i < sorted.size(); i++) {
      var ent = sorted.get(i);
      if (i < n) {
        items.add(new CategoryItem(ent.getKey(), ent.getValue(), percent(ent.getValue(), total)));
      } else {
        other = other.add(ent.getValue());
      }
    }
    if (other.compareTo(BigDecimal.ZERO) > 0) {
      items.add(new CategoryItem("其他", other, percent(other, total)));
    }

    return new CategoryResult(t.name(), total, items);
  }

  public TrendResult trend(
      List<Expense> expenses,
      Instant from,
      Instant to,
      String granularity,
      String category) {
    String g = granularity == null ? "day" : granularity.trim().toLowerCase(Locale.ROOT);
    if (!List.of("day", "month").contains(g)) {
      throw new IllegalArgumentException("VALIDATION_ERROR:granularity 仅支持 day 或 month");
    }

    List<Expense> filtered = filter(expenses, from, to, null, category);
    if (filtered.isEmpty()) {
      return new TrendResult(List.of(), List.of(new TrendSeries("income", List.of()), new TrendSeries("expense", List.of())));
    }

    Instant start = fromOrMin(filtered, from);
    Instant end = toOrMax(filtered, to);
    List<String> points = "month".equals(g) ? enumerateMonths(start, end) : enumerateDays(start, end);

    Map<String, BigDecimal> income = new LinkedHashMap<>();
    Map<String, BigDecimal> expense = new LinkedHashMap<>();
    for (String p : points) {
      income.put(p, BigDecimal.ZERO);
      expense.put(p, BigDecimal.ZERO);
    }

    for (Expense e : filtered) {
      String key = "month".equals(g) ? toMonthKey(e.getOccurredAt()) : toDayKey(e.getOccurredAt());
      if (!income.containsKey(key)) continue;
      if (e.getType() == ExpenseType.income) {
        income.put(key, income.get(key).add(e.getAmount()));
      } else {
        expense.put(key, expense.get(key).add(e.getAmount()));
      }
    }

    return new TrendResult(
        points,
        List.of(new TrendSeries("income", new ArrayList<>(income.values())),
            new TrendSeries("expense", new ArrayList<>(expense.values()))));
  }

  public BudgetSummaryResult budgetSummary(List<Expense> expenses, List<Budget> budgets) {
    ZonedDateTime now = ZonedDateTime.now(zoneId);
    Instant monthStart = now.withDayOfMonth(1).toLocalDate().atStartOfDay(zoneId).toInstant();
    Instant monthEnd = now.plusMonths(1).withDayOfMonth(1).toLocalDate().atStartOfDay(zoneId).toInstant();

    Map<String, BigDecimal> spentByCategory = new LinkedHashMap<>();
    for (Expense e : expenses) {
      if (e.getType() != ExpenseType.expense) continue;
      if (e.getOccurredAt() == null) continue;
      if (e.getOccurredAt().isBefore(monthStart) || !e.getOccurredAt().isBefore(monthEnd)) continue;
      String cat = (e.getCategory() == null || e.getCategory().isBlank()) ? "其他" : e.getCategory().trim();
      spentByCategory.put(cat, spentByCategory.getOrDefault(cat, BigDecimal.ZERO).add(e.getAmount()));
    }

    List<BudgetSummaryItem> items = new ArrayList<>();
    for (Budget b : budgets) {
      String cat = b.getCategory() == null ? "" : b.getCategory().trim();
      BigDecimal spent = spentByCategory.getOrDefault(cat, BigDecimal.ZERO);
      BigDecimal remaining = b.getMonthlyLimit().subtract(spent);
      boolean overBudget = remaining.compareTo(BigDecimal.ZERO) < 0;
      items.add(new BudgetSummaryItem(cat, b.getMonthlyLimit(), spent, remaining, overBudget));
    }

    return new BudgetSummaryResult(items);
  }

  private List<Expense> filter(List<Expense> expenses, Instant from, Instant to, ExpenseType type, String category) {
    return expenses.stream()
        .filter(e -> e.getOccurredAt() != null)
        .filter(e -> from == null || !e.getOccurredAt().isBefore(from))
        .filter(e -> to == null || !e.getOccurredAt().isAfter(to))
        .filter(e -> type == null || e.getType() == type)
        .filter(e -> category == null || category.isBlank() || Objects.equals(category.trim(), e.getCategory()))
        .collect(Collectors.toList());
  }

  private Instant fromOrMin(List<Expense> filtered, Instant from) {
    if (from != null) return from;
    return filtered.stream().map(Expense::getOccurredAt).min(Comparator.naturalOrder()).orElse(Instant.now());
  }

  private Instant toOrMax(List<Expense> filtered, Instant to) {
    if (to != null) return to;
    return filtered.stream().map(Expense::getOccurredAt).max(Comparator.naturalOrder()).orElse(Instant.now());
  }

  private String toMonthKey(Instant t) {
    return ZonedDateTime.ofInstant(t, zoneId).format(MONTH_FMT);
  }

  private String toDayKey(Instant t) {
    return ZonedDateTime.ofInstant(t, zoneId).format(DAY_FMT);
  }

  private List<String> enumerateMonths(Instant from, Instant to) {
    ZonedDateTime start = ZonedDateTime.ofInstant(from, zoneId).withDayOfMonth(1).toLocalDate().atStartOfDay(zoneId);
    ZonedDateTime end = ZonedDateTime.ofInstant(to, zoneId).withDayOfMonth(1).toLocalDate().atStartOfDay(zoneId);
    List<String> out = new ArrayList<>();
    ZonedDateTime cur = start;
    while (!cur.isAfter(end)) {
      out.add(cur.format(MONTH_FMT));
      cur = cur.plusMonths(1);
    }
    return out;
  }

  private List<String> enumerateDays(Instant from, Instant to) {
    ZonedDateTime start = ZonedDateTime.ofInstant(from, zoneId).toLocalDate().atStartOfDay(zoneId);
    ZonedDateTime end = ZonedDateTime.ofInstant(to, zoneId).toLocalDate().atStartOfDay(zoneId);
    List<String> out = new ArrayList<>();
    ZonedDateTime cur = start;
    while (!cur.isAfter(end)) {
      out.add(cur.format(DAY_FMT));
      cur = cur.plusDays(1);
    }
    return out;
  }

  private BigDecimal percent(BigDecimal part, BigDecimal total) {
    if (total.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
    // 4 decimals percent, e.g. 12.3456
    return part.multiply(new BigDecimal("100")).divide(total, 4, java.math.RoundingMode.HALF_UP);
  }
}

