package com.badak.laboratory.blims;

import java.io.File;
import java.util.EnumSet;
import java.util.Set;
import java.util.TreeSet;

import javax.persistence.Entity;

import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.tool.hbm2ddl.SchemaExport;
import org.hibernate.tool.schema.TargetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

/**
 * Menghasilkan DDL Oracle dari kelas {@code @Entity} yang SEKARANG.
 *
 * <p>Bukan uji, melainkan alat - karena itu dimatikan secara bawaan dan hanya
 * jalan kalau diminta:
 * <pre>
 * mvn -o test -Dtest=BuatDdlOracleTest -Dblims.buat-ddl=/tmp/blims_oracle_ddl.sql
 * </pre>
 *
 * <p><b>Kenapa dihasilkan, bukan ditulis tangan.</b> DDL Oracle yang ada
 * sebelumnya dibuat 19 Agustus dari salinan sumber yang sudah tertinggal: di
 * dalamnya tidak ada kolom {@code metode_uji} yang lahir di Gelombang F, dan
 * pasti masih banyak lagi. Skema yang tidak sepadan dengan kelas entity
 * membuat aplikasi berhenti waktu boot karena profil Oracle memakai
 * {@code ddl-auto=validate}. Selama DDL-nya dihasilkan dari kelas entity, ia
 * tidak bisa tertinggal diam-diam - cukup dijalankan ulang.
 *
 * <p><b>Dua penyetelan yang wajib ikut, dan gampang terlupa.</b> Spring Boot
 * memasang strategi penamaan sendiri; tanpa keduanya Hibernate memakai nama
 * apa adanya, sehingga {@code sampleCode} jadi kolom {@code sampleCode}, bukan
 * {@code sample_code}. DDL-nya akan terlihat wajar, jalan tanpa error, lalu
 * gagal di {@code validate} dengan pesan "missing column" untuk hampir setiap
 * tabel. Karena itu keduanya di-set eksplisit di bawah.
 *
 * <p>Kelas entity dipindai dari dua paket yang sama persis dengan
 * {@code @EntityScan} di {@code LaboratoryInventoryApplication} - kalau salah
 * satunya terlewat, tabel platform {@code app_*} tidak ikut terbentuk.
 */
class BuatDdlOracleTest {

    /** Sama persis dengan @EntityScan pada LaboratoryInventoryApplication. */
    private static final String[] PAKET = { "com.badak.laboratory", "com.badaklng.platform" };

    @Test
    @EnabledIfSystemProperty(named = "blims.buat-ddl", matches = ".+")
    void hasilkanDdlOracle() {
        String tujuan = System.getProperty("blims.buat-ddl");
        File berkas = new File(tujuan);
        if (berkas.exists() && !berkas.delete()) {
            throw new IllegalStateException("tidak bisa menghapus berkas lama: " + tujuan);
        }

        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.Oracle10gDialect")
                // Dua baris inilah yang menentukan nama tabel dan kolom. Lihat javadoc.
                .applySetting("hibernate.physical_naming_strategy",
                        "org.springframework.boot.orm.jpa.hibernate.SpringPhysicalNamingStrategy")
                .applySetting("hibernate.implicit_naming_strategy",
                        "org.springframework.boot.orm.jpa.hibernate.SpringImplicitNamingStrategy")
                .build();

        MetadataSources sumber = new MetadataSources(registry);
        Set<String> kelas = this.cariEntity();
        for (String nama : kelas) {
            try {
                sumber.addAnnotatedClass(Class.forName(nama));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("entity tidak bisa dimuat: " + nama, e);
            }
        }
        System.out.println("[ddl] entity ditemukan: " + kelas.size());

        Metadata metadata = sumber.buildMetadata();
        SchemaExport ekspor = new SchemaExport();
        ekspor.setDelimiter(";");
        ekspor.setFormat(true);
        ekspor.setOutputFile(tujuan);
        /* SCRIPT saja - TIDAK ada TargetType.DATABASE di sini. Alat ini tidak
           boleh bisa menyentuh basis data mana pun, bahkan kalau salah
           dijalankan di mesin yang datasource-nya menunjuk produksi. */
        ekspor.execute(EnumSet.of(TargetType.SCRIPT), SchemaExport.Action.CREATE, metadata);

        if (!berkas.isFile() || berkas.length() == 0) {
            throw new IllegalStateException("DDL tidak terbentuk: " + tujuan);
        }
        System.out.println("[ddl] ditulis: " + tujuan + " (" + berkas.length() + " bita)");
    }

    private Set<String> cariEntity() {
        ClassPathScanningCandidateComponentProvider pemindai =
                new ClassPathScanningCandidateComponentProvider(false);
        pemindai.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
        Set<String> hasil = new TreeSet<String>();
        for (String paket : PAKET) {
            for (BeanDefinition bd : pemindai.findCandidateComponents(paket)) {
                hasil.add(bd.getBeanClassName());
            }
        }
        if (hasil.isEmpty()) {
            throw new IllegalStateException("tidak ada @Entity ditemukan di " + String.join(", ", PAKET));
        }
        return hasil;
    }
}
