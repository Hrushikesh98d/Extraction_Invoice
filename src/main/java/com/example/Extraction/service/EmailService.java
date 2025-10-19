package com.example.Extraction.service;

import com.example.Extraction.model.InvoiceData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;          // <- make sure this import exists
import org.springframework.mail.javamail.JavaMailSender; // <- and this
import org.springframework.stereotype.Service;

@Service
public class EmailService {

  private final JavaMailSender mailSender;

  @Value("${app.report.to:dandgehrushikesh@gmail.com}")
  private String reportTo;

  public EmailService(JavaMailSender mailSender) {
    this.mailSender = mailSender;
  }

  public void sendReport(InvoiceData data) {
    StringBuilder sb = new StringBuilder();
    sb.append("Invoice Number: ").append(n(data.invoiceNumber)).append("\n")
      .append("Invoice Date: ").append(n(data.invoiceDate)).append("\n")
      .append("Supplier Name: ").append(n(data.supplierName)).append("\n")
      .append("Supplier Address: ").append(n(data.supplierAddress)).append("\n")
      .append("Customer Name: ").append(n(data.customerName)).append("\n")
      .append("Customer Address: ").append(n(data.customerAddress)).append("\n")
      .append("Item Description: ").append(n(data.itemDescription)).append("\n")
      .append("Quantity: ").append(n(data.quantity)).append("\n")
      .append("Unit Price: ").append(n(data.unitPrice)).append("\n")
      .append("Total Amount: ").append(n(data.totalAmount)).append("\n");

    SimpleMailMessage msg = new SimpleMailMessage();
    msg.setTo(reportTo);
    msg.setSubject("Invoice Extraction Report");
    msg.setText(sb.toString());
    mailSender.send(msg);
  }

  private String n(String s) { return s == null ? "" : s; }
}
