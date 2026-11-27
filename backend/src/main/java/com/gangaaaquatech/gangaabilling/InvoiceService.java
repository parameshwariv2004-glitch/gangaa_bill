
package com.gangaaaquatech.gangaabilling;

import java.util.List;
import java.util.Locale;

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

        // Validate customer name
        if (invoice.getCustomerName() == null ||
                invoice.getCustomerName().trim().isEmpty()) {

            throw new RuntimeException("Please enter customer name");
        }

        invoice.setCustomerName(invoice.getCustomerName().trim());

        // Set billing type
        invoice.setBillingType(normalizeBillingType(invoice.getBillingType()));

        // Validate products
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

        // Reduce product stock and calculate subtotal
        for (InvoiceItem item : invoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity());

            productRepository.save(product);

            double itemSubtotal = item.getQuantity() * item.getUnitPrice();

            item.setSubtotal(itemSubtotal);
            item.setInvoice(invoice);

            total += itemSubtotal;
        }

        calculateInvoiceTotals(invoice, total);

        return invoiceRepository.save(invoice);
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

    // CALCULATE GST OR ESTIMATE TOTAL
    private void calculateInvoiceTotals(Invoice invoice, double subtotal) {

        invoice.setSubtotal(subtotal);

        // No discount
        invoice.setDiscountAmount(0);
        invoice.setDiscountPercentage(0);

        String billingType = normalizeBillingType(invoice.getBillingType());

        invoice.setBillingType(billingType);

        // ESTIMATE BILLING
        if ("ESTIMATE".equals(billingType)) {

            invoice.setGstPercentage(0);
            invoice.setGstAmount(0);
            invoice.setTotalAmount(subtotal);

        }

        // GST BILLING
        else {

            double gstPercentage = invoice.getGstPercentage();

            if (gstPercentage < 0 || gstPercentage > 100) {
                throw new RuntimeException("Invalid GST percentage");
            }

            double gstAmount = subtotal * gstPercentage / 100;

            invoice.setGstPercentage(gstPercentage);
            invoice.setGstAmount(gstAmount);
            invoice.setTotalAmount(subtotal + gstAmount);
        }
    }

    // GET ALL INVOICES
 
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
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        // Restore product stock
        for (InvoiceItem item : invoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            product.setStockQuantity(
                    product.getStockQuantity() + item.getQuantity());

            productRepository.save(product);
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

        // Validate products
        if (newInvoice.getItems() == null || newInvoice.getItems().isEmpty()) {
            throw new RuntimeException("Please add at least one product");
        }

        // Restore old product stock
        for (InvoiceItem oldItem : existingInvoice.getItems()) {

            Product product = productRepository.findById(oldItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            product.setStockQuantity(
                    product.getStockQuantity() + oldItem.getQuantity());

            productRepository.save(product);
        }

        // Check new stock availability
        for (InvoiceItem newItem : newInvoice.getItems()) {

            Product product = productRepository.findById(newItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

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
        existingInvoice.setPaymentMode(newInvoice.getPaymentMode());

        // Update billing type
        existingInvoice.setBillingType(
                normalizeBillingType(newInvoice.getBillingType()));

        existingInvoice.setGstPercentage(newInvoice.getGstPercentage());

        // Remove old items
        existingInvoice.getItems().clear();

        double total = 0;

        // Add new items and reduce stock
        for (InvoiceItem item : newInvoice.getItems()) {

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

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

        calculateInvoiceTotals(existingInvoice, total);

        return invoiceRepository.save(existingInvoice);
    }
}
