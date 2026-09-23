package com.badak.laboratory.service.ai;

/**
 * Antarmuka model bahasa untuk Lab Assistant.
 *
 * <p>Dibuat netral-provider supaya penggantian penyedia (Gemini ke model yang
 * dipasang sendiri di jaringan, misalnya) tidak menyentuh kode pemanggil.
 */
public interface LlmClient {

    /** Benar bila fitur dinyalakan DAN kredensialnya tersedia. */
    boolean aktif();

    /**
     * Menjawab satu pertanyaan pengguna. Implementasi boleh memanggil
     * {@link InventoryTools} beberapa kali sebelum menyusun jawaban akhir.
     *
     * @return teks jawaban, atau null bila model tidak menghasilkan jawaban
     * @throws Exception bila terjadi kegagalan jaringan, kredensial, atau kuota;
     *         pemanggil wajib menanganinya dengan beralih ke mesin aturan
     */
    String jawab(String pertanyaan) throws Exception;
}
