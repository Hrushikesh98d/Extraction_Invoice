package com.example.Extraction.service;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

@Service
public class TextExtractService {

  private static final Logger log = LoggerFactory.getLogger(TextExtractService.class);

  private final Path tessdataPath;
  private final String configuredLangs; // normalized to "eng+hin+tel"

  public TextExtractService(
      @Value("${tesseract.datapath:}") String datapathProp,
      @Value("${tesseract.langs:eng}") String langsProp) {

    // Default to Homebrew path if not provided
    String dp = (datapathProp == null || datapathProp.isBlank())
        ? "/opt/homebrew/opt/tesseract/share/tessdata"
        : datapathProp;

    this.tessdataPath = Paths.get(dp);
    if (!Files.isDirectory(this.tessdataPath)) {
      throw new IllegalStateException("tesseract.datapath not a directory: " + dp);
    }

    this.configuredLangs = normalizeLangs(langsProp);
    log.info("Tesseract configured: datapath='{}', langs='{}'", this.tessdataPath, this.configuredLangs);
  }

  private static String normalizeLangs(String langsProp) {
    if (langsProp == null || langsProp.isBlank()) return "eng";
    return langsProp.replace(",", "+").replace(" ", "");
  }

  /** Use only languages that actually exist in tessdata, fallback to 'eng' if none. */
  private String effectiveLangs() {
    String[] langs = this.configuredLangs.split("\\+");
    StringBuilder keep = new StringBuilder();
    for (String lang : langs) {
      Path f = this.tessdataPath.resolve(lang + ".traineddata");
      if (Files.exists(f)) {
        if (keep.length() > 0) keep.append('+');
        keep.append(lang);
      } else {
        log.warn("Missing '{}' in tessdata: {}", lang + ".traineddata", this.tessdataPath);
      }
    }
    String eff = keep.length() > 0 ? keep.toString() : "eng";
    if (!eff.equals(this.configuredLangs)) {
      log.warn("Using effective langs '{}'", eff);
    }
    return eff;
  }

  private String ocrImage(BufferedImage img) throws TesseractException {
    Tesseract tess = new Tesseract();
    tess.setDatapath(this.tessdataPath.toString());
    tess.setLanguage(effectiveLangs()); // e.g., "eng+hin+tel"
    return tess.doOCR(img);
  }

  public String extractText(MultipartFile file) throws Exception {
    String name = file.getOriginalFilename() == null ? "" :
        file.getOriginalFilename().toLowerCase(Locale.ROOT);
    String ct = file.getContentType() == null ? "" :
        file.getContentType().toLowerCase(Locale.ROOT);

    // PDF
    if (ct.contains("pdf") || name.endsWith(".pdf")) {
      return pdfText(file);
    }

    // DOCX
    if (name.endsWith(".docx")) {
      return docxText(file);
    }

    // Image (png/jpg/jpeg/bmp/tif/tiff and generic image/*)
    if (ct.startsWith("image") || name.matches(".*\\.(png|jpg|jpeg|bmp|tif|tiff)$")) {
      try (InputStream in = file.getInputStream()) {
        BufferedImage img = ImageIO.read(in);
        if (img == null) throw new IllegalArgumentException("Unsupported image format or empty image");
        return ocrImage(img);
      } catch (TesseractException e) {
        throw new RuntimeException("OCR failed: " + e.getMessage(), e);
      }
    }

 
    return new String(file.getBytes(), StandardCharsets.UTF_8);
  }



  private String pdfText(MultipartFile file) throws Exception {
    try (PDDocument doc = PDDocument.load(file.getInputStream())) {
      // 1) Try embedded text first
      PDFTextStripper stripper = new PDFTextStripper();
      String text = stripper.getText(doc);
      String compact = text == null ? "" : text.replaceAll("\\s+", " ").trim();
      if (compact.length() > 50) {
        return text.trim();
      }

     
      PDFRenderer renderer = new PDFRenderer(doc);
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < doc.getNumberOfPages(); i++) {
        BufferedImage img = renderer.renderImageWithDPI(i, 300);
        try {
          sb.append(ocrImage(img)).append("\n");
        } catch (TesseractException e) {
          log.warn("OCR failed for PDF page {}: {}", i, e.getMessage());
        }
      }
      return sb.toString().trim();
    }
  }

  private String docxText(MultipartFile file) throws Exception {
    try (XWPFDocument doc = new XWPFDocument(file.getInputStream())) {
      StringBuilder sb = new StringBuilder();


      doc.getParagraphs().forEach(p -> {
        String t = p.getText();
        if (t != null && !t.isBlank()) sb.append(t).append("\n");
      });

 
      doc.getTables().forEach(t ->
          t.getRows().forEach(r ->
              r.getTableCells().forEach(c -> {
                String cell = c.getText();
                if (cell != null && !cell.isBlank()) sb.append(cell).append(" ");
              }))
      );

      return sb.toString().replaceAll("[ \t]+", " ").trim();
    }
  }
}
