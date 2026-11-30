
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
}
