package com.expense.entity;

import java.math.BigDecimal;
import java.time.Instant;

public class Expense {
  private long id;
  private String username;
  private BigDecimal amount;
  private ExpenseType type;
  private String category;
  private String description;
  private Instant occurredAt;
  private Long receiptFileId;

  public long getId() {
    return id;
  }

  public void setId(long id) {
    this.id = id;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public ExpenseType getType() {
    return type;
  }

  public void setType(ExpenseType type) {
    this.type = type;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public void setOccurredAt(Instant occurredAt) {
    this.occurredAt = occurredAt;
  }

  public Long getReceiptFileId() {
    return receiptFileId;
  }

  public void setReceiptFileId(Long receiptFileId) {
    this.receiptFileId = receiptFileId;
  }
}

