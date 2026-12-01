
package com.gangaaaquatech.gangaabilling;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/invoices")
@CrossOrigin(origins = {
    "http://127.0.0.1:5500",
    "http://localhost:5500",
    "https://gangaabill-frontend.vercel.app"
})
public class InvoiceController {

    @Autowired
    private InvoiceService invoiceService;

    // Get Report Totals
    @GetMapping("/reports/totals")
    public java.util.Map<String, Object> getReportTotals() {

        return invoiceService.getReportTotals();
    }


    // Assign sequential bill numbers to existing invoices
@PostMapping("/assign-bill-numbers")
public String assignBillNumbers() {

    invoiceService.assignBillNumbersToExistingInvoices();

    return "Bill numbers assigned successfully";
}

    // Create Invoice
    @PostMapping
    public Invoice createInvoice(@RequestBody Invoice invoice) {

        return invoiceService.createInvoice(invoice);
    }

    // Get All Invoices
    @GetMapping
    public List<Invoice> getAllInvoices() {

        return invoiceService.getAllInvoices();
    }

    // Get Invoice By ID
    @GetMapping("/{id}")
    public Invoice getInvoiceById(@PathVariable Integer id) {

        return invoiceService.getInvoiceById(id);
    }

    // Delete Invoice
    @DeleteMapping("/{id}")
    public String deleteInvoice(@PathVariable Integer id) {

        invoiceService.deleteInvoice(id);

        return "Invoice deleted successfully";
    }
    @PutMapping("/{id}")
    public Invoice updateInvoice(
            @PathVariable Integer id,
            @RequestBody Invoice invoice) {

        return invoiceService.updateInvoice(id, invoice);
    }
    
    @Autowired
    private InvoicePdfService invoicePdfService;

    @GetMapping("/download/{invoiceId}")
    public ResponseEntity<byte[]> downloadInvoice(
            @PathVariable Integer invoiceId) throws Exception {

        byte[] pdf = invoicePdfService.generateInvoicePdf(invoiceId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                		"inline; filename=invoice_" + invoiceId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
