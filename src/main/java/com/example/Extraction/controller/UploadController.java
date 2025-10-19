package com.example.Extraction.controller;

import com.example.Extraction.model.InvoiceData;
import com.example.Extraction.service.EmailService;
import com.example.Extraction.service.FileStorageService;
import com.example.Extraction.service.OpenAIService;
import com.example.Extraction.service.TextExtractService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class UploadController {

  private final TextExtractService textSvc;
  private final OpenAIService aiSvc;
  private final EmailService emailSvc;
  private final FileStorageService storage;

  public UploadController(TextExtractService textSvc,
                          OpenAIService aiSvc,
                          EmailService emailSvc,
                          FileStorageService storage) {
    this.textSvc = textSvc;
    this.aiSvc = aiSvc;
    this.emailSvc = emailSvc;
    this.storage = storage;
  }

  @GetMapping("/")
  public String index() { return "index"; }

  @PostMapping("/extract")
  public String extract(@RequestParam("file") MultipartFile file, Model model) throws Exception {
    String fileToken = storage.save(file);        // keep for preview
    String text = textSvc.extractText(file);      // text from file (pdf/doc/img)
    InvoiceData data = aiSvc.extractInvoiceFields(text);

    model.addAttribute("data", data);
    model.addAttribute("filename", file.getOriginalFilename());
    model.addAttribute("fileToken", fileToken);
    return "result";
  }

  @PostMapping("/email")
  public String email(
      @RequestParam("invoiceNumber") String invoiceNumber,
      @RequestParam("invoiceDate") String invoiceDate,
      @RequestParam("supplierName") String supplierName,
      @RequestParam("supplierAddress") String supplierAddress,
      @RequestParam("customerName") String customerName,
      @RequestParam("customerAddress") String customerAddress,
      @RequestParam("itemDescription") String itemDescription,
      @RequestParam("quantity") String quantity,
      @RequestParam("unitPrice") String unitPrice,
      @RequestParam("totalAmount") String totalAmount,
      @RequestParam(value = "filename", required = false) String filename,
      @RequestParam(value = "fileToken", required = false) String fileToken,
      Model model) {

    InvoiceData data = new InvoiceData();
    data.invoiceNumber   = invoiceNumber;
    data.invoiceDate     = invoiceDate;
    data.supplierName    = supplierName;
    data.supplierAddress = supplierAddress;
    data.customerName    = customerName;
    data.customerAddress = customerAddress;
    data.itemDescription = itemDescription;
    data.quantity        = quantity;
    data.unitPrice       = unitPrice;
    data.totalAmount     = totalAmount;

    emailSvc.sendReport(data);

    model.addAttribute("data", data);
    model.addAttribute("sent", true);
    model.addAttribute("filename", filename);
    model.addAttribute("fileToken", fileToken);
    return "result";
  }
}
