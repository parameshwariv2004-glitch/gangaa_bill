
        package com.gangaaaquatech.gangaabilling;

        import java.io.ByteArrayOutputStream;
        import java.io.InputStream;
        import java.awt.Color;
        import java.time.format.DateTimeFormatter;

        import org.springframework.stereotype.Service;

        import com.lowagie.text.*;
        import com.lowagie.text.pdf.*;


        @Service
        public class InvoicePdfService {

        private final InvoiceRepository invoiceRepository;

        // REFERENCE IMAGE COLORS
        private static final Color BACKGROUND =
                new Color(232, 248, 250);

        private static final Color GREEN =
                new Color(20, 91, 70);

        private static final Color TEXT =
                new Color(15, 15, 15);

        private static final Color BORDER =
                new Color(100, 125, 125);

        // CONSTRUCTOR
        public InvoicePdfService(InvoiceRepository invoiceRepository) {
                this.invoiceRepository = invoiceRepository;
        }

        // FULL PAGE LIGHT AQUA BACKGROUND
        private static class BackgroundEvent extends PdfPageEventHelper {

                @Override
                public void onEndPage(PdfWriter writer, Document document) {

                PdfContentByte canvas =
                        writer.getDirectContentUnder();

                canvas.saveState();

                canvas.setColorFill(BACKGROUND);

                canvas.rectangle(
                        0,
                        0,
                        PageSize.A4.getWidth(),
                        PageSize.A4.getHeight()
                );

                canvas.fill();
                canvas.restoreState();
                }
        }

        public byte[] generateInvoicePdf(Integer invoiceId)
                throws Exception {

        
        Invoice invoice = invoiceRepository.findByIdWithItems(invoiceId)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found"));


                boolean isEstimate =
                        "ESTIMATE".equalsIgnoreCase(
                                invoice.getBillingType()
                        );

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream();

                // A4 PAGE AND REFERENCE MARGINS
                Document document = new Document(
                        PageSize.A4,
                        32, 32, 30, 30
                );

                PdfWriter writer =
                        PdfWriter.getInstance(document, output);

                writer.setPageEvent(new BackgroundEvent());

                document.open();

                // TIMES NEW ROMAN FONTS
                Font titleFont = new Font(
                        Font.TIMES_ROMAN,
                        22,
                        Font.BOLD,
                        TEXT
                );

                Font headingFont = new Font(
                        Font.TIMES_ROMAN,
                        17,
                        Font.BOLD,
                        TEXT
                );

                Font normalFont = new Font(
                        Font.TIMES_ROMAN,
                        13,
                        Font.NORMAL,
                        TEXT
                );

                Font boldFont = new Font(
                        Font.TIMES_ROMAN,
                        13,
                        Font.BOLD,
                        TEXT
                );

                Font tableFont = new Font(
                        Font.TIMES_ROMAN,
                        13,
                        Font.BOLD,
                        Color.WHITE
                );

                Font totalFont = new Font(
                        Font.TIMES_ROMAN,
                        13,
                        Font.NORMAL,
                        TEXT
                );

                Font noteFont = new Font(
                        Font.TIMES_ROMAN,
                        11,
                        Font.BOLDITALIC,
                        TEXT
                );

                // COMPANY NAME + OWNER PHOTO

       
// COMPANY NAME + OWNER PHOTO

PdfPTable headerTable = new PdfPTable(2);

headerTable.setWidthPercentage(100);
headerTable.setWidths(new float[]{30, 70});

// PHOTO CELL - LEFT SIDE
PdfPCell photoCell = new PdfPCell();

photoCell.setBorder(Rectangle.NO_BORDER);
photoCell.setPadding(0);
photoCell.setHorizontalAlignment(Element.ALIGN_LEFT);
photoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

try (InputStream imageStream =
        getClass().getResourceAsStream("/images/owner.png")) {

    if (imageStream != null) {

        byte[] imageBytes = imageStream.readAllBytes();

        Image ownerImage = Image.getInstance(imageBytes);

        ownerImage.scaleToFit(75, 75);

        Paragraph photoParagraph = new Paragraph();
        photoParagraph.setAlignment(Element.ALIGN_LEFT);
        photoParagraph.add(new Chunk(ownerImage, 0, 0, true));

        photoCell.addElement(photoParagraph);

    } else {
        System.out.println("Owner image not found!");
    }

} catch (Exception e) {
    e.printStackTrace();
}

// COMPANY NAME - RIGHT SIDE

PdfPCell companyCell = new PdfPCell();

companyCell.addElement(
        new Paragraph("SRI GANGAA AQUA TECH", titleFont)
);

companyCell.setBorder(Rectangle.NO_BORDER);
companyCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

// PHOTO FIRST, COMPANY NAME SECOND

headerTable.addCell(photoCell);
headerTable.addCell(companyCell);

document.add(headerTable);
document.add(new Paragraph(" "));

                // DATE
                String billDate = invoice.getBillDate() == null
                        ? ""
                        : invoice.getBillDate().format(
                        DateTimeFormatter.ofPattern("dd MMMM yyyy")
                        );

                // PREPARED FOR + BILL TYPE
                PdfPTable topTable = new PdfPTable(2);

                topTable.setWidthPercentage(100);
                topTable.setWidths(new float[]{65, 35});

                PdfPCell customerCell = new PdfPCell();

                customerCell.setBorder(Rectangle.NO_BORDER);
                customerCell.setPadding(0);

                customerCell.addElement(
                        new Paragraph("Prepared for", headingFont)
                );

                customerCell.addElement(
                        new Paragraph(
                                invoice.getCustomerName() == null
                                        ? "" : invoice.getCustomerName(),
                                boldFont
                        )
                );

                if (invoice.getCustomerId() != null &&
        !invoice.getCustomerId().trim().isEmpty()) {

    customerCell.addElement(
            new Paragraph(
                    "Customer ID: " + invoice.getCustomerId(),
                    normalFont
            )
    );
}

                customerCell.addElement(
                        new Paragraph(
                                invoice.getCustomerPhone() == null
                                        ? "" : invoice.getCustomerPhone(),
                                normalFont
                        )
                );

                customerCell.addElement(
                        new Paragraph(
                                invoice.getCustomerAddress() == null
                                        ? "" : invoice.getCustomerAddress(),
                                normalFont
                        )
                );

                PdfPCell invoiceCell = new PdfPCell();

                invoiceCell.setBorder(Rectangle.NO_BORDER);
                invoiceCell.setPadding(0);

                Paragraph invoiceTitle = new Paragraph(
                        isEstimate ? "ESTIMATE" : " INVOICE",
                        headingFont
                );

                invoiceTitle.setAlignment(Element.ALIGN_RIGHT);

                invoiceCell.addElement(invoiceTitle);

                topTable.addCell(customerCell);
                topTable.addCell(invoiceCell);

                document.add(topTable);
                document.add(new Paragraph(" "));

                // PREPARED BY + BILL DETAILS
                PdfPTable detailsTable = new PdfPTable(2);

                detailsTable.setWidthPercentage(100);
                detailsTable.setWidths(new float[]{65, 35});

        PdfPCell headerCompanyCell = new PdfPCell();

        headerCompanyCell.setBorder(Rectangle.NO_BORDER);
        headerCompanyCell.setPadding(0);

        
                
                headerCompanyCell.addElement(
                        new Paragraph("Prepared by", headingFont)
                );

                headerCompanyCell.addElement(
                        new Paragraph("Gangaa Aqua Tech", boldFont)
                );
                if (invoice.getTechnicianName() != null &&
                !invoice.getTechnicianName().trim().isEmpty()) {

        headerCompanyCell.addElement(
                new Paragraph(
                        "Technician: " + invoice.getTechnicianName(),
                        normalFont
                )
        );
        }

                headerCompanyCell.addElement(
                        new Paragraph(
                                "79 Nehruji Nagar, Opp. Professional Courier,",
                                normalFont
                        )
                );

                headerCompanyCell.addElement(
                        new Paragraph(
                                "80 Feet Road, Dindigul.",
                                normalFont
                        )
                );

                headerCompanyCell.addElement(
                        new Paragraph(
                                "Phone: +91 96595 60006",
                                normalFont
                        )
                );

                // EMAIL
                headerCompanyCell.addElement(
                        new Paragraph(
                                "Email: gangaaaquatech@gmail.com",
                                normalFont
                        )
                );

                // GSTIN
                headerCompanyCell.addElement(
                        new Paragraph(
                                "GSTIN: 33BGYPS6696F1ZF",
                                normalFont
                        )
                );

                PdfPCell infoCell = new PdfPCell();

                infoCell.setBorder(Rectangle.NO_BORDER);
                infoCell.setPadding(0);
        Paragraph invoiceNo = new Paragraph(
                (isEstimate ? "Estimate No: " : "Invoice No: ")
                        + invoice.getBillNumber(),
                normalFont
        );


                Paragraph date = new Paragraph(
                        (isEstimate ? "Estimate Date: " : "Invoice Date: ")
                                + billDate,
                        normalFont
                );

                invoiceNo.setAlignment(Element.ALIGN_RIGHT);
                date.setAlignment(Element.ALIGN_RIGHT);

                infoCell.addElement(invoiceNo);
                infoCell.addElement(date);

                if (invoice.getPaymentMode() != null) {

                Paragraph payment = new Paragraph(
                        "Payment: " + invoice.getPaymentMode(),
                        normalFont
                );

                payment.setAlignment(Element.ALIGN_RIGHT);
                infoCell.addElement(payment);
                }

        detailsTable.addCell(headerCompanyCell);
        detailsTable.addCell(infoCell);

                document.add(detailsTable);
                document.add(new Paragraph(" "));

                // GREEN / GREY SEPARATOR
                PdfPTable separator = new PdfPTable(1);

                separator.setWidthPercentage(100);

                PdfPCell separatorCell =
                        new PdfPCell(new Phrase(" "));

                separatorCell.setFixedHeight(1);
                separatorCell.setBackgroundColor(BORDER);
                separatorCell.setBorder(Rectangle.NO_BORDER);

                separator.addCell(separatorCell);

                document.add(separator);
                document.add(new Paragraph(" "));

                // PRODUCT TABLE
                PdfPTable table = new PdfPTable(3);

                table.setWidthPercentage(100);
                table.setWidths(new float[]{8, 67, 25});
                table.setHeaderRows(1);

                String[] headers = {
                        "#",
                        "Description",
                        "Total (Rs.)"
                };

                for (String header : headers) {

                PdfPCell cell = new PdfPCell(
                        new Phrase(header, tableFont)
                );

                cell.setBackgroundColor(GREEN);
                cell.setBorderColor(GREEN);
                cell.setPadding(7);

                cell.setHorizontalAlignment(
                        Element.ALIGN_CENTER
                );

                table.addCell(cell);
                }

                int count = 1;

                for (InvoiceItem item : invoice.getItems()) {

                addProductCell(
                        table,
                        String.valueOf(count++),
                        normalFont,
                        Element.ALIGN_CENTER
                );

                String description =
                        item.getProductName()
                        + " - Qty: " + item.getQuantity()
                        + " | Rate: Rs. "
                        + String.format("%.2f", item.getUnitPrice());

                addProductCell(
                        table,
                        description,
                        normalFont,
                        Element.ALIGN_LEFT
                );

                addProductCell(
                        table,
                        String.format("%.2f", item.getSubtotal()),
                        normalFont,
                        Element.ALIGN_RIGHT
                );
                }

                document.add(table);
                document.add(new Paragraph(" "));

                // GST AND TOTALS
                PdfPTable totals = new PdfPTable(2);

                totals.setWidthPercentage(48);

                totals.setHorizontalAlignment(
                        Element.ALIGN_RIGHT
                );

                totals.setWidths(new float[]{55, 45});

                // SUBTOTAL
        // SUBTOTAL
        addTotalRow(
                totals,
                "Subtotal",
                invoice.getSubtotal(),
                normalFont
        );

        // DISCOUNT
        if (invoice.getDiscountAmount() > 0) {

        addTotalRow(
                totals,
                "Discount",
                -invoice.getDiscountAmount(),
                normalFont
        );
        }

        // AMOUNT AFTER DISCOUNT
        double amountAfterDiscount =
                invoice.getSubtotal() - invoice.getDiscountAmount();

        addTotalRow(
                totals,
                "Amount After Discount",
                amountAfterDiscount,
                normalFont
        );

                // GST ROWS - GST BILL ONLY
                if (!isEstimate) {

                double gstPercentage =
                        invoice.getGstPercentage();

                double gstAmount =
                        invoice.getGstAmount();

                double halfGstPercentage =
                        gstPercentage / 2;

                double halfGstAmount =
                        gstAmount / 2;

                // CGST
                addTotalRow(
                        totals,
                        String.format(
                                "CGST (%.2f%%)",
                                halfGstPercentage
                        ),
                        halfGstAmount,
                        normalFont
                );

                // SGST
                addTotalRow(
                        totals,
                        String.format(
                                "SGST (%.2f%%)",
                                halfGstPercentage
                        ),
                        halfGstAmount,
                        normalFont
                );
                }

                // GRAND TOTAL
                PdfPCell grandLabel = new PdfPCell(
                        new Phrase("Grand Total", totalFont)
                );

                PdfPCell grandValue = new PdfPCell(
                        new Phrase(
                                "Rs. " + String.format(
                                        "%.2f",
                                        invoice.getTotalAmount()
                                ),
                                totalFont
                        )
                );

                grandLabel.setBorder(Rectangle.NO_BORDER);
                grandValue.setBorder(Rectangle.NO_BORDER);

                grandLabel.setPadding(7);
                grandValue.setPadding(7);

                grandValue.setHorizontalAlignment(
                        Element.ALIGN_RIGHT
                );

                totals.addCell(grandLabel);
                totals.addCell(grandValue);

                document.add(totals);

                // WARRANTY DETAILS
        if (invoice.getInstallationDate() != null) {

        Font warrantyHeadingFont = new Font(
                Font.TIMES_ROMAN,
                15,
                Font.BOLD,
                GREEN
        );

        Paragraph warrantyHeading = new Paragraph(
                "Warranty Details",
                warrantyHeadingFont
        );

        warrantyHeading.setSpacingBefore(15);
        warrantyHeading.setSpacingAfter(8);

        document.add(warrantyHeading);

        PdfPTable warrantyTable = new PdfPTable(2);

        warrantyTable.setWidthPercentage(100);
        warrantyTable.setWidths(new float[]{50, 50});

        DateTimeFormatter warrantyFormatter =
                DateTimeFormatter.ofPattern("dd-MM-yyyy");

        addProductCell(
                warrantyTable,
                "Installation Date",
                boldFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                invoice.getInstallationDate().format(warrantyFormatter),
                normalFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                "Warranty Period",
                boldFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                invoice.getWarrantyPeriodMonths() == null
                        ? ""
                        : invoice.getWarrantyPeriodMonths() + " Months",
                normalFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                "Warranty Expiry Date",
                boldFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                invoice.getWarrantyExpiryDate() == null
                        ? ""
                        : invoice.getWarrantyExpiryDate().format(warrantyFormatter),
                normalFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                "Next Service Date",
                boldFont,
                Element.ALIGN_LEFT
        );

        addProductCell(
                warrantyTable,
                invoice.getNextServiceDate() == null
                        ? ""
                        : invoice.getNextServiceDate().format(warrantyFormatter),
                normalFont,
                Element.ALIGN_LEFT
        );

        document.add(warrantyTable);
        }

                // WARRANTY TERMS
        if (invoice.getInstallationDate() != null) {

        Font warrantyTermsFont = new Font(
                Font.TIMES_ROMAN,
                10,
                Font.BOLD,
                TEXT
        );

        Paragraph warrantyTerms = new Paragraph(
                "Warranty Terms: Warranty is valid for "
                        + (invoice.getWarrantyPeriodMonths() == null
                        ? "specified"
                        : invoice.getWarrantyPeriodMonths())

                + " months from the date of installation. "
                + "If regular service is not carried out once "
                + "every 3 months, warranty will not be covered.",
                warrantyTermsFont
        );

        warrantyTerms.setSpacingBefore(8);
        warrantyTerms.setAlignment(Element.ALIGN_JUSTIFIED);

        document.add(warrantyTerms);
        }

                // PLEASE NOTE - GST BILL ONLY
                if (!isEstimate) {

                Font noteHeadingFont = new Font(
                        Font.TIMES_ROMAN,
                        10,
                        Font.BOLD,
                        TEXT
                );

                Paragraph noteHeading = new Paragraph(
                        "Please Note",
                        noteHeadingFont
                );

                noteHeading.setSpacingBefore(13);
                noteHeading.setSpacingAfter(4);

                document.add(noteHeading);

                // GST DISCLAIMER
                Paragraph gstNote = new Paragraph(
                        "If you are a GST-registered customer and your GST "
                        + "registration is cancelled, suspended, or inactive "
                        + "at the time of payment, or when you upload the "
                        + "invoice to the GST Portal, or when you file the "
                        + "return in the GST Portal, we will treat this "
                        + "invoice as a B2C (Business-to-Consumer) invoice. "
                        + "Consequently, you will not be able to claim GST "
                        + "input tax credit. No claims will be made for any "
                        + "such circumstances.",
                        noteFont
                );

                gstNote.setAlignment(Element.ALIGN_JUSTIFIED);
                gstNote.setLeading(9);

                document.add(gstNote);
                }

                // SYSTEM GENERATED NOTE
                Paragraph systemNote = new Paragraph(
                        isEstimate
                       ? "This is System Generated Estimate. No signature required."
: "This is System Generated Invoice. No signature required.",
                        noteFont
                );

                systemNote.setSpacingBefore(8);
                systemNote.setAlignment(Element.ALIGN_LEFT);

                document.add(systemNote);

                // CLOSE PDF
                document.close();

                return output.toByteArray();
        }

        // PRODUCT CELL
        private void addProductCell(
                PdfPTable table,
                String value,
                Font font,
                int alignment) {

                PdfPCell cell = new PdfPCell(
                        new Phrase(
                                value == null ? "" : value,
                                font
                        )
                );

                cell.setPadding(7);
                cell.setBorderColor(BORDER);
                cell.setBackgroundColor(BACKGROUND);
                cell.setHorizontalAlignment(alignment);

                cell.setVerticalAlignment(
                        Element.ALIGN_MIDDLE
                );

                table.addCell(cell);
        }

        // TOTAL ROW
        private void addTotalRow(
                PdfPTable table,
                String label,
                double value,
                Font font) {

                PdfPCell labelCell = new PdfPCell(
                        new Phrase(label, font)
                );

                PdfPCell valueCell = new PdfPCell(
                        new Phrase(
                                "Rs. " + String.format("%.2f", value),
                                font
                        )
                );

                labelCell.setBorder(Rectangle.NO_BORDER);
                valueCell.setBorder(Rectangle.NO_BORDER);

                labelCell.setPadding(4);
                valueCell.setPadding(4);

                valueCell.setHorizontalAlignment(
                        Element.ALIGN_RIGHT
                );

                table.addCell(labelCell);
                table.addCell(valueCell);
        }
        }
