package com.gangaaaquatech.gangaabilling;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class QuotationSmsService {

    // Render Environment Variables-la set pannanum
    @Value("${MSG91_AUTHKEY:}")
    private String authKey;

    @Value("${MSG91_TEMPLATE_ID:}")
    private String templateId;

    public void sendQuotationSms(Quotation q) throws Exception {

        if (authKey.isBlank() || templateId.isBlank()) {
            throw new RuntimeException("SMS settings not configured on server");
        }

        String phone = q.getCustomerPhone() == null ? "" : q.getCustomerPhone().replaceAll("\\D", "");
        if (phone.length() != 10) {
            throw new RuntimeException("Customer phone number is missing or invalid");
        }

        // Template variables: VAR1 = quotation number, VAR2 = total amount
        String body = String.format(
            "{\"template_id\":\"%s\",\"short_url\":\"0\",\"recipients\":[{\"mobiles\":\"91%s\",\"VAR1\":\"%s\",\"VAR2\":\"%.2f\"}]}",
            templateId, phone, q.getQuotationNumber(), q.getTotalAmount());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://control.msg91.com/api/v5/flow/"))
                .header("Content-Type", "application/json")
                .header("authkey", authKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 300) {
            throw new RuntimeException("SMS failed: " + response.body());
        }
    }
}