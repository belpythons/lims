package com.badak.laboratory.repository;

import com.badak.laboratory.model.StockTransaction;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Akses data transaksi stok.
 *
 * Tabel ini adalah SATU-SATUNYA sumber kebenaran pergerakan stok. Kolom
 * items.current_stock hanyalah nilai turunan yang ditulis StockService dalam
 * transaksi yang sama, dan dijaga konsistensinya oleh
 * InventoryStockConsistencyTest.
 */
public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {

    Page<StockTransaction> findAllByOrderByTransactionDateDesc(Pageable pageable);

    List<StockTransaction> findByItemIdOrderByTransactionDateDesc(Long itemId);

    List<StockTransaction> findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(
            Long userId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT st FROM StockTransaction st"
         + " WHERE st.transactionDate BETWEEN :start AND :end"
         + " ORDER BY st.transactionDate DESC")
    List<StockTransaction> findByDateRange(@Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);

    @Query("SELECT st FROM StockTransaction st"
         + " WHERE st.transactionType = :type AND st.transactionDate BETWEEN :start AND :end"
         + " ORDER BY st.transactionDate DESC")
    List<StockTransaction> findByTypeAndDateRange(@Param("type") StockTransaction.TransactionType type,
                                                  @Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end);

    /** Mengembalikan satu baris berisi [jumlah transaksi, total kuantitas]. */
    @Query("SELECT COUNT(st), SUM(st.quantity) FROM StockTransaction st"
         + " WHERE st.transactionType = :type AND st.transactionDate BETWEEN :start AND :end")
    List<Object[]> getTransactionSummary(@Param("type") StockTransaction.TransactionType type,
                                         @Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end);

    /** Baris berisi [userId, namaLengkap, jumlahTransaksi, totalKuantitas]. */
    @Query("SELECT st.user.id, st.user.fullName, COUNT(st), SUM(st.quantity)"
         + " FROM StockTransaction st"
         + " WHERE st.transactionType = 'OUT' AND st.transactionDate BETWEEN :start AND :end"
         + " GROUP BY st.user.id, st.user.fullName"
         + " ORDER BY SUM(st.quantity) DESC")
    List<Object[]> getTopUsersByStockOut(@Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end);

    /**
     * Riwayat transaksi untuk tab All / Yours / Partners / Others.
     * Parameter type berisi "ALL" atau nama enum; typeEnum adalah nilai enum
     * yang dipakai saat type bukan "ALL".
     */
    @Query("SELECT st FROM StockTransaction st"
         + " WHERE ( :type = 'ALL' OR st.transactionType = :typeEnum )"
         + " AND st.transactionDate BETWEEN :start AND :end"
         + " AND ( :tab = 'all'"
         + "   OR ( :tab = 'yours'    AND st.user.id = :userId )"
         + "   OR ( :tab = 'partners' AND st.supplier IS NOT NULL )"
         + "   OR ( :tab = 'others'   AND st.supplier IS NULL AND st.user.id <> :userId ) )"
         + " ORDER BY st.transactionDate DESC")
    List<StockTransaction> findByTabAndType(@Param("tab") String tab,
                                            @Param("userId") Long userId,
                                            @Param("type") String type,
                                            @Param("typeEnum") StockTransaction.TransactionType typeEnum,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(st) FROM StockTransaction st"
         + " WHERE ( :type = 'ALL' OR st.transactionType = :typeEnum )"
         + " AND st.transactionDate BETWEEN :start AND :end"
         + " AND ( :tab = 'all'"
         + "   OR ( :tab = 'yours'    AND st.user.id = :userId )"
         + "   OR ( :tab = 'partners' AND st.supplier IS NOT NULL )"
         + "   OR ( :tab = 'others'   AND st.supplier IS NULL AND st.user.id <> :userId ) )")
    long countByTabAndType(@Param("tab") String tab,
                           @Param("userId") Long userId,
                           @Param("type") String type,
                           @Param("typeEnum") StockTransaction.TransactionType typeEnum,
                           @Param("start") LocalDateTime start,
                           @Param("end") LocalDateTime end);
}
