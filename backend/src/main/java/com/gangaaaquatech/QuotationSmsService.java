package com.gangaaaquatech.gangaabilling;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class QuotationSmsService {

    @Value("${MSG91_AUTHKEY:}")
    private String authKey;

    @Value("${MSG91_TEMPLATE_ID:}")
    private String templateId;

    // link: customer click panna open aagura quotation page URL
    public void sendQuotationSms(Quotation q, String link) throws Exception {

        if (authKey.isBlank() || templateId.isBlank()) {
            throw new RuntimeException("SMS settings not configured on server");
        }

        String phone = q.getCustomerPhone() == null ? "" : q.getCustomerPhone().replaceAll("\\D", "");
        if (phone.length() != 10) {
            throw new RuntimeException("Customer phone number is missing or invalid");
        }

        // VAR1 = quotation number, VAR2 = total, VAR3 = link
        String body = String.format(
            "{\"template_id\":\"%s\",\"short_url\":\"0\",\"recipients\":[{\"mobiles\":\"91%s\",\"VAR1\":\"%s\",\"VAR2\":\"%.2f\",\"VAR3\":\"%s\"}]}",
            templateId, phone, q.getQuotationNumber(), q.getTotalAmount(), link);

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