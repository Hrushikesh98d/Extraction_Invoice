package com.example.Extraction.controller;

import com.example.Extraction.service.FileStorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Path;

@Controller
public class PreviewController {

  private final FileStorageService storage;

  public PreviewController(FileStorageService storage) {
    this.storage = storage;
  }

  @GetMapping("/uploads/{id}/{name}")
  public ResponseEntity<FileSystemResource> serve(@PathVariable String id, @PathVariable String name) {
    String token = id + "/" + name;
    Path path = storage.resolve(token);
    File f = path.toFile();
    if (!f.exists()) return ResponseEntity.notFound().build();

    String lower = name.toLowerCase();
    MediaType mt =
        lower.endsWith(".pdf") ? MediaType.APPLICATION_PDF :
        (lower.matches(".*\\.(png|jpe?g|gif|bmp|tiff?)$") ? MediaType.IMAGE_JPEG :
         MediaType.APPLICATION_OCTET_STREAM);

    return ResponseEntity.ok()
        .contentType(mt)
        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + name + "\"")
        .body(new FileSystemResource(f));
  }
}
