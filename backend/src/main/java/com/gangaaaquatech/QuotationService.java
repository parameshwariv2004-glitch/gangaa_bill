package com.gangaaaquatech.gangaabilling;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuotationService {

    @Autowired
    private QuotationRepository quotationRepository;

    @Transactional
    public Quotation createQuotation(Quotation q) {

        if (q.getCustomerName() == null || q.getCustomerName().trim().isEmpty()) {
            throw new RuntimeException("Please enter customer name");
        }

        if (q.getItems() == null || q.getItems().isEmpty()) {
            throw new RuntimeException("Please add at least one item");
        }

        q.setCustomerName(q.getCustomerName().trim());

        double subtotal = 0;
        for (QuotationItem item : q.getItems()) {
            item.setSubtotal(item.getQuantity() * item.getUnitPrice());
            item.setQuotation(q);
            subtotal += item.getSubtotal();
        }

        double discount = q.getDiscountAmount();
        if (discount < 0 || discount > subtotal) {
            throw new RuntimeException("Invalid discount amount");
        }

        double taxable = subtotal - discount;
        double gst = taxable * q.getGstPercentage() / 100;

        q.setSubtotal(subtotal);
        q.setGstAmount(gst);
        q.setTotalAmount(taxable + gst);

        // Public link-kaaga random token
        q.setShareToken(UUID.randomUUID().toString().replace("-", ""));

        Quotation saved = quotationRepository.save(q);
        saved.setQuotationNumber(String.format("QUO-%05d", saved.getQuotationId()));

        return quotationRepository.save(saved);
    }
}