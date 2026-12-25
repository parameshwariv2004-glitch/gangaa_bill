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
@RequestMapping("/payments")
public class PaymentController {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private QuotationRepository quotationRepository;

    // ADD ADVANCE PAYMENT, then return receipt data
    @PostMapping("/quotation/{quotationId}")
    public ResponseEntity<?> addPayment(@PathVariable Integer quotationId,
                                        @RequestBody Payment payment) {

        if (!quotationRepository.existsById(quotationId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Quotation not found"));
        }

        if (payment.getAmount() <= 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Amount must be more than 0"));
        }

        payment.setPaymentId(null);
        payment.setQuotationId(quotationId);
        payment.setPaidOn(LocalDateTime.now());
        paymentRepository.save(payment);

        return getReceipt(quotationId);
    }

    // GET RECEIPT DATA (quotation + items + payments + balance)
    @GetMapping("/quotation/{quotationId}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getReceipt(@PathVariable Integer quotationId) {

        Quotation q = quotationRepository.findById(quotationId).orElse(null);
        if (q == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Quotation not found"));
        }

        List<Payment> payments = paymentRepository.findByQuotationIdOrderByPaidOnAsc(quotationId);

        double totalPaid = 0;
        List<Map<String, Object>> paymentList = new ArrayList<>();
        for (Payment p : payments) {
            totalPaid += p.getAmount();
            Map<String, Object> pm = new HashMap<>();
            pm.put("amount", p.getAmount());
            pm.put("paymentMode", p.getPaymentMode() == null ? "" : p.getPaymentMode());
            pm.put("note", p.getNote() == null ? "" : p.getNote());
            pm.put("paidOn", p.getPaidOn() == null ? "" : p.getPaidOn().toString());
            paymentList.add(pm);
        }

        List<Map<String, Object>> itemList = new ArrayList<>();
        if (q.getItems() != null) {
            for (QuotationItem i : q.getItems()) {
                Map<String, Object> im = new HashMap<>();
                im.put("productName", i.getProductName());
                im.put("quantity", i.getQuantity());
                im.put("unitPrice", i.getUnitPrice());
                im.put("subtotal", i.getSubtotal());
                itemList.add(im);
            }
        }

        Map<String, Object> receipt = new HashMap<>();
        receipt.put("quotationId", q.getQuotationId());
        receipt.put("quotationNumber", q.getQuotationNumber());
        receipt.put("customerName", q.getCustomerName());
        receipt.put("customerPhone", q.getCustomerPhone() == null ? "" : q.getCustomerPhone());
        receipt.put("quotationDate", q.getQuotationDate() == null ? "" : q.getQuotationDate().toString());
        receipt.put("items", itemList);
        receipt.put("subtotal", q.getSubtotal());
        receipt.put("discountAmount", q.getDiscountAmount());
        receipt.put("gstPercentage", q.getGstPercentage());
        receipt.put("gstAmount", q.getGstAmount());
        receipt.put("totalAmount", q.getTotalAmount());
        receipt.put("payments", paymentList);
        receipt.put("totalPaid", totalPaid);
        receipt.put("balance", q.getTotalAmount() - totalPaid);

        return ResponseEntity.ok(receipt);
    }
}