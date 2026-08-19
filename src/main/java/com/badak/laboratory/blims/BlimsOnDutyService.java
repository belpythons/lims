package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Menentukan siapa supervisor yang SEDANG BERTUGAS hari ini.
 *
 * <p>Sumbernya roster Manpower &amp; Schedule yang sudah ada, bukan daftar baru:
 * <ul>
 *   <li>{@code MPS_PERSON} &mdash; {@code code} = nomor karyawan, {@code c1} = posisi
 *   <li>{@code MPS_SCHED} &mdash; {@code parentId} = id personel, {@code code} = tanggal ISO,
 *       {@code c1} = kode roster
 * </ul>
 *
 * <p>Kode roster yang dihitung sebagai bertugas mengikuti pemetaan yang sudah
 * dipakai dashboard MPS: P (Morning), S (Evening), M (Night), V (Overtime).
 * Sisanya (Off, Leave, Medical, Training, dst) tidak dihitung &mdash; orang yang
 * sedang cuti tidak boleh ikut melepas hasil hanya karena dia supervisor.
 *
 * <p>Nomor karyawan dipakai sebagai penghubung ke akun yang sedang login
 * ({@code User.employeeId}, yang diisi sendiri oleh LDAP saat login pertama),
 * jadi tidak ada pemetaan manual yang perlu dirawat.
 */
@Service
public class BlimsOnDutyService {

    /** Kode roster yang berarti orangnya benar-benar masuk kerja. */
    private static final List<String> KODE_BERTUGAS = Arrays.asList("P", "S", "M", "V");

    private final BlimsService svc;

    @Value("${blims.on-duty.kata-posisi:SUPERVISOR}")
    private String kataPosisi;

    public BlimsOnDutyService(BlimsService svc) {
        this.svc = svc;
    }

    /**
     * Supervisor yang punya roster bertugas pada tanggal tertentu.
     *
     * <p>Mengembalikan daftar {nik, nama, posisi, shift}. Daftar KOSONG kalau
     * roster hari itu belum diisi &mdash; dan itu keadaan yang harus terlihat di
     * layar, bukan disamarkan jadi "tidak ada yang berhak".
     */
    public List<Map<String, String>> supervisorBertugas(LocalDate tanggal) {
        List<Map<String, String>> keluar = new ArrayList<Map<String, String>>();
        if (tanggal == null) {
            return keluar;
        }
        String kunci = this.kataPosisi == null ? "SUPERVISOR" : this.kataPosisi.trim().toUpperCase();
        String hariIni = tanggal.toString();

        for (BlimsMasterItem orang : this.svc.masters("MPS_PERSON")) {
            String posisi = orang.getC1();
            if (posisi == null || !posisi.toUpperCase().contains(kunci)) {
                continue;
            }
            if (orang.getStatus() != null && "Inactive".equalsIgnoreCase(orang.getStatus())) {
                continue;
            }
            String shift = null;
            for (BlimsMasterItem jadwal : this.svc.children("MPS_SCHED", orang.getId())) {
                if (!hariIni.equals(jadwal.getCode())) {
                    continue;
                }
                String kode = jadwal.getC1();
                if (kode != null && KODE_BERTUGAS.contains(kode.trim().toUpperCase())) {
                    shift = kode.trim().toUpperCase();
                }
                break;
            }
            if (shift == null) {
                continue;
            }
            Map<String, String> m = new LinkedHashMap<String, String>();
            m.put("nik", orang.getCode() == null ? "" : orang.getCode().trim());
            m.put("nama", orang.getName() == null ? "" : orang.getName());
            m.put("posisi", posisi);
            m.put("shift", labelShift(shift));
            keluar.add(m);
        }
        return keluar;
    }

    /** Apakah nomor karyawan ini milik supervisor yang sedang bertugas hari ini. */
    public boolean sedangBertugas(String nik, LocalDate tanggal) {
        if (nik == null || nik.trim().isEmpty()) {
            return false;
        }
        String n = nik.trim();
        for (Map<String, String> s : supervisorBertugas(tanggal)) {
            if (n.equals(s.get("nik"))) {
                return true;
            }
        }
        return false;
    }

    private static String labelShift(String kode) {
        if ("P".equals(kode)) {
            return "Morning";
        }
        if ("S".equals(kode)) {
            return "Evening";
        }
        if ("M".equals(kode)) {
            return "Night";
        }
        if ("V".equals(kode)) {
            return "Overtime";
        }
        return kode;
    }
}
