package com.expense.repo;

import com.expense.entity.FileInfo;
import java.util.List;
import java.util.Optional;

public interface FileRepo {
  FileInfo save(FileInfo fileInfo);

  Optional<FileInfo> findById(long id);

  List<FileInfo> findAll();
}

