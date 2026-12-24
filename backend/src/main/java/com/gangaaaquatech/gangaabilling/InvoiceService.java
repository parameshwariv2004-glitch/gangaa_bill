package com.gangaaaquatech.gangaabilling;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private ProductRepository productRepository;

    // CREATE INVOICE
    @Transactional
    public Invoice createInvoice(Invoice invoice) {

        double total = 0;

        if (invoice.getCustomerName() == null ||
                invoice.getCustomerName().trim().isEmpty()) {
            throw new RuntimeException("Please enter customer name");
        }

        invoice.setCustomerName(invoice.getCustomerName().trim());

        invoice.setBillingType(
                normalizeBillingType(invoice.getBillingType()));

        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {
            throw new RuntimeException("Please add at least one product");
        }

        // Check stock availability
        for (InvoiceItem item : invoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException(
                            "Product not found: " + item.getProductId()));

            if (item.getQuantity() <= 0) {
                throw new RuntimeException("Invalid product quantity");
            }

            if (product.getStockQuantity() < item.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for " + product.getProductName());
            }
        }

        // Reduce stock and calculate subtotal
        for (InvoiceItem item : invoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException(
                            "Product not found: " + item.getProductId()));

            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity());

            productRepository.save(product);

            double itemSubtotal = item.getQuantity() * item.getUnitPrice();

            item.setSubtotal(itemSubtotal);
            item.setInvoice(invoice);

            total += itemSubtotal;
        }

        calculateInvoiceTotals(invoice, total);

        // Calculate Warranty Dates
        calculateWarrantyDates(invoice);

        // Assign next sequential bill number
        Integer lastBillNumber = invoiceRepository.findMaxBillNumber();

        invoice.setBillNumber(lastBillNumber + 1);

        return invoiceRepository.save(invoice);
    }

    // ASSIGN NUMBERS TO EXISTING INVOICES
    @Transactional
    public void assignBillNumbersToExistingInvoices() {

        List<Invoice> invoices =
                invoiceRepository.findAllByOrderByInvoiceIdAsc();

        int nextNumber = 1;

        for (Invoice invoice : invoices) {

            if (invoice.getBillNumber() == null) {
                invoice.setBillNumber(nextNumber);
            }

            nextNumber = Math.max(
                    nextNumber,
                    invoice.getBillNumber() + 1
            );
        }

        invoiceRepository.saveAll(invoices);
    }

    // CALCULATE WARRANTY AND NEXT SERVICE DATE
    private void calculateWarrantyDates(Invoice invoice) {

        LocalDate installationDate = invoice.getInstallationDate();

        Integer warrantyMonths = invoice.getWarrantyPeriodMonths();

        if (warrantyMonths != null && warrantyMonths <= 0) {
            throw new RuntimeException("Invalid warranty period");
        }

        if (installationDate == null) {
            invoice.setWarrantyExpiryDate(null);
            invoice.setNextServiceDate(null);
            return;
        }

        // Calculate Warranty Expiry Date
        if (warrantyMonths != null) {
            invoice.setWarrantyExpiryDate(
                    installationDate.plusMonths(warrantyMonths));
        } else {
            invoice.setWarrantyExpiryDate(null);
        }

        // Calculate Next Service Date (3 Months)
        invoice.setNextServiceDate(installationDate.plusMonths(3));
    }

    // NORMALIZE BILLING TYPE
    private String normalizeBillingType(String billingType) {

        if (billingType == null || billingType.trim().isEmpty()) {
            return "GST";
        }

        String type = billingType.trim().toUpperCase(Locale.ROOT);

        if (!type.equals("GST") && !type.equals("ESTIMATE")) {
            throw new RuntimeException("Invalid billing type");
        }

        return type;
    }

    // CALCULATE DISCOUNT, GST AND GRAND TOTAL
    private void calculateInvoiceTotals(Invoice invoice, double subtotal) {

        invoice.setSubtotal(subtotal);

        String billingType =
                normalizeBillingType(invoice.getBillingType());

        invoice.setBillingType(billingType);

        // DIRECT DISCOUNT AMOUNT
        double discountAmount = invoice.getDiscountAmount();

        if (!Double.isFinite(discountAmount) ||
                discountAmount < 0 ||
                discountAmount > subtotal) {

            throw new RuntimeException("Invalid discount amount");
        }

        double taxableAmount = subtotal - discountAmount;

        invoice.setDiscountAmount(discountAmount);
        invoice.setDiscountPercentage(0);

        // ESTIMATE BILL
        if ("ESTIMATE".equals(billingType)) {

            invoice.setGstPercentage(0);
            invoice.setGstAmount(0);
            invoice.setTotalAmount(taxableAmount);
        }

        // GST BILL
        else {

            double gstPercentage = invoice.getGstPercentage();

            if (!Double.isFinite(gstPercentage) ||
                    gstPercentage < 0 ||
                    gstPercentage > 100) {

                throw new RuntimeException("Invalid GST percentage");
            }

            double gstAmount = taxableAmount * gstPercentage / 100;

            invoice.setGstPercentage(gstPercentage);
            invoice.setGstAmount(gstAmount);
            invoice.setTotalAmount(taxableAmount + gstAmount);
        }
    }

    // GET ALL INVOICES
    @Transactional(readOnly = true)
    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAllWithItems();
    }

    // GET INVOICE BY ID
    @Transactional(readOnly = true)
    public Invoice getInvoiceById(Integer id) {
        return invoiceRepository.findByIdWithItems(id).orElse(null);
    }

    // DELETE INVOICE
    @Transactional
    public void deleteInvoice(Integer id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Invoice not found: " + id));

        // Restore product stock (product illana skip, error varaadhu)
        for (InvoiceItem item : invoice.getItems()) {

            productRepository.findById(item.getProductId()).ifPresent(product -> {
                product.setStockQuantity(
                        product.getStockQuantity() + item.getQuantity());
                productRepository.save(product);
            });
        }

        invoiceRepository.delete(invoice);
    }

    // UPDATE INVOICE
    @Transactional
    public Invoice updateInvoice(Integer id, Invoice newInvoice) {

        Invoice existingInvoice = invoiceRepository.findById(id)
                .orElse(null);

        if (existingInvoice == null) {
            return null;
        }

        // Validate customer name
        if (newInvoice.getCustomerName() == null ||
                newInvoice.getCustomerName().trim().isEmpty()) {

            throw new RuntimeException("Please enter customer name");
        }

        if (newInvoice.getItems() == null ||
                newInvoice.getItems().isEmpty()) {

            throw new RuntimeException("Please add at least one product");
        }

        // Restore old product stock (product illana skip)
        for (InvoiceItem oldItem : existingInvoice.getItems()) {

            productRepository.findById(oldItem.getProductId()).ifPresent(product -> {
                product.setStockQuantity(
                        product.getStockQuantity() + oldItem.getQuantity());
                productRepository.save(product);
            });
        }

        // Check new stock availability
        for (InvoiceItem newItem : newInvoice.getItems()) {

            Product product = productRepository.findById(newItem.getProductId())
                    .orElseThrow(() -> new RuntimeException(
                            "Product not found: " + newItem.getProductId()));

            if (newItem.getQuantity() <= 0) {
                throw new RuntimeException("Invalid product quantity");
            }

            if (product.getStockQuantity() < newItem.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for " + product.getProductName());
            }
        }

        // Update customer details
        existingInvoice.setCustomerName(newInvoice.getCustomerName().trim());
        existingInvoice.setCustomerPhone(newInvoice.getCustomerPhone());
        existingInvoice.setCustomerAddress(newInvoice.getCustomerAddress());
        existingInvoice.setTechnicianName(newInvoice.getTechnicianName());
        existingInvoice.setPaymentMode(newInvoice.getPaymentMode());

        // Update Warranty Details
        existingInvoice.setWarrantyPeriodMonths(
                newInvoice.getWarrantyPeriodMonths());
        existingInvoice.setInstallationDate(
                newInvoice.getInstallationDate());

        // Update billing type
        existingInvoice.setBillingType(
                normalizeBillingType(newInvoice.getBillingType()));

        existingInvoice.setGstPercentage(newInvoice.getGstPercentage());

        // Update discount amount
        existingInvoice.setDiscountAmount(newInvoice.getDiscountAmount());

        // Remove old items
        existingInvoice.getItems().clear();

        double total = 0;

        // Add new items and reduce stock
        for (InvoiceItem item : newInvoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException(
                            "Product not found: " + item.getProductId()));

            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity());

            productRepository.save(product);

            item.setItemId(null);
            item.setInvoice(existingInvoice);

            double itemSubtotal = item.getQuantity() * item.getUnitPrice();

            item.setSubtotal(itemSubtotal);

            total += itemSubtotal;

            existingInvoice.getItems().add(item);
        }

        // Recalculate discount, GST and warranty
        calculateInvoiceTotals(existingInvoice, total);
        calculateWarrantyDates(existingInvoice);

        return invoiceRepository.save(existingInvoice);
    }

    // GET REPORT TOTALS
    @Transactional(readOnly = true)
    public Map<String, Object> getReportTotals() {

        Map<String, Object> report = new HashMap<>();

        report.put("totalBills", invoiceRepository.getTotalBills());
        report.put("totalSales", invoiceRepository.getTotalSales());
        report.put("totalGST", invoiceRepository.getTotalGST());
        report.put("totalDiscount", invoiceRepository.getTotalDiscount());
        report.put("totalProfit",
                invoiceRepository.getTotalGrossProfit()
                - invoiceRepository.getTotalDiscount());

        return report;
    }
}