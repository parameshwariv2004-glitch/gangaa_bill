package com.gangaaaquatech.gangaabilling;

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

        // Calculate item subtotals
        double subtotal = 0;
        for (QuotationItem item : q.getItems()) {
            item.setSubtotal(item.getQuantity() * item.getUnitPrice());
            item.setQuotation(q);
            subtotal += item.getSubtotal();
        }

        // Discount, GST and total
        double discount = q.getDiscountAmount();
        if (discount < 0 || discount > subtotal) {
            throw new RuntimeException("Invalid discount amount");
        }

        double taxable = subtotal - discount;
        double gst = taxable * q.getGstPercentage() / 100;

        q.setSubtotal(subtotal);
        q.setGstAmount(gst);
        q.setTotalAmount(taxable + gst);

        // First save to get the generated ID
        Quotation saved = quotationRepository.save(q);

        // Then set the quotation number from the ID
        saved.setQuotationNumber(String.format("QUO-%05d", saved.getQuotationId()));

        return quotationRepository.save(saved);
    }
}