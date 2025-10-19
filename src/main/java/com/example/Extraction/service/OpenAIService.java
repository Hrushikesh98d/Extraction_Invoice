package com.example.Extraction.service;

import com.example.Extraction.model.InvoiceData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
public class OpenAIService {

  @Value("${openai.api.key:}")
  private String apiKey;

  private final ObjectMapper mapper = new ObjectMapper();

public InvoiceData extractInvoiceFields(String plainText) throws Exception {
  String prompt = """
You are an invoice parser and translator. Text may be in Telugu/Hindi/English and may come from tables.

Return ONLY valid JSON with exactly these keys:
invoiceNumber, invoiceDate, supplierName, supplierAddress, customerName, customerAddress, itemDescription, quantity, unitPrice, totalAmount

Rules:
- Translate all values to English.
- If numbers have ₹, commas, or non-Latin numerals, normalize to Western digits.
- If there is a line-item table, set itemDescription, quantity, unitPrice from the first item row.
- If a field is missing, use an empty string.
- Examples of label synonyms:
  • Telugu: పరిమాణం -> quantity, యూనిట్ ధర -> unit price, మొత్తం -> total amount
  • Hindi: मात्रा -> quantity, इकाई मूल्य -> unit price, कुल -> total amount

Text:
""" + plainText;


    // Build JSON body via ObjectNode/ArrayNode
    ObjectNode body = mapper.createObjectNode();
    body.put("model", "gpt-4-1106-preview");

    ArrayNode messages = mapper.createArrayNode();
    ObjectNode sys = mapper.createObjectNode();
    sys.put("role", "system");
    sys.put("content", "Return JSON only.");
    ObjectNode usr = mapper.createObjectNode();
    usr.put("role", "user");
    usr.put("content", prompt);
    messages.add(sys);
    messages.add(usr);

    body.set("messages", messages);
    body.put("temperature", 0.1);

    HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create("https://api.openai.com/v1/chat/completions"))
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
        .build();

    HttpClient client = HttpClient.newHttpClient();
    HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
    if (resp.statusCode() >= 300) {
      throw new RuntimeException("OpenAI error: " + resp.statusCode() + " -> " + resp.body());
    }

    JsonNode root = mapper.readTree(resp.body());
    String content = root.path("choices").get(0).path("message").path("content").asText("{}");
    // strip code fences if present
    content = content.replaceAll("^```json\\s*|\\s*```$", "").trim();

    return mapper.readValue(content, InvoiceData.class);
  }
}
