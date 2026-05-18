package com.expense.service;

import com.expense.entity.ExpenseType;
import com.expense.repo.BudgetRepo;
import com.expense.repo.ExpenseRepo;
import java.math.BigDecimal;
import java.time.Instant;

public class DemoSeed {

  private final ExpenseRepo repo;
  private final BudgetRepo budgetRepo;

  public DemoSeed(ExpenseRepo repo) {
    this.repo = repo;
    this.budgetRepo = null;
  }

  public DemoSeed(ExpenseRepo repo, BudgetRepo budgetRepo) {
    this.repo = repo;
    this.budgetRepo = budgetRepo;
  }

  public void seedIfEmpty(String username) {
    if (!repo.findAll().isEmpty()) return;

    ExpenseService svc = new ExpenseService(repo, new FileService(new com.expense.repo.InMemoryFileRepo()));
    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("12000.00"),
            ExpenseType.income.name(),
            "工资",
            "本月工资",
            Instant.now().minusSeconds(5L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("11800.00"),
            ExpenseType.income.name(),
            "工资",
            "上月工资",
            Instant.now().minusSeconds(35L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("5000.00"),
            ExpenseType.income.name(),
            "奖金",
            "季度绩效奖金",
            Instant.now().minusSeconds(60L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("45.50"),
            ExpenseType.expense.name(),
            "餐饮",
            "工作日午饭",
            Instant.now().minusSeconds(3L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("32.80"),
            ExpenseType.expense.name(),
            "餐饮",
            "周末晚饭",
            Instant.now().minusSeconds(10L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("16.00"),
            ExpenseType.expense.name(),
            "交通",
            "地铁上下班",
            Instant.now().minusSeconds(2L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("120.00"),
            ExpenseType.expense.name(),
            "交通",
            "网约车",
            Instant.now().minusSeconds(15L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("2800.00"),
            ExpenseType.expense.name(),
            "住房",
            "房租",
            Instant.now().minusSeconds(25L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("120.00"),
            ExpenseType.expense.name(),
            "娱乐",
            "电影+饮料",
            Instant.now().minusSeconds(8L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("300.00"),
            ExpenseType.expense.name(),
            "其他",
            "网购",
            Instant.now().minusSeconds(18L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("11500.00"),
            ExpenseType.income.name(),
            "工资",
            "两个月前工资",
            Instant.now().minusSeconds(65L * 24 * 3600).toString(),
            null));

    svc.create(
        username,
        new ExpenseService.CreateExpenseRequest(
            new BigDecimal("2600.00"),
            ExpenseType.expense.name(),
            "住房",
            "两个月前房租",
            Instant.now().minusSeconds(70L * 24 * 3600).toString(),
            null));

    seedBudgets(username);
  }

  private void seedBudgets(String username) {
    if (budgetRepo == null) return;
    if (!budgetRepo.findByUsername(username).isEmpty()) return;

    BudgetService budgetSvc = new BudgetService(budgetRepo);
    budgetSvc.set(username, new BudgetService.SetBudgetRequest("餐饮", new BigDecimal("2000")));
    budgetSvc.set(username, new BudgetService.SetBudgetRequest("交通", new BigDecimal("500")));
    budgetSvc.set(username, new BudgetService.SetBudgetRequest("住房", new BigDecimal("3000")));
    budgetSvc.set(username, new BudgetService.SetBudgetRequest("娱乐", new BigDecimal("500")));
    budgetSvc.set(username, new BudgetService.SetBudgetRequest("其他", new BigDecimal("800")));
  }
}
