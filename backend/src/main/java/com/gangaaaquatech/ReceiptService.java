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
        checkName(r);
        r.setCustomerName(r.getCustomerName().trim());

        double balance = r.getTotalAmount();
        if (r.getItems() != null) {
            for (ReceiptItem item : r.getItems()) {
                item.setReceipt(r);
            }
        }
        applyTotals(r, balance);

        r.setReceiptNumber("TMP-" + UUID.randomUUID().toString().substring(0, 8));
        Receipt saved = receiptRepository.save(r);

        saved.setReceiptNumber(String.format("RCP-%05d", saved.getReceiptId()));
        return receiptRepository.save(saved);
    }

    @Transactional
    public Receipt updateReceipt(Integer id, Receipt in) {
        Receipt existing = receiptRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Receipt not found"));

        checkName(in);
        existing.setCustomerName(in.getCustomerName().trim());
        existing.setCustomerPhone(in.getCustomerPhone());
        existing.setCustomerAddress(in.getCustomerAddress());
        existing.setMachineModel(in.getMachineModel());
        existing.setDiscountAmount(in.getDiscountAmount());
        existing.setGstPercentage(in.getGstPercentage());

        // Products replace aagum; payments untouched
        existing.getItems().clear();
        if (in.getItems() != null) {
            for (ReceiptItem item : in.getItems()) {
                item.setItemId(null);
                item.setReceipt(existing);
                existing.getItems().add(item);
            }
        }

        applyTotals(existing, in.getTotalAmount());
        return receiptRepository.save(existing);
    }

    // Items-oda serthu load pannum (transaction-kulla)
    @Transactional(readOnly = true)
    public Receipt loadWithItems(Integer id) {
        Receipt r = receiptRepository.findById(id).orElse(null);
        if (r != null) {
            r.getItems().size(); // lazy load, transaction-kulla
        }
        return r;
    }

    private void checkName(Receipt r) {
        if (r.getCustomerName() == null || r.getCustomerName().trim().isEmpty()) {
            throw new RuntimeException("Please enter customer name");
        }
    }

    private void applyTotals(Receipt r, double balanceBase) {
        double subtotal = 0;

        if (r.getItems() != null && !r.getItems().isEmpty()) {
            for (ReceiptItem item : r.getItems()) {
                if (item.getQuantity() <= 0) {
                    throw new RuntimeException("Invalid product quantity");
                }
                item.setSubtotal(item.getQuantity() * item.getUnitPrice());
                subtotal += item.getSubtotal();
            }
        } else {
            if (balanceBase <= 0) {
                throw new RuntimeException("Please enter balance amount");
            }
            subtotal = balanceBase;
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
    }
}