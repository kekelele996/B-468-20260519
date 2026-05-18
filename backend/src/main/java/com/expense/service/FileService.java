package com.expense.service;

import com.expense.app.AppConstants;
import com.expense.entity.FileInfo;
import com.expense.repo.FileRepo;
import com.expense.util.FilenameUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public class FileService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
  private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

  private final FileRepo fileRepo;

  public FileService(FileRepo fileRepo) {
    this.fileRepo = fileRepo;
  }

  public FileInfo saveUpload(String username, String originalName, String contentType, long size, InputStream data)
      throws IOException {
    if (size <= 0) {
      throw new IllegalArgumentException("VALIDATION_ERROR:文件为空");
    }
    if (size > MAX_SIZE_BYTES) {
      throw new IllegalArgumentException("FILE_TOO_LARGE:文件过大，最大10MB");
    }

    String safeOriginal = FilenameUtil.sanitizeOriginalName(originalName);
    String ext = FilenameUtil.extensionLower(safeOriginal);
    if (!ALLOWED_EXT.contains(ext)) {
      throw new IllegalArgumentException("UNSUPPORTED_FILE_TYPE:仅支持 jpg/png/webp");
    }

    String storedName = "receipt_" + Instant.now().toEpochMilli() + "_" + Math.abs(safeOriginal.hashCode()) + "." + ext;

    Path dir = Path.of(System.getenv().getOrDefault(AppConstants.UPLOAD_DIR_ENV, AppConstants.DEFAULT_UPLOAD_DIR));
    Files.createDirectories(dir);
    Path target = dir.resolve(storedName).normalize();
    if (!target.startsWith(dir)) {
      throw new IllegalArgumentException("VALIDATION_ERROR:非法文件路径");
    }

    try (InputStream in = data) {
      Files.copy(in, target);
    }

    FileInfo fi = new FileInfo();
    fi.setUsername(username);
    fi.setOriginalName(safeOriginal);
    fi.setStoredName(storedName);
    fi.setMimeType(normalizeContentType(contentType, ext));
    fi.setSize(size);
    fi.setUploadedAt(Instant.now());
    fi.setExpenseId(null);

    return fileRepo.save(fi);
  }

  public Optional<FileInfo> getOwned(String username, long id) {
    return fileRepo.findById(id).filter(f -> username.equals(f.getUsername()));
  }

  public Path resolvePath(FileInfo fi) {
    Path dir = Path.of(System.getenv().getOrDefault(AppConstants.UPLOAD_DIR_ENV, AppConstants.DEFAULT_UPLOAD_DIR));
    return dir.resolve(fi.getStoredName()).normalize();
  }

  public void attachToExpense(FileInfo fi, long expenseId) {
    fi.setExpenseId(expenseId);
    fileRepo.save(fi);
  }

  private static String normalizeContentType(String contentType, String ext) {
    if (contentType != null && !contentType.isBlank()) {
      return contentType.toLowerCase(Locale.ROOT);
    }
    return switch (ext) {
      case "jpg", "jpeg" -> "image/jpeg";
      case "png" -> "image/png";
      case "webp" -> "image/webp";
      default -> "application/octet-stream";
    };
  }
}

