package com.gangaaaquatech.gangaabilling;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/quotations")
public class QuotationController {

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
    public List<Quotation> getAll() {
        return quotationRepository.findAll();
    }

    // GET ONE QUOTATION
    @GetMapping("/{id}")
    public Quotation getOne(@PathVariable Integer id) {
        return quotationRepository.findById(id).orElse(null);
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
            quotationSmsService.sendQuotationSms(q);
            return ResponseEntity.ok(Map.of("message", "SMS sent"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", e.getMessage()));
        }
    }
}