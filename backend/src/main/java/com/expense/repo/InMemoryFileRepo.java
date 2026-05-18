package com.expense.repo;

import com.expense.entity.FileInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryFileRepo implements FileRepo {

  @Override
  public FileInfo save(FileInfo fileInfo) {
    if (fileInfo.getId() <= 0) {
      fileInfo.setId(InMemoryStore.nextFileId());
    }
    InMemoryStore.FILES.put(fileInfo.getId(), fileInfo);
    return fileInfo;
  }

  @Override
  public Optional<FileInfo> findById(long id) {
    return Optional.ofNullable(InMemoryStore.FILES.get(id));
  }

  @Override
  public List<FileInfo> findAll() {
    return new ArrayList<>(InMemoryStore.FILES.values());
  }
}

