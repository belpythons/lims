package com.badak.laboratory.repository;

import com.badak.laboratory.model.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Akses data master barang inventory.
 *
 * Seluruh query menyaring isDeleted = false: penghapusan barang bersifat lunak
 * (soft delete) supaya riwayat transaksi yang menunjuk barang tersebut tidak
 * ikut hilang.
 */
public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByBarcode(String barcode);

    Optional<Item> findByItemCode(String itemCode);

    List<Item> findByIsDeletedFalseOrderByItemNameAsc();

    List<Item> findByIsDeletedFalseAndIsActiveTrueOrderByItemNameAsc();

    List<Item> findByCategoryIdAndIsDeletedFalse(Long categoryId);

    List<Item> findByRackIdAndIsDeletedFalse(Long rackId);

    @Query("SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= i.minimumStock")
    List<Item> findLowStockItems();

    @Query("SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= :threshold")
    List<Item> findItemsBelowThreshold(@Param("threshold") int threshold);

    @Query("SELECT i FROM Item i WHERE i.isDeleted = false AND ("
         + " LOWER(i.itemName) LIKE LOWER(CONCAT('%', :keyword, '%'))"
         + " OR LOWER(i.itemCode) LIKE LOWER(CONCAT('%', :keyword, '%'))"
         + " OR LOWER(i.barcode) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Item> searchItems(@Param("keyword") String keyword);

    @Query("SELECT i FROM Item i WHERE i.isDeleted = false"
         + " AND i.rack.id = :rackId AND i.shelfNumber = :shelf AND i.positionNumber = :position")
    Optional<Item> findByLocation(@Param("rackId") Long rackId,
                                  @Param("shelf") String shelf,
                                  @Param("position") String position);

    /**
     * Daftar barang untuk tab All / Yours / Partners / Others pada layar Items.
     * "yours" = dibuat oleh pengguna ini, "partners" = punya pemasok,
     * "others" = tanpa pemasok dan bukan buatan pengguna ini.
     */
    @Query("SELECT i FROM Item i WHERE i.isDeleted = false"
         + " AND ( :tab = 'all'"
         + "   OR ( :tab = 'yours'    AND i.createdBy IS NOT NULL AND i.createdBy.id = :userId )"
         + "   OR ( :tab = 'partners' AND i.supplier IS NOT NULL )"
         + "   OR ( :tab = 'others'   AND i.supplier IS NULL"
         + "        AND ( i.createdBy IS NULL OR i.createdBy.id <> :userId ) ) )"
         + " AND ( :keyword IS NULL OR :keyword = ''"
         + "   OR LOWER(i.itemName) LIKE LOWER(CONCAT('%', :keyword, '%'))"
         + "   OR LOWER(i.itemCode) LIKE LOWER(CONCAT('%', :keyword, '%'))"
         + "   OR LOWER(i.barcode)  LIKE LOWER(CONCAT('%', :keyword, '%')) )"
         + " ORDER BY i.itemName ASC")
    List<Item> findItemsByTab(@Param("tab") String tab,
                              @Param("userId") Long userId,
                              @Param("keyword") String keyword);

    @Query("SELECT i FROM Item i WHERE i.isDeleted = false AND i.currentStock <= i.minimumStock"
         + " AND ( :tab = 'all'"
         + "   OR ( :tab = 'yours'    AND i.createdBy IS NOT NULL AND i.createdBy.id = :userId )"
         + "   OR ( :tab = 'partners' AND i.supplier IS NOT NULL )"
         + "   OR ( :tab = 'others'   AND i.supplier IS NULL"
         + "        AND ( i.createdBy IS NULL OR i.createdBy.id <> :userId ) ) )"
         + " ORDER BY i.itemName ASC")
    List<Item> findLowStockItemsByTab(@Param("tab") String tab, @Param("userId") Long userId);
}
