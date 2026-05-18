package com.expense.repo;

import com.expense.entity.Expense;
import com.expense.entity.FileInfo;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryStore {
  private InMemoryStore() {}

  private static final AtomicLong EXPENSE_ID = new AtomicLong(1000);
  private static final AtomicLong FILE_ID = new AtomicLong(5000);

  static final Map<Long, Expense> EXPENSES = new ConcurrentHashMap<>();
  static final Map<Long, FileInfo> FILES = new ConcurrentHashMap<>();

  public static long nextExpenseId() {
    return EXPENSE_ID.incrementAndGet();
  }

  public static long nextFileId() {
    return FILE_ID.incrementAndGet();
  }
}

