
package com.gangaaaquatech.gangaabilling;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Integer> {

    @Query("SELECT DISTINCT i FROM Invoice i LEFT JOIN FETCH i.items")
    List<Invoice> findAllWithItems();

    @Query("SELECT i FROM Invoice i LEFT JOIN FETCH i.items WHERE i.invoiceId = :id")
    Optional<Invoice> findByIdWithItems(@Param("id") Integer id);

    // Get the highest bill number
    @Query("SELECT COALESCE(MAX(i.billNumber), 0) FROM Invoice i")
    Integer findMaxBillNumber();

    // Get all invoices in old-to-new order
    List<Invoice> findAllByOrderByInvoiceIdAsc();

    // Total number of bills
@Query("SELECT COUNT(i) FROM Invoice i")
Long getTotalBills();

// Total sales
@Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i")
Double getTotalSales();

// Total GST
@Query("SELECT COALESCE(SUM(i.gstAmount), 0) FROM Invoice i")
Double getTotalGST();

// Total discount
@Query("SELECT COALESCE(SUM(i.discountAmount), 0) FROM Invoice i")
Double getTotalDiscount();

// Total gross profit
@Query("SELECT COALESCE(SUM((item.unitPrice - p.purchasePrice) * item.quantity), 0) " +
       "FROM InvoiceItem item, Product p " +
       "WHERE p.productId = item.productId")
Double getTotalGrossProfit();

  

}
