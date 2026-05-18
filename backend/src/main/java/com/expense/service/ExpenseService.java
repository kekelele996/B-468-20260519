package com.expense.service;

import com.expense.entity.Expense;
import com.expense.entity.ExpenseType;
import com.expense.repo.ExpenseRepo;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class ExpenseService {

  public record CreateExpenseRequest(
      BigDecimal amount,
      String type,
      String category,
      String description,
      String occurredAt,
      Long receiptFileId) {}

  public record PageResult<T>(List<T> items, int page, int pageSize, long total) {}

  private final ExpenseRepo repo;
  private final FileService fileService;

  public ExpenseService(ExpenseRepo repo, FileService fileService) {
    this.repo = repo;
    this.fileService = fileService;
  }

  public Expense create(String username, CreateExpenseRequest req) {
    if (req == null) {
      throw new IllegalArgumentException("VALIDATION_ERROR:请求体不能为空");
    }
    if (req.amount() == null || req.amount().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("VALIDATION_ERROR:金额必须为正数");
    }
    ExpenseType type = parseType(req.type());
    String category = safeTrim(req.category());
    if (category.isEmpty()) {
      throw new IllegalArgumentException("VALIDATION_ERROR:分类不能为空");
    }
    String desc = req.description() == null ? null : req.description().trim();

    Instant occurredAt = parseOccurredAt(req.occurredAt());

    Expense e = new Expense();
    e.setUsername(username);
    e.setAmount(req.amount());
    e.setType(type);
    e.setCategory(category);
    e.setDescription(desc);
    e.setOccurredAt(occurredAt);
    e.setReceiptFileId(req.receiptFileId());
    Expense saved = repo.save(e);

    if (req.receiptFileId() != null) {
      var fiOpt = fileService.getOwned(username, req.receiptFileId());
      if (fiOpt.isEmpty()) {
        throw new IllegalArgumentException("VALIDATION_ERROR:凭证文件不存在");
      }
      fileService.attachToExpense(fiOpt.get(), saved.getId());
    }

    return saved;
  }

  public Optional<Expense> getOwned(String username, long id) {
    return repo.findById(id).filter(e -> Objects.equals(username, e.getUsername()));
  }

  public boolean deleteOwned(String username, long id) {
    Optional<Expense> e = getOwned(username, id);
    if (e.isEmpty()) return false;
    return repo.deleteById(id);
  }

  public PageResult<Expense> listOwned(
      String username,
      Instant from,
      Instant to,
      String type,
      String category,
      String keyword,
      int page,
      int pageSize,
      String sortBy,
      String order) {

    final ExpenseType parsedType =
        (type != null && !type.isBlank()) ? parseType(type) : null;
    String cat = category == null ? null : category.trim();
    String kw = keyword == null ? null : keyword.trim().toLowerCase(Locale.ROOT);

    List<Expense> filtered =
        repo.findAll().stream()
            .filter(e -> Objects.equals(username, e.getUsername()))
            .filter(
                e -> {
                  if (from != null && e.getOccurredAt() != null && e.getOccurredAt().isBefore(from))
                    return false;
                  if (to != null && e.getOccurredAt() != null && e.getOccurredAt().isAfter(to))
                    return false;
                  return true;
                })
            .filter(e -> parsedType == null || e.getType() == parsedType)
            .filter(e -> cat == null || cat.isEmpty() || Objects.equals(cat, e.getCategory()))
            .filter(
                e -> {
                  if (kw == null || kw.isEmpty()) return true;
                  String d = e.getDescription() == null ? "" : e.getDescription().toLowerCase(Locale.ROOT);
                  return d.contains(kw);
                })
            .collect(Collectors.toList());

    long total = filtered.size();

    Comparator<Expense> cmp =
        "amount".equalsIgnoreCase(sortBy)
            ? Comparator.comparing(Expense::getAmount)
            : Comparator.comparing(Expense::getOccurredAt);

    if ("desc".equalsIgnoreCase(order)) {
      cmp = cmp.reversed();
    }
    filtered.sort(cmp);

    int safePage = Math.max(1, page);
    int safePageSize = Math.min(100, Math.max(1, pageSize));
    int fromIdx = (safePage - 1) * safePageSize;
    int toIdx = Math.min(filtered.size(), fromIdx + safePageSize);
    List<Expense> items = fromIdx >= filtered.size() ? List.of() : filtered.subList(fromIdx, toIdx);

    return new PageResult<>(items, safePage, safePageSize, total);
  }

  public static Instant parseInstantOrNull(String value) {
    if (value == null || value.isBlank()) return null;
    try {
      return Instant.parse(value.trim());
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("VALIDATION_ERROR:时间格式不合法，需为ISO-8601（如 2026-01-23T10:00:00Z）");
    }
  }

  private static String safeTrim(String s) {
    return s == null ? "" : s.trim();
  }

  private static ExpenseType parseType(String type) {
    String t = safeTrim(type).toLowerCase(Locale.ROOT);
    if ("income".equals(t)) return ExpenseType.income;
    if ("expense".equals(t)) return ExpenseType.expense;
    throw new IllegalArgumentException("VALIDATION_ERROR:type 必须为 income 或 expense");
  }

  private static Instant parseOccurredAt(String occurredAt) {
    Instant parsed = parseInstantOrNull(occurredAt);
    return parsed != null ? parsed : Instant.now();
  }

  public List<String> discoverExpenseCategories(List<Expense> expenses) {
    Set<String> excluded = Set.of("工资", "奖金");
    Map<String, Object> map = new LinkedHashMap<>();
    for (Expense e : (expenses == null ? List.of() : expenses)) {
      if (e == null || e.getCategory() == null) continue;
      String t = e.getCategory().trim();
      if (t.isEmpty() || excluded.contains(t)) continue;
      map.put(t, null);
    }
    return new ArrayList<>(map.keySet());
  }
}

