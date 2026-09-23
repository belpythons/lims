/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

@Entity
@Table(name="blims_master_item", indexes={@Index(name="idx_blims_master_module", columnList="module")})
public class BlimsMasterItem {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="blims_master_item_seq")
    @SequenceGenerator(name="blims_master_item_seq", sequenceName="SEQ_BLIMS_MASTER_ITEM", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=30)
    private String module;
    @Column(length=120)
    private String code;
    @Column(length=250)
    private String name;
    @Column(length=1000)
    private String description;
    private String c1;
    private String c2;
    /* c3/c4/c5 dilebarkan ke 1000 karakter untuk QMS_FINDACTION (Analisis
       Penyebab, Koreksi, Tindakan Korektif) -- lihat BlimsSkemaMigrasi.PELEBARAN
       dan sql/migration_20260923_qms_findaction.sql. Anotasi ini SAJA tidak
       melebarkan basis data yang sudah jalan: ddl-auto=update tidak pernah
       mengubah kolom yang sudah ada, dan produksi memakai validate. */
    @Column(length=1000)
    private String c3;
    @Column(length=1000)
    private String c4;
    @Column(length=1000)
    private String c5;
    private String c6;
    private String c7; /* id baris INV_RAK (master rak) */
    private String c8; /* nomor shelf */
    private String c9; /* nomor posisi */
    private Double num1;
    private Double num2;
    private Long parentId;
    private Integer orderNo;
    private String status;

    private static Integer $default$orderNo() {
        return 0;
    }

    private static String $default$status() {
        return "Active";
    }

    public static BlimsMasterItemBuilder builder() {
        return new BlimsMasterItemBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getModule() {
        return this.module;
    }

    public String getCode() {
        return this.code;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public String getC1() {
        return this.c1;
    }

    public String getC2() {
        return this.c2;
    }

    public String getC3() {
        return this.c3;
    }

    public String getC4() {
        return this.c4;
    }

    public String getC5() {
        return this.c5;
    }

    public String getC6() {
        return this.c6;
    }

    public Double getNum1() {
        return this.num1;
    }

    public Double getNum2() {
        return this.num2;
    }

    public Long getParentId() {
        return this.parentId;
    }

    public Integer getOrderNo() {
        return this.orderNo;
    }

    public String getStatus() {
        return this.status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setC1(String c1) {
        this.c1 = c1;
    }

    public void setC2(String c2) {
        this.c2 = c2;
    }

    public void setC3(String c3) {
        this.c3 = c3;
    }

    public void setC4(String c4) {
        this.c4 = c4;
    }

    public void setC5(String c5) {
        this.c5 = c5;
    }

    public void setC6(String c6) {
        this.c6 = c6;
    }
    public String getC7() {
        return this.c7;
    }

    public void setC7(String c7) {
        this.c7 = c7;
    }

    public String getC8() {
        return this.c8;
    }

    public void setC8(String c8) {
        this.c8 = c8;
    }

    public String getC9() {
        return this.c9;
    }

    public void setC9(String c9) {
        this.c9 = c9;
    }

    public void setNum1(Double num1) {
        this.num1 = num1;
    }

    public void setNum2(Double num2) {
        this.num2 = num2;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public void setOrderNo(Integer orderNo) {
        this.orderNo = orderNo;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BlimsMasterItem() {
        this.orderNo = BlimsMasterItem.$default$orderNo();
        this.status = BlimsMasterItem.$default$status();
    }

    public BlimsMasterItem(Long id, String module, String code, String name, String description, String c1, String c2, String c3, String c4, String c5, String c6, String c7, String c8, String c9, Double num1, Double num2, Long parentId, Integer orderNo, String status) {
        this.id = id;
        this.module = module;
        this.code = code;
        this.name = name;
        this.description = description;
        this.c1 = c1;
        this.c2 = c2;
        this.c3 = c3;
        this.c4 = c4;
        this.c5 = c5;
        this.c6 = c6;
        this.c7 = c7;
        this.c8 = c8;
        this.c9 = c9;
        this.num1 = num1;
        this.num2 = num2;
        this.parentId = parentId;
        this.orderNo = orderNo;
        this.status = status;
    }

    public static class BlimsMasterItemBuilder {
        private Long id;
        private String module;
        private String code;
        private String name;
        private String description;
        private String c1;
        private String c2;
        private String c3;
        private String c4;
        private String c5;
        private String c6;
        private String c7; /* id baris INV_RAK */
        private String c8; /* nomor shelf */
        private String c9; /* nomor posisi */
        private Double num1;
        private Double num2;
        private Long parentId;
        private boolean orderNo$set;
        private Integer orderNo$value;
        private boolean status$set;
        private String status$value;

        BlimsMasterItemBuilder() {
        }

        public BlimsMasterItemBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public BlimsMasterItemBuilder module(String module) {
            this.module = module;
            return this;
        }

        public BlimsMasterItemBuilder code(String code) {
            this.code = code;
            return this;
        }

        public BlimsMasterItemBuilder name(String name) {
            this.name = name;
            return this;
        }

        public BlimsMasterItemBuilder description(String description) {
            this.description = description;
            return this;
        }

        public BlimsMasterItemBuilder c1(String c1) {
            this.c1 = c1;
            return this;
        }

        public BlimsMasterItemBuilder c2(String c2) {
            this.c2 = c2;
            return this;
        }

        public BlimsMasterItemBuilder c3(String c3) {
            this.c3 = c3;
            return this;
        }

        public BlimsMasterItemBuilder c4(String c4) {
            this.c4 = c4;
            return this;
        }

        public BlimsMasterItemBuilder c5(String c5) {
            this.c5 = c5;
            return this;
        }

        public BlimsMasterItemBuilder c6(String c6) {
            this.c6 = c6;
            return this;
        }
        public BlimsMasterItemBuilder c7(String c7) {
            this.c7 = c7;
            return this;
        }

        public BlimsMasterItemBuilder c8(String c8) {
            this.c8 = c8;
            return this;
        }

        public BlimsMasterItemBuilder c9(String c9) {
            this.c9 = c9;
            return this;
        }

        public BlimsMasterItemBuilder num1(Double num1) {
            this.num1 = num1;
            return this;
        }

        public BlimsMasterItemBuilder num2(Double num2) {
            this.num2 = num2;
            return this;
        }

        public BlimsMasterItemBuilder parentId(Long parentId) {
            this.parentId = parentId;
            return this;
        }

        public BlimsMasterItemBuilder orderNo(Integer orderNo) {
            this.orderNo$value = orderNo;
            this.orderNo$set = true;
            return this;
        }

        public BlimsMasterItemBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public BlimsMasterItem build() {
            Integer orderNo$value = this.orderNo$value;
            if (!this.orderNo$set) {
                orderNo$value = BlimsMasterItem.$default$orderNo();
            }
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = BlimsMasterItem.$default$status();
            }
            return new BlimsMasterItem(this.id, this.module, this.code, this.name, this.description, this.c1, this.c2, this.c3, this.c4, this.c5, this.c6, this.c7, this.c8, this.c9, this.num1, this.num2, this.parentId, orderNo$value, status$value);
        }

        public String toString() {
            return "BlimsMasterItem.BlimsMasterItemBuilder(id=" + this.id + ", module=" + this.module + ", code=" + this.code + ", name=" + this.name + ", description=" + this.description + ", c1=" + this.c1 + ", c2=" + this.c2 + ", c3=" + this.c3 + ", c4=" + this.c4 + ", c5=" + this.c5 + ", c6=" + this.c6 + ", num1=" + this.num1 + ", num2=" + this.num2 + ", parentId=" + this.parentId + ", orderNo$value=" + this.orderNo$value + ", status$value=" + this.status$value + ")";
        }
    }
}

