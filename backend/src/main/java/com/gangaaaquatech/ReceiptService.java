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
        r.setCustomerName(r.getCustomerName().trim());

        boolean hasItems = r.getItems() != null && !r.getItems().isEmpty();
        double subtotal = 0;

        if (hasItems) {
            for (ReceiptItem item : r.getItems()) {
                if (item.getQuantity() <= 0) {
                    throw new RuntimeException("Invalid product quantity");
                }
                item.setSubtotal(item.getQuantity() * item.getUnitPrice());
                item.setReceipt(r);
                subtotal += item.getSubtotal();
            }
        } else {
            // No product: balance amount is the bill amount
            if (r.getTotalAmount() <= 0) {
                throw new RuntimeException("Please enter balance amount");
            }
            subtotal = r.getTotalAmount();
            r.setDiscountAmount(0);
            r.setGstPercentage(0);
        }

        double discount = r.getDiscountAmount();
        if (discount < 0 || discount > subtotal) {
            throw new RuntimeException("Invalid discount amount");
        }

        double gstPct = r.getGstPercentage();
        if (gstPct < 0 || gstPct > 100) {
            throw new RuntimeException("Invalid GST percentage");
        }

        double taxable = subtotal - discount;
        double gst = taxable * gstPct / 100;

        r.setSubtotal(subtotal);
        r.setGstAmount(gst);
        r.setTotalAmount(taxable + gst);

        r.setReceiptNumber("TMP-" + UUID.randomUUID().toString().substring(0, 8));
        Receipt saved = receiptRepository.save(r);

        saved.setReceiptNumber(String.format("RCP-%05d", saved.getReceiptId()));
        return receiptRepository.save(saved);
    }
}