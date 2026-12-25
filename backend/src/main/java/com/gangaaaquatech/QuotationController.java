package com.gangaaaquatech.gangaabilling;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/quotations")
public class QuotationController {

    @Autowired
    private QuotationService quotationService;

    @Autowired
    private QuotationRepository quotationRepository;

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
}