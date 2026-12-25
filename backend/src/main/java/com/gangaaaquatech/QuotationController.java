package com.gangaaaquatech.gangaabilling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/quotations")
public class QuotationController {

    // Customer paarkura page URL (Vercel frontend)
    private static final String VIEW_URL = "https://gangaabill-frontend.vercel.app/quote-view.html?t=";

    @Autowired
    private QuotationService quotationService;

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private QuotationSmsService quotationSmsService;

    // CREATE QUOTATION
    @PostMapping
    public Quotation create(@RequestBody Quotation q) {
        return quotationService.createQuotation(q);
    }

    // GET ALL QUOTATIONS
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAll() {
        try {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Quotation q : quotationRepository.findAll()) {
                result.add(toMap(q));
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> err = new HashMap<>();
            err.put("message", "Load failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    // GET ONE QUOTATION
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOne(@PathVariable Integer id) {
        return quotationRepository.findById(id)
                .<ResponseEntity<?>>map(q -> ResponseEntity.ok(toMap(q)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Quotation not found")));
    }

    // PUBLIC: customer link-la irundhu quotation paarkka
    @GetMapping("/public/{token}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getPublic(@PathVariable String token) {
        return quotationRepository.findByShareToken(token)
                .<ResponseEntity<?>>map(q -> ResponseEntity.ok(toMap(q)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Quotation not found")));
    }

    // SEND QUOTATION SMS
    @PostMapping("/{id}/sms")
    public ResponseEntity<?> sendSms(@PathVariable Integer id) {
        Quotation q = quotationRepository.findById(id).orElse(null);

        if (q == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Quotation not found"));
        }

        try {
            if (q.getShareToken() == null) {
                q.setShareToken(UUID.randomUUID().toString().replace("-", ""));
                quotationRepository.save(q);
            }

            quotationSmsService.sendQuotationSms(q, VIEW_URL + q.getShareToken());
            return ResponseEntity.ok(Map.of("message", "SMS sent"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", String.valueOf(e.getMessage())));
        }
    }
        // DELETE QUOTATION
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteQuotation(@PathVariable Integer id) {
        if (!quotationRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Quotation not found"));
        }
        quotationRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }

    // Entity -> plain map
    private Map<String, Object> toMap(Quotation q) {
        Map<String, Object> m = new HashMap<>();
        m.put("quotationId", q.getQuotationId());
        m.put("quotationNumber", q.getQuotationNumber());
        m.put("customerName", q.getCustomerName());
        m.put("customerPhone", q.getCustomerPhone());
        m.put("customerAddress", q.getCustomerAddress());
        m.put("quotationDate", q.getQuotationDate() == null ? null : q.getQuotationDate().toString());
        m.put("subtotal", q.getSubtotal());
        m.put("discountAmount", q.getDiscountAmount());
        m.put("gstPercentage", q.getGstPercentage());
        m.put("gstAmount", q.getGstAmount());
        m.put("totalAmount", q.getTotalAmount());

        List<Map<String, Object>> items = new ArrayList<>();
        if (q.getItems() != null) {
            for (QuotationItem i : q.getItems()) {
                Map<String, Object> im = new HashMap<>();
                im.put("itemId", i.getItemId());
                im.put("productName", i.getProductName());
                im.put("unitPrice", i.getUnitPrice());
                im.put("quantity", i.getQuantity());
                im.put("subtotal", i.getSubtotal());
                items.add(im);
            }
        }
        m.put("items", items);
        return m;
    }
}