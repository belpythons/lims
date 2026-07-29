/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository
extends JpaRepository<Item, Long> {
    public Optional<Item> findByBarcode(String var1);

    public Optional<Item> findByItemCode(String var1);

    public List<Item> findByIsDeletedFalseOrderByItemNameAsc();

    public List<Item> findByIsDeletedFalseAndIsActiveTrueOrderByItemNameAsc();

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= i.minimumStock")
    public List<Item> findLowStockItems();

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= :threshold")
    public List<Item> findItemsBelowThreshold(@Param(value="threshold") int var1);

    public List<Item> findByCategoryIdAndIsDeletedFalse(Long var1);

    public List<Item> findByRackIdAndIsDeletedFalse(Long var1);

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND (LOWER(i.itemName) LIKE LOWER(CONCAT('%',:keyword,'%')) OR LOWER(i.itemCode) LIKE LOWER(CONCAT('%',:keyword,'%')) OR LOWER(i.barcode) LIKE LOWER(CONCAT('%',:keyword,'%')))")
    public List<Item> searchItems(@Param(value="keyword") String var1);

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND i.rack.id = :rackId AND i.shelfNumber = :shelf AND i.positionNumber = :position")
    public Optional<Item> findByLocation(@Param(value="rackId") Long var1, @Param(value="shelf") String var2, @Param(value="position") String var3);

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND ( :tab = 'all'      OR ( :tab = 'yours'    AND i.createdBy IS NOT NULL AND i.createdBy.id = :userId )      OR ( :tab = 'partners' AND i.supplier IS NOT NULL )      OR ( :tab = 'others'   AND i.supplier IS NULL AND ( i.createdBy IS NULL OR i.createdBy.id <> :userId ) ) ) AND ( :keyword IS NULL OR :keyword = ''      OR LOWER(i.itemName) LIKE LOWER(CONCAT('%',:keyword,'%'))      OR LOWER(i.itemCode) LIKE LOWER(CONCAT('%',:keyword,'%'))      OR LOWER(i.barcode)  LIKE LOWER(CONCAT('%',:keyword,'%')) ) ORDER BY i.itemName ASC")
    public List<Item> findItemsByTab(@Param(value="tab") String var1, @Param(value="userId") Long var2, @Param(value="keyword") String var3);

    @Query(value="SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= i.minimumStock AND ( :tab = 'all'      OR ( :tab = 'yours'    AND i.createdBy IS NOT NULL AND i.createdBy.id = :userId )      OR ( :tab = 'partners' AND i.supplier IS NOT NULL )      OR ( :tab = 'others'   AND i.supplier IS NULL AND ( i.createdBy IS NULL OR i.createdBy.id <> :userId ) ) ) ORDER BY i.itemName ASC")
    public List<Item> findLowStockItemsByTab(@Param(value="tab") String var1, @Param(value="userId") Long var2);
}

