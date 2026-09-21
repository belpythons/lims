/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.StockTransaction;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockTransactionRepository
extends JpaRepository<StockTransaction, Long> {
    public Page<StockTransaction> findAllByOrderByTransactionDateDesc(Pageable var1);

    public List<StockTransaction> findByItemIdOrderByTransactionDateDesc(Long var1);

    @Query(value="SELECT st FROM StockTransaction st WHERE st.transactionDate BETWEEN :start AND :end ORDER BY st.transactionDate DESC")
    public List<StockTransaction> findByDateRange(@Param(value="start") LocalDateTime var1, @Param(value="end") LocalDateTime var2);

    @Query(value="SELECT st FROM StockTransaction st WHERE st.transactionType = :type AND st.transactionDate BETWEEN :start AND :end ORDER BY st.transactionDate DESC")
    public List<StockTransaction> findByTypeAndDateRange(@Param(value="type") StockTransaction.TransactionType var1, @Param(value="start") LocalDateTime var2, @Param(value="end") LocalDateTime var3);

    @Query(value="SELECT COUNT(st), SUM(st.quantity) FROM StockTransaction st WHERE st.transactionType = :type AND st.transactionDate BETWEEN :start AND :end")
    public List<Object[]> getTransactionSummary(@Param(value="type") StockTransaction.TransactionType var1, @Param(value="start") LocalDateTime var2, @Param(value="end") LocalDateTime var3);

    public List<StockTransaction> findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(Long var1, LocalDateTime var2, LocalDateTime var3);

    @Query(value="SELECT st.user.id, st.user.fullName, COUNT(st), SUM(st.quantity) FROM StockTransaction st WHERE st.transactionType = 'OUT' AND st.transactionDate BETWEEN :start AND :end GROUP BY st.user.id, st.user.fullName ORDER BY SUM(st.quantity) DESC")
    public List<Object[]> getTopUsersByStockOut(@Param(value="start") LocalDateTime var1, @Param(value="end") LocalDateTime var2);

    @Query(value="SELECT st FROM StockTransaction st WHERE ( :type = 'ALL' OR st.transactionType = :typeEnum ) AND st.transactionDate BETWEEN :start AND :end AND ( :tab = 'all'   OR ( :tab = 'yours'    AND st.user.id = :userId )   OR ( :tab = 'partners' AND st.supplier IS NOT NULL )   OR ( :tab = 'others'   AND st.supplier IS NULL AND st.user.id <> :userId ) ) ORDER BY st.transactionDate DESC")
    public List<StockTransaction> findByTabAndType(@Param(value="tab") String var1, @Param(value="userId") Long var2, @Param(value="type") String var3, @Param(value="typeEnum") StockTransaction.TransactionType var4, @Param(value="start") LocalDateTime var5, @Param(value="end") LocalDateTime var6);

    @Query(value="SELECT COUNT(st) FROM StockTransaction st WHERE ( :type = 'ALL' OR st.transactionType = :typeEnum ) AND st.transactionDate BETWEEN :start AND :end AND ( :tab = 'all'   OR ( :tab = 'yours'    AND st.user.id = :userId )   OR ( :tab = 'partners' AND st.supplier IS NOT NULL )   OR ( :tab = 'others'   AND st.supplier IS NULL AND st.user.id <> :userId ) )")
    public long countByTabAndType(@Param(value="tab") String var1, @Param(value="userId") Long var2, @Param(value="type") String var3, @Param(value="typeEnum") StockTransaction.TransactionType var4, @Param(value="start") LocalDateTime var5, @Param(value="end") LocalDateTime var6);
}

