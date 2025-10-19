package com.example.Extraction.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class FileStorageService {
  private final Path root = Paths.get(System.getProperty("java.io.tmpdir"), "invoice-uploads");

  public FileStorageService() throws IOException {
    Files.createDirectories(root);
  }

  /** Saves the file and returns a token like "uuid/Filename.ext". */
  public String save(MultipartFile file) throws IOException {
    String id = UUID.randomUUID().toString();
    String safe = (file.getOriginalFilename() == null ? "upload"
        : file.getOriginalFilename().replaceAll("[^\\w.\\-]", "_"));
    Path dir = root.resolve(id);
    Files.createDirectories(dir);
    Path dest = dir.resolve(safe);
    Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
    return id + "/" + safe;
  }

  public Path resolve(String token) {
    return root.resolve(token);
  }
}
