package com.gangaaaquatech.gangaabilling;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReceiptService {

    @Autowired
    private ReceiptRepository receiptRepository;

    @Transactional
    public Receipt createReceipt(Receipt r) {

        if (r.getCustomerName() == null || r.getCustomerName().trim().isEmpty()) {
            throw new RuntimeException("Please enter customer name");
        }

        if (r.getItems() == null || r.getItems().isEmpty()) {
            throw new RuntimeException("Please add at least one product");
        }

        r.setCustomerName(r.getCustomerName().trim());

        // Item subtotals
        double subtotal = 0;
        for (ReceiptItem item : r.getItems()) {
            if (item.getQuantity() <= 0) {
                throw new RuntimeException("Invalid product quantity");
            }
            item.setSubtotal(item.getQuantity() * item.getUnitPrice());
            item.setReceipt(r);
            subtotal += item.getSubtotal();
        }

        // Discount (optional, 0 na skip)
        double discount = r.getDiscountAmount();
        if (discount < 0 || discount > subtotal) {
            throw new RuntimeException("Invalid discount amount");
        }

        // GST (optional, 0 na skip)
        double gstPct = r.getGstPercentage();
        if (gstPct < 0 || gstPct > 100) {
            throw new RuntimeException("Invalid GST percentage");
        }

        double taxable = subtotal - discount;
        double gst = taxable * gstPct / 100;

        r.setSubtotal(subtotal);
        r.setGstAmount(gst);
        r.setTotalAmount(taxable + gst);

        // Temporary unique value first, then RCP number from ID
        r.setReceiptNumber("TMP-" + UUID.randomUUID().toString().substring(0, 8));
        Receipt saved = receiptRepository.save(r);

        saved.setReceiptNumber(String.format("RCP-%05d", saved.getReceiptId()));
        return receiptRepository.save(saved);
    }
}