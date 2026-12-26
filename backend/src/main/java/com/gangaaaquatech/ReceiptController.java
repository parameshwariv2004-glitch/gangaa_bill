package com.gangaaaquatech.gangaabilling;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/receipts")
public class ReceiptController {

    @Autowired
    private ReceiptService receiptService;

    @Autowired
    private ReceiptRepository receiptRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    // CREATE RECEIPT
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Receipt r) {
        try {
            Receipt saved = receiptService.createReceipt(r);
            return getOneInternal(saved.getReceiptId());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", String.valueOf(e.getMessage())));
        } catch (Exception e) {
            e.printStackTrace();
            Throwable root = e;
            while (root.getCause() != null) root = root.getCause();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", root.getClass().getSimpleName() + ": " + String.valueOf(root.getMessage())));
        }
    }

    // UPDATE RECEIPT (details, products, discount, GST; payments stay)
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Receipt r) {
        try {
            receiptService.updateReceipt(id, r);
            return getOneInternal(id);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", String.valueOf(e.getMessage())));
        }
    }

    // LIST ALL RECEIPTS (with paid and balance)
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAll() {
        try {
            Map<Integer, Double> paidMap = new HashMap<>();
            for (Payment p : paymentRepository.findAll()) {
                if (p.getReceiptId() == null) continue;
                paidMap.merge(p.getReceiptId(), p.getAmount(), Double::sum);
            }

            List<Map<String, Object>> result = new ArrayList<>();
            for (Receipt r : receiptRepository.findAll()) {
                double paid = paidMap.getOrDefault(r.getReceiptId(), 0.0);
                Map<String, Object> m = new HashMap<>();
                m.put("receiptId", r.getReceiptId());
                m.put("receiptNumber", r.getReceiptNumber());
                m.put("customerName", r.getCustomerName());
                m.put("customerPhone", r.getCustomerPhone() == null ? "" : r.getCustomerPhone());
                m.put("machineModel", r.getMachineModel() == null ? "" : r.getMachineModel());
                m.put("receiptDate", r.getReceiptDate() == null ? "" : r.getReceiptDate().toString());
                m.put("totalAmount", r.getTotalAmount());
                m.put("totalPaid", paid);
                m.put("balance", r.getTotalAmount() - paid);
                result.add(m);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Load failed: " + e.getMessage()));
        }
    }

    // GET ONE RECEIPT (with items and payments)
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOne(@PathVariable Integer id) {
        return getOneInternal(id);
    }

    // DELETE RECEIPT (payments-um delete aagum)
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        if (!receiptRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Receipt not found"));
        }
        for (Payment p : paymentRepository.findAll()) {
            if (id.equals(p.getReceiptId())) {
                paymentRepository.delete(p);
            }
        }
        receiptRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }

    // ADD ADVANCE PAYMENT TO RECEIPT
    @PostMapping("/{id}/payments")
    @Transactional
    public ResponseEntity<?> addPayment(@PathVariable Integer id, @RequestBody Payment payment) {
        if (!receiptRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Receipt not found"));
        }
        if (payment.getAmount() <= 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Amount must be more than 0"));
        }
        payment.setPaymentId(null);
        payment.setReceiptId(id);
        payment.setQuotationId(null);
        payment.setPaidOn(LocalDateTime.now());
        paymentRepository.save(payment);
        return getOneInternal(id);
    }

    // Shared: receipt JSON with items, payments, totals and balance
    public ResponseEntity<?> getOneInternal(Integer id) {
        Receipt r = receiptRepository.findById(id).orElse(null);
        if (r == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Receipt not found"));
        }

        List<Map<String, Object>> itemList = new ArrayList<>();
        if (r.getItems() != null) {
            for (ReceiptItem i : r.getItems()) {
                Map<String, Object> im = new HashMap<>();
                im.put("productId", i.getProductId());
                im.put("productName", i.getProductName());
                im.put("quantity", i.getQuantity());
                im.put("unitPrice", i.getUnitPrice());
                im.put("subtotal", i.getSubtotal());
                itemList.add(im);
            }
        }

        double totalPaid = 0;
        List<Map<String, Object>> paymentList = new ArrayList<>();
        for (Payment p : paymentRepository.findAll()) {
            if (!id.equals(p.getReceiptId())) continue;
            totalPaid += p.getAmount();
            Map<String, Object> pm = new HashMap<>();
            pm.put("amount", p.getAmount());
            pm.put("paymentMode", p.getPaymentMode() == null ? "" : p.getPaymentMode());
            pm.put("note", p.getNote() == null ? "" : p.getNote());
            pm.put("paidOn", p.getPaidOn() == null ? "" : p.getPaidOn().toString());
            paymentList.add(pm);
        }

        Map<String, Object> out = new HashMap<>();
        out.put("receiptId", r.getReceiptId());
        out.put("receiptNumber", r.getReceiptNumber());
        out.put("customerName", r.getCustomerName());
        out.put("customerPhone", r.getCustomerPhone() == null ? "" : r.getCustomerPhone());
        out.put("customerAddress", r.getCustomerAddress() == null ? "" : r.getCustomerAddress());
        out.put("machineModel", r.getMachineModel() == null ? "" : r.getMachineModel());
        out.put("receiptDate", r.getReceiptDate() == null ? "" : r.getReceiptDate().toString());
        out.put("items", itemList);
        out.put("subtotal", r.getSubtotal());
        out.put("discountAmount", r.getDiscountAmount());
        out.put("gstPercentage", r.getGstPercentage());
        out.put("gstAmount", r.getGstAmount());
        out.put("totalAmount", r.getTotalAmount());
        out.put("payments", paymentList);
        out.put("totalPaid", totalPaid);
        out.put("balance", r.getTotalAmount() - totalPaid);

        return ResponseEntity.ok(out);
    }
}