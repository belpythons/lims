# TRANSKRIP LENGKAP: PERTEMUAN PERENCANAAN B-LIMS (FASE 1)
**Sumber Dokumen:** Thu 09.22, Meeting 1 B-Lims.mp3 [1]  
**Tanggal Transkrip:** 20 Agustus 2026  
**Daftar Singkatan & Istilah:**
*   **LIMS:** Laboratory Information Management System
*   **PODS:** Pipeline Optimization & Data System (Sistem lama yang digunakan)
*   **RLS:** Request Laboratory Service (Permintaan Uji Laboratorium)
*   **QMS:** Quality Management System (Sistem Manajemen Mutu)
*   **CSV:** Comma-Separated Values (Format file hasil instrumen GC)
*   **GC:** Gas Chromatography (Alat penguji kromatografi gas)
*   **LHU:** Laporan Hasil Uji (Laporan akhir pengujian)

---

## DAFTAR ISI
1. [Bagian 1: Pendaftaran dan Alur Persetujuan Sampel (Register Sample & Approval Flow)](#bagian-1-pendaftaran-dan-alur-persetujuan-sampel-register-sample--approval-flow) [1-6]
2. [Bagian 2: Alokasi Pekerjaan dan Persiapan Analisis (Allocation & Preparation)](#bagian-2-alokasi-pekerjaan-dan-persiapan-analisis-allocation--preparation) [7-13]
3. [Bagian 3: Sesi Presentasi Awal dan Transisi Ke Ruang Konferensi](#bagian-3-sesi-presentasi-awal-dan-transisi-ke-ruang-konferensi) [14-20]
4. [Bagian 4: Pembahasan Arsitektur LIMS & Struktur Menu Utama](#bagian-4-pembahasan-arsitektur-lims--struktur-menu-utama) [21-27]
5. [Bagian 5: Detail Teknis Alur Registrasi & Kode Sampel (RLS, Substance, & Sample Codes)](#bagian-5-detail-teknis-alur-registrasi--kode-sampel-rls-substance--sample-codes) [28-50]
6. [Bagian 6: Hubungan Koneksi Tim & Kendala Teknis Layar (Zoom/Teams & HDMI)](#bagian-6-hubungan-koneksi-tim--kendala-teknis-layar-zoomteams--hdmi) [51-56]
7. [Bagian 7: Demonstrasi Sistem PODS & Perbandingan Fitur (PODS vs. B-LIMS)](#bagian-7-demonstrasi-sistem-pods--perbandingan-fitur-pods-vs-b-lims) [57-81]
8. [Bagian 8: Kelanjutan Alokasi Alur Kerja & Persiapan Pengujian](#bagian-8-kelanjutan-alokasi-alur-kerja--persiapan-pengujian) [82-93]
9. [Bagian 9: Pembahasan QMS - Matriks Kompetensi & Profil Personel](#bagian-9-pembahasan-qms---matriks-kompetensi--profil-personel) [94-128]
10. [Bagian 10: Pengelolaan Kode Sumber & Masalah Keamanan PDF/Dokumen](#bagian-10-pengelolaan-kode-sumber--masalah-keamanan-pdfdokumen) [129-137]
11. [Bagian 11: Pengunggahan Data CSV vs. Input Manual (GC)](#bagian-11-pengunggahan-data-csv-vs-input-manual-gc) [138-155]
12. [Bagian 12: Pembahasan Lisensi & Kredit AI (Claude Pricing Discussion)](#bagian-12-pembahasan-lisensi--kredit-ai-claude-pricing-discussion) [156-163]
13. [Bagian 13: Detail Format Output CSV dan Penutupan Rapat](#bagian-13-detail-format-output-csv-dan-penutupan-rapat) [164-173]

---

## ISI TRANSKRIP

### Bagian 1: Pendaftaran dan Alur Persetujuan Sampel (Register Sample & Approval Flow)

**[1]**
**Anggota Tim 1:** Tes tes apa kira kalian ngerjain ini?
**Anggota Tim 2:** Enggak nih.
**Anggota Tim 1:** Oh, sama-sama ya.
**Anggota Tim 2:** Sama.
**Anggota Tim 1:** Oh, ya. Dia ada kelian sendiri. Hm. Oh, ini nanti aku tambahin ya bentar. Nah, ini belum nih. Coba masukin dulu sembarang. H masukin sih sekarang. Ting! Dia itu kalau inian ng-render apa ya ngrender ya namanya ya bahasanya kalau habis kayak ngkel di cloud terus kayak ini di sini tu lama banget ya.
**Anggota Tim 2:** Enggak lama sih.
**Anggota Tim 1:** Oh iya lama aja langsung kita deh jamnya dari jam 00 pagi jam ok kita regist lanjut. Nah, ini kalau enggak salah...

**[2]**
**Anggota Tim 1:** ...kalau dari buka tab, ini harus ini juga harus dimasukin. Satu yang dari anu kan ini yang dari atasan itu kita langsung kirim ke mana ini? Oh ini yang dari atasannya ya. Ya.
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Heeh. Submi bisa coba coba dulu. Belum tuh. Oke. Tapi ini belum keetting sih anu harusnya belum kesetting ke aku tadi testernya tadi cuma langsung lempar ke aku aja. Oh atasnya. Nah itu di LDAP tuh harusnya ada enggak sih atasnya siapa? Nah
**Anggota Tim 2:** Ada.
**Anggota Tim 1:** Harusnya ada supervisornya dia.
**Anggota Tim 2:** Ya. Nanti ee untuk itunya Gint ya nanti di email-nya.

**[3]**
**Anggota Tim 1:** Oh iya boleh. Nanti tinggal kalau ee itu persetujuan doang. Nah mantap. Oke cakep. Sudah submit. Terus ini anu belum kalau submit. Takutnya tadi aku submit malah takutnya bukan ke email ini belum dicek soalnya. Submit enak setuju kali ya. Eh satu ini masuk takut enggak ya. Kayaknya bukan masuk aku deh.
**Anggota Tim 2:** Iya kah?
**Anggota Tim 1:** Iya. Ya cuma casting tadi kesetting biar bisa anu langsung aku sudah jadi L. Heeh. Nah, ini terus habis itu udah tuh ini allocation kok masuk di sini?
**Anggota Tim 2:** Karena tadi anu di submit ya.

**[4]**
**Anggota Tim 1:** Iya tadi submit tapi belum approval kayaknya di email. Bentar bentar ini apa nih? Ini kembali ke submit and coba back to ini kan submit. Oh ini dia. Oh ini udah masuknya. Oh ini dia mikrofonnya yang tadi. Bentar bentar bentar. Balik to register sample after ini kan submit tadi tuh baru ke ini yang punya supervisor ya.
**Anggota Tim 2:** Ini iya sebagai admin juga bisa.
**Anggota Tim 1:** Oke. Admin supervisor.
**Anggota Tim 2:** Iya approve. Oke. Misalkan Run.
**Anggota Tim 1:** Tadi submit itu apa?
**Anggota Tim 2:** Submit itu buat ee ngirim dari dari usernya tuh ngirim buat ini di ke...

**[5]**
**Anggota Tim 1:** ...atasannya.
**Anggota Tim 2:** Iya. Mau dia prof atau enggak tinggal diprof nanti lanjut ke allocation.
**Anggota Tim 1:** Oh dia double ya maksud maksud aku coba back to register sample. Register sample. Heeh. Kalau udah regis itu aku pikir langsung...
**Anggota Tim 2:** Gak nanti muncul di sini dia harus submit dulu beneran submit. Nah ini kan menunggu lagi men. Gua kan knya kemarin belum jadi.
**Anggota Tim 1:** Si status coba si statusnya. Nih masih...
**Anggota Tim 2:** Oke bagus.
**Anggota Tim 1:** Heeh. Terus next. Nah kalau ini silakan tadi tadi udah submit tuh atasannya. Eh usernya. Nah ini si atasannya.

**[6]**
**Anggota Tim 2:** Iya sinal pro. Proof aja ya. Prof.
**Anggota Tim 1:** Iya coba. Terus ada setuju. Coba yang sudah disetujui berapa? Tiga. Ini kemarin, ini kemarin.
**Anggota Tim 2:** Iya belum disubmit. Oke semua. Oke. Next. Nah.
**Anggota Tim 1:** Eh back to sini. Ini perlu enggak ya? Ini bisa. Oh, apa boleh dihapusin cuma informasi ini informasi ini? Heeh. Kayanya...
**Anggota Tim 2:** Informasi development doang sih.
**Anggota Tim 1:** Enggak perlu ya.
**Anggota Tim 2:** Iya. Ini bisa diapus.
**Anggota Tim 1:** Oke. Terus lanjut. Nah, ini ini untuk yang coba memberikan analisa apa nih? Ini vis sebenarnya di submit. Nah. Oh, oke.

---

### Bagian 2: Alokasi Pekerjaan dan Persiapan Analisis (Allocation & Preparation)

**[7]**
**Anggota Tim 1:** Nah, ini kan bisa di... coba perlu gua perbete. Nah, ini loket ke... nah, loket tuh yang ngerjain. Nah, ini kan ini kan supervisor nih. Supervisornya lab yang nerima toh. Sign dulu sa siapa? Nah, kan ada di tinggal location yang mana tadi itu yang ini 1vise nih ke... misalkan ke IKU atau ke aku deh ke aku deh toknya ada. Oke. Yes. Terus misalkan next Beda itu poin-poin di modul. Nah, ini di modul model. Heeh. Nah, ini. Heeh. Ee untuk alatnya ini kan mesti tahu ini alatnya apa aja berarti kalau untuk alat dia ketik manual atau gimana? Ma.

**[8]**
**Anggota Tim 2:** Oh, pilih dong, Guys. Ketik. Eh, berarti kita kan tahu alat itu cuma alat daftar alatnya. Alat-alatnya. Ah, itu gunanya admin. Admin kan. Ini kan kalau kalau orang user bisa langsung milih dong. Milih aja.
**Anggota Tim 1:** Oh, gimana caranya si admin bisa nambah nambahin.
**Anggota Tim 2:** Yes. Oke.
**Anggota Tim 1:** Biar aku enggak ngomong ke IT terus. "Mas Fatur mau dong nambahin ini." Kasihan kan Mas Faturnya. Nah aku tidak mau. Mendingan kita buat aku tuh penginnya bikin program yang ribetin kita di awal tapi at the endnya tuh kayak ya udah kalau udah implemented tuh enggak yang IT tolong dong ini gitu.

**[9]**
**Anggota Tim 2:** Jadi bisa pakai sendiri kan di sini.
**Anggota Tim 1:** Betul gitu. Nanti nanti Nah, itu gimana caranya kalau admin? Kalau ini kan oke anu ee... tapi admin ya. Kalau kalau user ini kan admin nih. Cuma kalau user kan dia otomatis langsung yang buka ini kan.
**Anggota Tim 2:** Iya. Kalau admin berarti bisa bisa sih nambahin langsung di sini.
**Anggota Tim 1:** Heeh. Admin misalkan e entarlah barang kamulah ya. Gimana caranya nampilin itu ya kan?
**Anggota Tim 2:** Iya. Kan sudah langsung.
**Anggota Tim 1:** Heeh. Atau bisa dikonnectkan ke suat aku tahu gimana guys. Coba ini kan ini kan daftar peralatan nih.

**[10]**
**Anggota Tim 2:** Iya. Coba back to pilih modul. Di sini itu ada modul nanti maintenance and calibration buat semua equipment alatnya ada harusnya. Nah, dari sini sudah ada, dari sini berarti bisa dikonnectkan ke situ. Paham kan maksud itu? Enak enggak sih kayak gitu?
**Anggota Tim 1:** Iya. Ya benar kan?
**Anggota Tim 2:** Iya bisa. Daripada kamu bikin ini kan masih alatnya terdaftar nol semua enggak ada. Yi guys. Nah back to pilih modul laboratory dada. Nah oke ya. Terus ini, ini rest eh tadi preparation, ini kan alatnya ini. Yah itu udah...

**[11]**
**Anggota Tim 1:** ...itu untuk GCOnya coba bawah lagi. Oke. Oke. Totnya oke lanjut. Repair. Repair. Kalau unreif apa? Unreive.
**Anggota Tim 2:** Unr tuh dia eh dikembalikan.
**Anggota Tim 1:** Oh, nih dihapus. Di pilih dulu kan ini ya direserve lagi reset lagi allation ini pas dikembalikan itu kalau di... iya oke terus habis itu oke ok nah coba coba ini ini apa nih instrumen oh benar benar kayak gini tadi nah kan pilih tempat alatnya beda-beda t he status apaan status belum dipilih kalau dipilih kan baru sudah mantap cakep Dah senang ini.

**[12]**
**Anggota Tim 2:** Oke. Oke. Bawa lagi. Bawa lagi. Eh bawa lagi. Coba ini apa nih? Status not... Oh, not start tu karena belum diinput result entry ya.
**Anggota Tim 1:** Yang mana status not started.
**Anggota Tim 2:** Iya karena kan belum dilanjutkan buat analisisnya.
**Anggota Tim 1:** Oke coba kalau lanjut. Ah sori. Nah bedanya lanjut sama prepare apa orang?
**Anggota Tim 2:** Eh ini yang kita mau dipakai tadi kan e tadi kan kalau misalkan kita balik lagi ar. Sudah enggak ada kan? Hentar coba kita pergi semua biar ada dua lah ke sini.
**Anggota Tim 1:** Heeh. Soalnya aku bingung kayak kapan kita harus kalau kayak gini nih kamu klik register...

**[13]**
**Anggota Tim 1:** ...sama klik lanjut apa bedanya?
**Anggota Tim 2:** Register dia cuma nambahin nambahin datanya kalau lanjut ya beda lagi berarti.
**Anggota Tim 1:** Oh next to step-nya ya.
**Anggota Tim 2:** Next. Iya beda next to sama register beda. Kalau register tuh dia cuma nambah data. Oke kita ngregist langsung ke selanjutnya. Oke paham. Udah back tool lagi tadi buat baru.
**Anggota Tim 1:** Oh matian. Yang tadi aja udah paham. Result entry terus result I result entry entry. Nah. H. Nah, ini masih kan harus baca file ini aku kalau misalkan baca ini kan dia ngebaca tapi kan belum ada...

---

### Bagian 3: Sesi Presentasi Awal dan Transisi Ke Ruang Konferensi

**[14]**
**Anggota Tim 2:** ...parameter.
**Anggota Tim 1:** Parameternya tidak dikenali kolom parameternya enggak dikenali bernya sudah dikenali CSP-nya. Oke kalau gitu terus ada contoh CSV-nya dan itu harus kolomnya itu harus fix dia enggak bisa kalau beda berarti. Oh, manual berarti kalau kolomnya. Oh, kalian bertiga nih. Aku ajak aja sudah ketemu sama Pak Aul. Jadi, Pak Aul itu analisis sini. Jadi, dia yang biasa ngotak-ngatik GC ya. Aku bilang tadi ada software dan lain-lainnya. Yang bagian ini aku tuh sebenarnya banyak gitu, tapi aku kan enggak tahu nih perlu tahu si Snya itu kayak gimana. Kalian ikut aku, kita presain dulu tahap awal tadi sampai sini.

**[15]**
**Anggota Tim 1:** Nanti ininya langsung dia kasih biar dia ngasih ke kalian.
**Anggota Tim 2:** Oke.
**Anggota Tim 1:** Tapi so far dari awal sampai ini aku udah oke aja sih. Cuma kayak kata-kata apa nih? Telkom area gini-gini. Nah, ini ini file aku. File. Oh, iya. Oh, file kamu ya. Ada ininya ya?
**Anggota Tim 2:** Iya. Engak anu file ini ak.
**Anggota Tim 1:** Iya. Iya. Oke, siap. Ayo sudah kita ke ruang belakang aja conference biar bisa depan-depan sekarang dong. Gitu aja ya. Oh, sebentar bentar tu ini coba pilih modul lainnya. Kalian ngerjain satu orang eh salah tiga orang satu modul.

**[16]**
**Anggota Tim 2:** Oh. Untuk semua ini e yang ngerjain kamu semua. Oh, kamu semua. Oke.
**Anggota Tim 1:** Iya. Oh. Oh. Aku pikir kayak misalkan nanti f ngerjain yang itu.
**Anggota Tim 2:** Enggak mereka ada kerjaan lain yang bukan kerjaan balance.
**Anggota Tim 1:** Oh iya iya iya. I sih i banyak ya berarti kerja lu ya. Bins doang tapi banyak ya.
**Anggota Tim 2:** Yah lumayan.
**Anggota Tim 1:** Ye. Hah? Nanti coba nanti dia harus lihat aja. Nah coba QS-nya buka Q eh QMS tadi. Nah ini tuh udah oke tau. Bentar B tuh ininya. Aft SK kemarin kan udah ya itu ya aku ini udah ngeview sampai mana sih yang ini...

**[17]**
**Anggota Tim 1:** ...ini udah coba coba cek lagi sampai kaji ulang dokumen sama kan udah kemarin udah aku iniin.
**Anggota Tim 2:** Udah.
**Anggota Tim 1:** Coba yang quality assurance-nya internal audit ini apa nih internal audit coba buka yang fal-fal fal ininya ya.
**Anggota Tim 2:** Iya harus harus dipenuhiin semua.
**Anggota Tim 1:** Back to bawahnya agenda internalnya ini kalau ini gimana agenda coba terus mau print eh sori sori coba in sor Ini ini agenda 6 but agenda agenda tambah agen isi agenda baku ah kalau mau ini ini apa nih outputannya ada ini. Eh coba ke kanan kanan bisa diedit ini agendanya bebas banget.

**[18]**
**Anggota Tim 2:** Iya kan ini kan kemarin dari FLA sekian.
**Anggota Tim 1:** Iya. Waktu itu kita buat ini apa ya? Aku lupa ya. Yang mana? Kenapa kita langsung buat agendanya di sini ya?
**Anggota Tim 2:** Mana langsung masukin aja ke yang lihat soalnya yang terkenal juga mirip aja sebenarnya.
**Anggota Tim 1:** Maksud aku tuh outputannya apa kalau udah aku tahu gini. Ini kan cakai agenda doang berarti agenda itu kalau kamu tahu FLK04 enggak? Aku udah ngasih kan FADK04-nya.
**Anggota Tim 2:** Ada.
**Anggota Tim 1:** Kayaknya kalau yang aku tangkap kemarin tuh maksudnya gimana caranya nanti kayak langsung tinggal nge-print gitu loh poster.

**[19]**
**Anggota Tim 1:** Coba buka adik 04 bingung deh itu yang itu apa ya itu ada di lagi kujar adk Udah back. Eh tapi salah entar saya exit aja kayaknya ini agenda beneran ini agenda. Eh ini harpus aja deh. Ini kayaknya enggak ada deh. Harusnya internal yang ek yang termasuk eksternal coba. Kalau lihat...
**Anggota Tim 2:** Iya sama sih karena kan masih kosong.
**Anggota Tim 1:** Heeh. Ininya coba atasnya ini. Ini oke. Ini tuh benar-benar kayak ada item yang harus di... Iya. Tapi kalau yang agenda ini loh, Jar. Aku enggak ada tambah agenda. Coba coba K Mas agenda lain-lain.

**[20]**
**Anggota Tim 2:** Nah, itu...
**Anggota Tim 1:** ...berti enggak usah. Enggak usah ini agenda ini atau sebenarnya coba atas agenda internal auditnya enggak ada ya. Harusnya masuknya sini no.
**Anggota Tim 2:** Yang mana? Di situ di bagian kayak gitu. Agendanya.
**Anggota Tim 1:** Heeh. Diunggah.
**Anggota Tim 2:** Oh, diunggah berarti.
**Anggota Tim 1:** Heeh. Interal juga berarti gitu.
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Oh, boleh. Oke. Ah, ya. Udah temuan nih. Coba tambah temuan audit ya. Dijelasin aja teman di atas di audit yang ngapain. Oke deh. Ini nih entar deh nih ada review-nya aku sendiri. Kita yang tadi dulu aja ya.

---

### Bagian 4: Pembahasan Arsitektur LIMS & Struktur Menu Utama

**[21]**
**Anggota Tim 1:** Oke, kita ke conference belakang. Oke. Lap. Ya tahu kan perkara sebelah ada ada pacar se ikut aku aja deh gini catatan pijar aja ee dari luar luar luar dari dashboard awal. Iya nah login patnya gini Pak jadi dia tuh nanti kayak gini cuma secara tulisan-tulisannya aku belum kepikiran banget sih apa yang masuk dalam ini bawahnya coba. Nah, nanti dia bakal ada juga kayaknya labuh kayak gimana gambarnya entar diganti ya gambar ya. Ini terus nanti di bawahnya juga ada visi-isinya lab tuh kayak gimana termasuk juga nanti ada kebijakan itu terus juga ada annual reportnya kita itu seperti apa. Jadi aku rencan annual report kayak ya report tahun kita ya. Terus di bawahnya fasilitasnya tuh kayak gimana? In case ee ada orang lain yang enggak tahu gitu ya pengin apa. Jadi dia kebayang. Tapi benar-benarnya yang pengetahuan aja sih. Terus di bawahnya lagi ada news-nya nanti misalkan kita ada apa ada ISO kah ada external audit itu bisa tahu gitu news-nya kita ada baru login. Nah login itu nanti di dalam login ini kita ada beberapa modul gitu ya modulnya tadi ada laboratory data, mental calibration, laboratory inventory untuk gudang envir kalau dari Mbak Tia cuma minta storage doang tapi sih rasaku kenapa enggak sekalian di eh apa ya digitalisasi aja gitu-nya teman-teman EC. Terus juga ada manpower and scheduling tuh dari gua dan supervisor tuh kan biasanya ada kayak excel yang training...

**[22]**
**Anggota Tim 2:** Heeh.
**Anggota Tim 1:** Nah itu entar kalau bisa diubah juga dimasukin sini aja. Jadi biar enak gitu terintegrasi semua. Terus masuk juga QMS. QMS ini dia kaitannya sama eh all item tentang ISO yang ada di GDP kita semuanya nanti bakal ke sini ke QMS. Library ini terakhiran aja. Jadi harapannya sih kayak buku-buku di library itu bisa ter connect. Jadi kita tahu gitu misalkan mau cari apa nih? Mau cari sesuatu katakanlah mau cari ee suatu materi itu tinggal ee search aja nanti ee apa namanya br itu sudah terscanning dan juga gitu jadi kita bisa baca juga by sofal ya tanpa harus buka-buka buku di sana gitu terus media center cuma untuk admin buat masukin apa annual report doang coba sekarang ke laboratory data laboratory data ini kayak pods Pak cuma versi advance-nya gitu.

**[23]**
**Anggota Tim 3 (Pak Aul/Supervisor):** Nah eh kalau aku dari nama yanya kan semua itu data. He. Jadi kalau laboratori data itu dari penamaan apakah kita mau pakai nama lebih lain soalnya kan semuanya tuh data.
**Anggota Tim 1:** Boleh kalau mulai apa tuh?
**Anggota Tim 3:** Nah, itu masih masih open sifatnya gitu terserah tergantung kontennya nanti. Tapi kan beberapa judul kayak main calibration udah eh maintain calibration kalau mau dimasukin dalam QMS ke QMS. QMS QMS itu dia...
**Anggota Tim 3:** ...kalau menurut saya ini e menu utamanya terlalu banyak.
**Anggota Tim 1:** Oke.
**Anggota Tim 3:** He. Kalau bisa bisa empat doang gitu atau lebih enak...

**[24]**
**Anggota Tim 3:** ...atau tiga. Jadi kan kita dari ini dari sisi experience kita ya ee patung per kategori kali power dan ini mungkin kan ee workout sistem atau apa gitu.
**Anggota Tim 1:** Oke dulu ya.
**Anggota Tim 3:** Heeh. Tapi maksudnya ee biasanya kalau bikin program itu mmm map-nya dibikin dulu atau ya sudah ya?
**Anggota Tim 1:** Harusnya ada map-nya. Cuma kan kayak karena kemarin kayak ya udah kita...
**Anggota Tim 3:** Berarti integratednya gampang enggak buat pindah-pindahinnya?
**Anggota Tim 2:** ee gampang lumayan gampang gampang ya kita kalau gampang...
**Anggota Tim 1:** Bisalah. Iya iya. Oke. M itu harus ya yang kemarin di gemparan gitu ya...

**[25]**
**Anggota Tim 3:** ...yang mana? Eh M ya untuk untuk max developer itu ngerti enggak tanpa adanya pesa? Kalau kita kan misalnya di engineering tuh ini bas-nya begini nih ewingnya. Kan kalian kan temporary di sini bakal peganti ke yang lain emang ada workflow-nya kayak kemarin yang paran gitu ya jelasin kan ketika kita mau buat otomasi sesuatu tuh harus emang ada workflow-nya.
**Anggota Tim 2:** Di sisi kemarin kita tuh sudah ya udah mulai duluan aja karena kan Mas...
**Anggota Tim 3:** ...tapi bisa digambar belakangan?
**Anggota Tim 2:** Bisa.
**Anggota Tim 3:** Soalnya sebelum kalian lift ini kan biasanya...

**[26]**
**Anggota Tim 2:** ...iya harus harus bisa dibaca oleh orang lain yang e... yang ngelanjutin.
**Anggota Tim 3:** Yang ngelanjutin gitu.
**Anggota Tim 2:** Iya karena kita sebelum lulus kita disuruh buatin kayak functional dokumen gitu ya berarti bisa berlanjut ya ini ya.
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** Ok nah terus berarti tadi PM kay calibration masuknya KMS aja ya?
**Anggota Tim 1:** Oh Oke.
**Anggota Tim 3:** Nah, misalnya bentar ee kita bori data itu berarti kan sebenarnya hasil uji ya. Hasil uji kayak ee benar-benar kayak mini LIMS. Heeh. Full kayak gitu kayak PODS lah. Coba kita buka dulu. Buka coba. Berarti cuman tes risal kan?

**[27]**
**Anggota Tim 1:** No. Buka buka. Iya. Iya. Ini laboratory data kah?
**Anggota Tim 2:** Iya. Ya. Laborat data. Nah, jadi laboratory data itu di sini itu dia ada dashboard-nya gitu, Pak. Tapi dashboard-nya masih belum ini ya, belum kayak yang aku mau nih intya ada dashboard. Terus coba buka sampel workflow dulu. Sample workflow itu mulai dari register sampel kita nanti bisa ini kurang lebih sama kayak PODS cuma lebih in detail gitu misalkan proses trend tapi ini belum disesuaiin ya ee apa namanya terkait description-nya. Pilih sembarang misalkan ini gitu. Nah nanti dia bisa nih kan dalam suatu sampel katakanlah sampelnya sampel apa 48 kan sudah tahu tuh parameternya apa aja ya kan. Nah, ketika orang mau milih parameter itu tuh bisa sebenarnya parameter yang mereka minta aja atau nanti all gitu jadi bisa ditikt. Jadi enggak semua parameter yang diiniin.

---

### Bagian 5: Detail Teknis Alur Registrasi & Kode Sampel (RLS, Substance, & Sample Codes)

**[28]**
**Anggota Tim 1:** Ini kerecord kan kalian?
**Anggota Tim 2:** Iya saya record.
**Anggota Tim 1:** Oh record. Jadi enggak semua parameter gitu yang di ee apa namanya analisa mereka bisa milih lah. Itu nanti ee ini ee bisa langsung saya open di browser saya juga enggak ya? Masuk PTB juga Pak.
**Anggota Tim 3:** PTB masuk.
**Anggota Tim 1:** Oh di atau di zoom di...
**Anggota Tim 2:** Oh bisa direkord pakai OBS kok enggak bisa harus punya akses ke OBS bisa.
**Anggota Tim 3:** Kepada seluruh pemira dan berapa?
**Anggota Tim 2:** Eh 8103, berapa 10, 10 yang ini e titik 187 titik 8103. [Suara Pengumuman Kampus/Kantor] Sel diperdengarkan Bapak dan Ibu dimohon meninggalkan aktivitas sejenak dan segera berdiri tegak dengan sikap bisa emang bisa menalkan tangan dengan ibu ada kehidupan atau kerja masing-masing. Tunjukkan rasa hormat dan wujudkan cinta kita itu masih nah sample tap-nya apa submiternya siapa ini sudah connect juga ke misalkan dia mau submiternya sesekar gitu ya.

**[29]**
**Anggota Tim 2:** Iya. Data poinnya perlu kita settingnya sample poin ya list sample point.
**Anggota Tim 1:** Iya sample po. Nanti kita kasih infonya itu ke kalian nanti kalian masukin ee listnya atau seben gimana yang kalian lakukan ada ada ininya enggak? Ee sebelum sebelum masuk ke web ini yang kalian lakukan itu gimana sih? Ee maksudnya? Ee bikin code-nya itu tampilannya gimana bisa di-show aplikasi atau di pakai pakai dia benar-benar cuma kayak... Apa yang coba Indonesia merdeka merdeka tanahku yang... kalau mau e bisa sih kalau login ngat soft catod-nya.

**[30]**
**Anggota Tim 1:** ...gimana-nya boleh juga masuknya. Bukan kayak misalkan kan kamu mau ngotak-natik silips ini, terus kan kamu kayak mau apa ya? Misalnya mau buat nih kayak misalkan aku sudah jar tambahin ini tambahin itu. Nah, kamu buat di cloud-nya tuh kayak gimana promnya? Kan promnya yang kamu ini kan.
**Anggota Tim 2:** Iya. Pertama kalau misalkan karena ini kan harus login SSH juga berarti kita ee kasih akses SSH ke cloudnya dia.
**Anggota Tim 1:** Oke. Nah, kan kita sini eh salah subscribe. Masuk l. Ini apa nih coba soknya kan?
**Anggota Tim 2:** Iya ini yang jar ini kalau misalkan itu kita kasih SSH yang ke cloudnya dia.

**[31]**
**Anggota Tim 1:** SSH yang ke...
**Anggota Tim 2:** ...iya biar login ke...
**Anggota Tim 3:** ...nah misalnya gini kita ee kayak pengin lab itu bisa update eh list misalnya tadi kan ada nama plan kan plan 1 2 3 4. Nah itu memungkinkan dilakukan di kita bisa atau IT?
**Anggota Tim 2:** Bisa.
**Anggota Tim 3:** Bisa?
**Anggota Tim 2:** Kalau itu bisa langsung admin di versi admin aja. Karena kan kita ada yang paling tinggi itu admin dia bisa ngotak semua. Tambah database segala rupa itu di level admin.
**Anggota Tim 3:** Oke.
**Anggota Tim 2:** Jadi enggak perlu ke pihak IT jadi langsung bisa gu admin doang.
**Anggota Tim 3:** Oh berarti di delet nama parameter gitu-gitu bisa.

**[32]**
**Anggota Tim 1:** Jadi kita coba buka yang ini kalau ee kita cara kita nambah, nambah. Jadi nanti fungsi ee data nya dari kita.
**Anggota Tim 3:** Yes, betul. Sebenarnya bisa dari kita, bisa dari maksudnya kalau tahap pembuatan ini mereka aja gitu kan.
**Anggota Tim 1:** Coba buka yang itu kayak cara nambahinnya tuh loh, Jer.
**Anggota Tim 2:** Nambahin mana?
**Anggota Tim 1:** Cara nambahin apa namanya eh parameter coba yang diarch itu tanda search yang tanda search yang ini substance. Oh, yang ini kan bisa lu nambahin add. Dia se adminnya di plan berapa unit berapa sub unitnya judul-judul yang kayak short location substance itu bisa diganti sama admin juga atau enggak?

**[33]**
**Anggota Tim 2:** Nah, itu enggak bisa.
**Anggota Tim 3:** Nah, sesuai gimana? Karena kan ada beberapa penamaan yang kita pengin ee secara penamaan lebih universal untuk industri kita. Misalnya kayak substance, substance kan eh jenis sampel misalnya gitu karena itu nanti dari IT ya.
**Anggota Tim 2:** Iya kalau itu dari IT.
**Anggota Tim 3:** Oh oke oke oke. Berarti kami dari dari user bisa ng-feedback "ini harus ganti ini teksnya".
**Anggota Tim 2:** Bisa kalau itu bisa.
**Anggota Tim 3:** Nah dari sini ada yang mau diubah enggak Pak?
**Anggota Tim 1:** Gimana ya? Ad add dulu add tadi kan ada apa aja tuh soalnya ada listnya.

**[34]**
**Anggota Tim 1:** ...add dulu kan substance itu kalau yang dari ini dari sini masih adop dari ini LIMS ya. Ini source dari ngfloning dari ini source apa si tampilannya itu kita jamina ya fully banyak.
**Anggota Tim 3:** Oke oke ya enggak enggak perlu-perlu. Ya tinggal tapi sebenarnya kita sudah ngelihat dalamnya.
**Anggota Tim 1:** Udah.
**Anggota Tim 3:** Udah.
**Anggota Tim 1:** Nah dari Williams itu udah kayak gini nih nah dia itu substance itu berarti kayak kode e apa ya kode kode kode sampel yang sudah rutin gitu loh. Kode sampel. Substance itu kode sampel yang sudah rutin kalau misalkan kayak misalkan kayak milk nih ya udah entar nomornya berapa kayak atau enggak k 48 itu punya kode sendiri gitu. Sebenarnya di kita kan enggak ada...

**[35]**
**Anggota Tim 1:** ...e sekaligus penerapan gini CF kita kan ada ada si pekerja itu enggak boleh tahu satu apa dihadapin analisis.
**Anggota Tim 3:** Iya. Jadi ini itu nanti level ee nanti begitu bicara penyampaian informasi yang kita sampaikan bukan bukan nomor sampel bukan bukan sampel poin enggak. Eh sampel 101 sampel 103 gitu semua.
**Anggota Tim 1:** Iya sekalian akhirnya kita makin muncul sampel sama si kode kode sample laboratory. He. Nah, itu sampel lab-nya apakah kemudian ee muncul penapannya di sekaligus?
**Anggota Tim 2:** Bisa aja sih sebenarnya. Cuma kayak gitu tuh teman-teman bisa meminimalisir teman-teman kayaknya gitu ya.

**[36]**
**Anggota Tim 3:** Iya. Cuma gimana? Tapi kan mau enggak mau harus tahu Pak sampelnya dari mana?
**Anggota Tim 1:** Kalau dari mananya misalkan jam 48 rutin. Heeh. Kalau rutin kan di luar ISO. Heeh. Jadi yang rutin kan cuman tipe sampel aja.
**Anggota Tim 3:** Tipe sampel ya.
**Anggota Tim 1:** Makanya kayak sama itu enggak kita enggak ada enggak ada ketertarikan tentang ini sampelnya dari mana kita bekerja, kalau sampelnya apa gitu. Misalkan sampelnya apa misalnya resin sampelnya kan kita tetap tahu.
**Anggota Tim 3:** Iya tapi kan jenis sampel bukan sumber sampel karena...
**Anggota Tim 1:** Oh iya benar. Nah kalau di sini kan dia enggak wajib kan isiannya tuh dia yang wajib itu Substance...

**[37]**
**Anggota Tim 1:** ...misalkan di resin tadi punya resin kan rutin ya. Nanti di level user berarti tinggal drop down menu ya.
**Anggota Tim 3:** Yang ya mana?
**Anggota Tim 1:** Ini kan sekarang statusnya dari admin kita.
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Setelah selesai kita ee... jadi kalau yang aku pahamin ya ini kemarin gini dia itu user ini kan admin kita. Tapi user itu bisa add sample misalkan katakan kelas non rutin tapi sampelnya sampel baru belum ada nih di daftar list kita. Mungkin dia mbak tambahin dulu dong enggak mungkin.
**Anggota Tim 3:** Betul. Tapi kan itu yang yang khusus yang repeatable kita bikin dropdown menu.

**[38]**
**Anggota Tim 1:** Iya itu ada.
**Anggota Tim 3:** Oh.
**Anggota Tim 1:** Yang untuk rutin toh.
**Anggota Tim 3:** Iya yang rutin atau yang yang berulang gitu. Kadang di user juga ee misalnya bulan lalu ng-request sample point ini, parameternya A B C D F G. Selanjutnya ee berulang lagi. Mereka enggak perlu ngetik bater berulang. Berarti kita kita dari sisi admin tahu. Oh ini itu bakal jadi masukinlah ke L. Heeh. Nah, itu udah ada kan coba kalau ini kan add nih misalkan nih add. Nah, ini di sini. Nah, misalkan nih dia udah ini tadi kan add itu untuk kayak misalkan ada substance yang belum pernah ke record. I betul user bisa nambahin open admin siapapun Pak.

**[39]**
**Anggota Tim 1:** Nah, misalnya sudah masuk katalog ya misalkan apa tuh cooling cooling water gitu misalkan coba 4 E15 misalkan 4E15 di select, select pilih. Nah, ini kan dia udah ada itu ininya misalkan dia parameternya klorin atau yang lain ya ada tiga parameter gitu jadi dia udah ngingin sendiri gitu di mana dia di substance. Tapi kalau misal sudah masukin substance, misalnya kita sudahudah masukin substance terus dia nanti ketambah di dropdownnya gitu drop jadi enggak usah ngetik manual.
**Anggota Tim 2:** Itu sudah ada. Diklik substance masukin beneranak belum ada ya?

**[40]**
**Anggota Tim 1:** ...belum Tesaking duluan satu apa gitu. Sebenarnya buat apa? Sebenarnya tuh kita sih enggak perlu sih, kita enggak ada text server itu cuma kayak ya biar setiap ini ada nomornya aja kayak misalkan oh 48 detect itu sekian nomor sekian 48 atau sampelnya air apa ya bukan berdasarkan kita tuh ada kategori jadi sampel. Heeh. Misalnya eh water eh water itu kodenya...
**Anggota Tim 3:** Matikan?
**Anggota Tim 1:** Itu kodenya kode sampel, kode kode sampel, kategori sampel yang kita terima yang diturunkan menjadi kode.
**Anggota Tim 3:** Iya itu maksud aku. Nah...

**[41]**
**Anggota Tim 3:** ...nah substance itu kan kita melihatnya ke similarities dengan pengujiannya eh misalnya yang rutin ya karena saya pakai simbol kalau x itu berarti eh non-rout yang bisa di-type anything.
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** Misalnya kayak ada misalnya kategori pertama ya ee vapor hidrokarbon misalnya. Terus kedua liquid fed hidrokarbon. Heeh. Terus eh fuel liquid fuel. Nah, itu punya masing-masing punya model, masing-masing punya model.
**Anggota Tim 1:** Oke. Kalau dari situ ee lanjutannya tadi... ini belum ke share screen ya? Ah, mati share-nya itu.

**[42]**
**Anggota Tim 3:** ...kalau itu yang kita, dia pop-upnya gak ikuti plan. Kalau code itu pajak he biasanya begitu. Misal contoh E misalnya kita di sini kan ee katalis. Katalis itu kan other chemical misalnya X1. Betul. Dan berarti kan kita mencari kalau cari X1 berarti semua ada katalis ada chemical. Jadi di sample type kita itu tahu X1 strip nomor series urutan.
**Anggota Tim 1:** Eh bentar dulu. X1, X1 strip tahunnya, tahun sekarang analisis ya.
**Anggota Tim 3:** Iya. Baru unit number.
**Anggota Tim 1:** Unit number dari sample.
**Anggota Tim 3:** Iya. Iya, itu sampel sampel. Itu kode sampel itu yang diterbitkan di LIMS.

**[43]**
**Anggota Tim 3:** Yes, betul. Nah, kalau yang X nah yang masuknya substance itu adalah X1-nya saja.
**Anggota Tim 1:** X1-nya saja nanti bisa penamaan di sini bisa langsung dipakai untuk penamaan sampel karena enggak install. Berarti kan rumus di ee...
**Anggota Tim 3:** Oh, iya. Heeh. Benar.
**Anggota Tim 1:** Oke. Ini kan di level user yang mfine. Eh, sori ini ada feedback ini enggak? Misalnya kan substance port ini bisa ditulis sama user juga?
**Anggota Tim 2:** Bisa.
**Anggota Tim 1:** Bisa?
**Anggota Tim 2:** Bisa in case eh user mengatakan bahwa benda ini masuk kategori A tapi lab bilang ini bukan kategori A nih subsnya tipe tipe B gitu.

**[44]**
**Anggota Tim 1:** ...kita bisa ng-review ngchange bisa?
**Anggota Tim 2:** Bisa. Bisa. Bisa diedit. Bisa diedit dari kita.
**Anggota Tim 1:** Bisa diedit dari kita nomornya heeh. Jadi yang ngedit siapa kemarin tuh ngedit aku bilang dari si supervisor kita atau dari analisnya ya dua-duanya bisa ya atau bisa deh.
**Anggota Tim 2:** Iya ya. Iya.
**Anggota Tim 1:** Nah, yang belum connect tadi kalau di sini substance ini gimana ya? Enggak kebayang kita kan kalau setiap LHU setiap analisa itu punya sampel ee nomor nomor sampel.
**Anggota Tim 3:** Iya nomor sampel.
**Anggota Tim 1:** Iya kan nomor sampel tuh anggaplah A1 2026 tahun analisanya strip kode unique number-nya itu A1 itu adalah substance sampel n di sampel...

**[45]**
**Anggota Tim 2:** ...iya.
**Anggota Tim 1:** ...bukan n sampel kalau ada sampel itu disesuaikan sama itu tadi ya yang kayak e subsent code, subs code eh subs code tahun sama unit tahun sama ini. Nah misalkan substance itu kan banyak substance itu misalkan dia substya padat atau eh paper apa gitu atau misalkan dia substennya w gitu lah ya itu kan masing-masing punya kode depannya A1, A2, A3, B. Nah,
**Anggota Tim 3:** Iya.
**Anggota Tim 1:** ...itu nanti disesuaikan sama sampel. Jadi ketika misalkan orangnya milih ee si substance-nya apa gitu sampelnya apa merujuk kepada nomor si substance-nya tahun analisanya kapan di tahun ini misalkan sama unit numbernya tuh yang random tadi...

**[46]**
**Anggota Tim 2:** ...yangut berarti kalau misal di pilih sub code nanti akan muncul tuh kayak sampel code gitu yang kayak sesuai sama absentnya.
**Anggota Tim 1:** ...itu kalau kita udah coba lu ini coba bentar bentar sel aja terus kamu klik coba yang round tuh apa nih? Yes. Select. Nah, ini nomor nomor kode sampelnya di mana sih J? Pas regis ya. Ini kan udah nih misalkan coba atasnya lagi. Coba ee pilih dua sampel jangan satu sampel of sampelnya cuma dua. Sample itu dua. Coba regis.
**Anggota Tim 2:** Entar harus diisi dulu.
**Anggota Tim 1:** Diisi dulu. Ternyata enggak ada.

**[47]**
**Anggota Tim 1:** Oh iya. Bentar lagi nanti masuk email email Ini kan gantiin form request laboratory berap yang depan? Jadi ganti form request laboratori.
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Berarti tergenerate pas...
**Anggota Tim 2:** Iya sudah diak diregister.
**Anggota Tim 1:** Iya ini Mbak untuk berarti untuk ee... nah sampel nih sample C. Kalau RLS itu kan kita ada RLS itu apa sih? Ada ininya enggak sih?
**Anggota Tim 2:** Apa?
**Anggota Tim 1:** Kan RLS tuh biasanya RLSA numbernya RLS tahun ya? Sama nomor toh.
**Anggota Tim 3:** Iya. RS akun baru nomor unik.
**Anggota Tim 1:** Nah, itu kalau RLS ya, RLS number. Kita kan RLS number samping kiri.

**[48]**
**Anggota Tim 3:** Iya. Itu formatnya NR itu bukan NRS.
**Anggota Tim 1:** Oh, RLS. RLS strik tahun kita sekarang misalkan 2026 gitu strip unique numbernya. Nomornya tuh ee berapa digit?
**Anggota Tim 3:** Apa?
**Anggota Tim 1:** Unik numbernya tuh? Berapa?
**Anggota Tim 3:** Unit numbernya lima aja.
**Anggota Tim 1:** Lima digit berarti. Oke. Lima. Lima digit cukup. Ini dicatatkan ya ada udah 1% hilang siap. 5 digit mendingan continuous usually gimana kalau di IT eh unit number itu yang predictable atau misalnya nomor continuous saja nomor 1 nomor 2 3? Kalau biasanya...
**Anggota Tim 2:** Continuous sih.
**Anggota Tim 1:** Oh continuous.

**[49]**
**Anggota Tim 2:** Iya lebih enak ke datanya sih yang biar berurut bisa berurut gitu. Bisa diurut biasanya enggak kinus ee biar enggak tert tebakan.
**Anggota Tim 3:** Oh, tapi itu engak bisa. Oh, sudah terbakte.
**Anggota Tim 1:** Iya, misalnya kita kan itu kan unique ID ya, kayak secret passcode lah ya. Kalau di sini secret passcode-nya continuous dia tahu urutan depannya begitu belakangnya asal asal tulis aja gitu karena poin uniknya tadi enggak.
**Anggota Tim 3:** Oh, kalau itu boleh sih. Tapi sebenarnya juga enggak naruh ya walaupun kayak continuous ataupun...

**[50]**
**Anggota Tim 3:** ...untuk situasi ini enggak karena kepakainya cuma sekedar identitas eh letter doang. Enggak enggak langsung proses oke sebagai tadi ya Jar ya.
**Anggota Tim 1:** Iya. RLS tahun punya kita tahun sekarang unit strip unit numbernya nah sampel code tadi itu berarti substance cod-nya.
**Anggota Tim 3:** Substance code strip tahunnya berapa tahun-tahun analisa, tahun sama unik uniknya.
**Anggota Tim 1:** Iya tapi unik unik dari sampel code sama er number tuh sama unik numbernya beda dong. Misal...
**Anggota Tim 3:** Beda dong. Misalnya nih contoh ee 1 RLS nih, kan bisa aja sampelnya 10. Kalau sampelnya 10 kan... RS-nya kalian udah udah lihat belum yang dimaksud?

---

### Bagian 6: Hubungan Koneksi Tim & Kendala Teknis Layar (Zoom/Teams & HDMI)

**[51]**
**Anggota Tim 2:** Belum.
**Anggota Tim 1:** Belum.
**Anggota Tim 3:** Belum. Coba kasih kita buka remote aja.
**Anggota Tim 1:** Nah dari yang minta data ke itu dari PLS kali ya aja. Sudah diakses dikasih akses kali?
**Anggota Tim 2:** Belum belum.
**Anggota Tim 3:** Oh belum dikasih dikasih. Enggak apa-apa enggak bisa ngambilnya. Ya kemarin Pak Henry soalnya gak gak dapat akses mau lihat aja tampilannya seperti apa dibuka. Ganti gak tahu ganti aku belum baru Apa itu tuh di tas di ini? Oh zoominya ya banyak orang harus gitu bisa. Oke. ID-nya berapa sih? Ini pas lagi jalan bisa dilihat?
**Anggota Tim 1:** Bisa. Bisa. Entar bentar. Meeting ID general.

**[52]**
**Anggota Tim 2:** Meeting info ada kan?
**Anggota Tim 1:** Heeh. ID-nya Zoom bisa masuk. 304 304 213 3755. Ini siapa? Password-nya? Kira L besar 4 yah. R besar R besar T kecil 0. T ke masukin lagi kita bisa join 4 L besar. Fitur admin udah ada kan yang kayak approve segala macam tadi?
**Anggota Tim 2:** Udah. Udah ada tanpa login login login. Oh, berarti masuk email Pak jadi anonim.
**Anggota Tim 1:** Enggak?
**Anggota Tim 2:** Heeh. Itu di dia email buat data doang nanti yang dia ngirim email ke otomatis itu ngel ke atasannya buat ngproof atau enggaknya.
**Anggota Tim 1:** Oh iya ya. AT enggak cakap.

**[53]**
**Anggota Tim 1:** Oh ya i. Ini profile care yang tadi yang di awal tuh ada dua profile di ini profile yang tadi itu habis samp itu ng... Ini ini kan iPhone 7 kayak kamu ini iya ini baru ngambil charger. Boleh. Cas di sini ck-nya siap erop. Ini gara-gara naik kayaknya harga itu. Kamu di Pertamina makanya kte cuy apa tingte.
**Anggota Tim 2:** Ya bagusnya tingkat lah ting paling berarti 20 kan ber Tingkatur. Tingkat tuh ringan pula enak juga masuknya. Ini satu udah jadi eh bisa enggak share yang mana mau dikasih 4 L4RT0 bisa enggak?

**[54]**
**Anggota Tim 2:** ...eh ini saya yang share screen saya kan buka podsul mau buka pods kasih akses power dikasih akses aja. Aja itu loh nah oke udah sudah sudah. Eh yang mana awalnya itu oli eh i ya request sih eh salah salah sebelahnya berarti aduh ditransfer lagi transfer lagi gitu tuh dua salah si IR ngasih atau yang Paul yang satunya pertama sudah kasih 4 L ya di sini di P. Hah? Nya di pa aku. Heeh loh bisa pos yang lah bisa enggak teman karena enggak bayar ya aku ini saya ini malah aku loh lah tadi Yang 4 L4Rt yang jadi host...

**[55]**
**Anggota Tim 1:** ...ini gimana sih cara ngubost? Eh, kliknya kamu 4L4 RT0 tuh kamu car itu aku ya.
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Nanti anu titik tiga nanti aja. Terus ini gimana cara bubahnya, Guys? Terus ini terus aja tiga ya. Baik share. Oke, bisa ini screen. Kan berarti situat dari doktor kamu kan lihatnya udah ada kan mau disambungin ke situ biar bilang lihat ini tadi kamu jatuhin ini enggak nyala enggak nyalaek enggak nyala nyala Gimana pakai ini buat gini gila mau matiin ini mega watilah. Aduh bahaya bahaya bisa enggaknya...

**[56]**
**Anggota Tim 2:** ...itu masuk masuk di transkrip Megawati. Jangan main-main kamu Megawati K milih dia kan?
**Anggota Tim 1:** Aku belum lahir sih mungkin Mbak yang milih.
**Anggota Tim 2:** Iya lah kita.
**Anggota Tim 1:** Aku belum sih milih. Kan kamu juga Genzet kamu sih milih Prabowo ya.
**Anggota Tim 2:** Iya Prabowo kan.
**Anggota Tim 1:** Iya jawab sama pelan-pelan kali. Aku sih enggak. Kalau pilih Megawati saya lahir. Kalau pilih... pilih ganjar nanti digratiskan semua bagus yais kan enggak bagus-bagus. Yang penting bukan Prabowo. Saya memilih selain Prabowo.
**Anggota Tim 2:** Ganjar Mas.
**Anggota Tim 1:** Hah? Enggak. Saya memilih yang lain itu bukan karena suka, tapi karena enggak Prabowo jadi siapa?

---

### Bagian 7: Demonstrasi Sistem PODS & Perbandingan Fitur (PODS vs. B-LIMS)

**[57]**
**Anggota Tim 3:** Berapa sih HDMI-nya? Satu ya Windows sih. Window salah. Window itu kalau yang bisa gak dia lagi bisa Iya. I tariknya turun gak bisa. Oke. Nah, SS ini dari siapa? Dari bau, dari sini ya?
**Anggota Tim 2:** Iya. Aku ee screen apa tuh? Screen ini.
**Anggota Tim 3:** Oh. Situ. Oke, ini PODS kita. Jadi sebenarnya masih simpel banget karena guru waktu itu hanya mengubah catatan fisik jadi catatan digital. User itu akan meminta pengujian kita nyebutnya RRS request laboratory service yang RRS online di menu RRS online karena sebelumnya ini pakai kertas.

**[58]**
**Anggota Tim 3:** Nah, tapi sayangnya ini baru putus. Harusnya kan request processing pekerjaan sampai ke reporting itu kan satu chain yang enggak bisa putus kan. Kita cuman request doang. Jadi dapat nomor tiket.
**Anggota Tim 2:** Oh, Mas berarti saya pakai Mas pakai.
**Anggota Tim 3:** Nah, kita lihat ini kan request form misalnya.
**Anggota Tim 1:** Iya, request form ini ee ada sini code-nya itu misalnya kita create ya, create sample type semuanya diketik. Jadi karena enggak ada katalog jadi user bisa suka-suka nulis di sini kan. Pesan cinta pun bisa ditulis di sini.

**[59]**
**Anggota Tim 3:** Oh, itu yang kita tidak boleh memberikan kayak gitu. Lebih baik ee sampel type-nya apa kategori sampel. Entah itu berdasarkan fasenya, asal nya dari mana atau gimana gitu. E tapi sifatnya di user tuh dropdown menu. Oh, berarti ya. Oke. Nah, jadi ini kan masih ketik kan bisa kirim apapun. Jadi nanti ee dropdown menu nanti list menu di eh sampel e type of sampelnya dari kita.
**Anggota Tim 1:** Oke, type of sampel.
**Anggota Tim 3:** Kemudian nanti type of sample si model tadi code-nya itu menurut saya sih eh generated automatically. Jadi yang dipilih sama user itu...

**[60]**
**Anggota Tim 3:** ...bukan si ee kodenya. Karena kode itu urusan internal. Oke. Jadi mereka cuma pilih sampel karena kan ini...
**Anggota Tim 1:** Iya kita kan menyesuaikan dengan yang terbiasa di interface mereka ya.
**Anggota Tim 3:** Ee type of sampel nanti ketik air iba air minum atau tadi ee dari pabrik. Kemudian amount of sampel itu jumlah sampel ujinya.
**Anggota Tim 1:** Iya bisa sini aja. Tapi ini kan sederhana di di kita coba sambil kalau yang tadi ee tadi berapa? 10 10 10 terus. Titik 187 ee titik 2 8103 titik 187 187 titik2 titik2 titik du titik du...

**[61]**
**Anggota Tim 1:** ...ini benar nih. Titik du atas bawah itu loh. Oh titik duit. I 4103 4103 8103. Iya. Admin admin admin 123 ya. Admin passwordnya admin 123. Iya. Astagf password... lagi testing doang. Eh bisa E artinya salah tadi salah kayaknya. Admin, A-nya besar. A-nya kecil semua. Sama admin 123. Maksudnya admin 2 3 kita. Jadi kita cekin gap-nya seperti apa karena memang yang awal itu informasinya ee bisa terbilang apa adanya.
**Anggota Tim 3:** Iya.
**Anggota Tim 1:** Jadi kalau mau kita benahin di sini juga ee bagus. Cuman kategorinya struktur ini tadi kita create sample workflow atas-atas sample workflow register kan source location source location...

**[62]**
**Anggota Tim 3:** ...kan ada tuh kita.
**Anggota Tim 1:** Heeh kalau urutannya gampang aja diganti-ganti ya.
**Anggota Tim 2:** Bisa.
**Anggota Tim 1:** Oh iya. Menu menunya. Oke guys. Free 45 menit. Ponya habis ya kali Ya ma enggak ada yang tips ini. Ini kok langsung langsung kadan putus gitu ya dari...
**Anggota Tim 2:** Enggak ada kok pak.
**Anggota Tim 3:** Apa enggak ada? Juga baru pakai teams di sini. Teams aku telepon tadi. Iya otomatis kode apa eh kode unit eh kode sampel sampelnya. Oh, upgrade, guys. Apa? Upgrade. Upgrade biar ini... enggak sih? Enggak usah kenapa? Kan enggak ada zoom kah, Guys?

**[63]**
**Anggota Tim 1:** Hah? Enggak ada. L enggak ada zoom ya? Tips ada sih pakai tapi enggak tahu ya bisa akses dari kampus ke coba tes. Oh, kalau dari kampus mau lama. Hah? Enggak, enggak ngomong-ngomong dari kampus malah lama. Domainnya kampus kan?
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Ya bisa itu bisa keluar kok. Kenapa enggak pakai Google tuh? Google apa namanya? Google Meet. Google Meet ini juga 40 guys. Heeh. Karena berbayar is about money. Apa ya? J adaak J bisa enggak, Pak? Bisa. Kalau kan enak ini. Unlimited. Kalau ini unlimited. K. Punya kampus doakan pribadimu kayaknya kelimit juga Pak di WA.

**[64]**
**Anggota Tim 2:** ...tapi bisa join Pak Ret? Harusnya susah connect apa teamsnya susah connect apa sih Wnya tim du ya? Oh bisa bisa bisa teams bisa tim enggak kan enggak ada di web langsung di sini tahu ada di web juga bisa mbak bisa ya ini aku di web oh linknya apa team tsmicrosoft.com DT Microsoft lama banget udah ya udah udah kayaknya enggak aja si sakit sakit tiba-tiba kedap-kedip emang enggak fokus itu agak burung gitu daripada ribet kita kasih akses ke kamu pakai buat ini kan connect ke eh Enggak bisa ya kalian kecnya ke enggak pakai VPN ke badan ke...

**[65]**
**Anggota Tim 3:** ...pakai PTB hotspot. PTB hotspot. Oh bisa bisa akses itu.
**Anggota Tim 2:** Bisa.
**Anggota Tim 3:** Berarti kan portal bisa akses. Bisa udah masuk ke production. Oh masuk lu di sini. Nah ini enggak ada ininya kan di sini. Hah enggak ada password bukan itu ada apa dulu yang buat tracking itu. Nah, tuh. Oke. No thanks. Jangan terlalu dekat sama itunya. Nah, online. I online tadi atas atas. Nah, sip. Klik request form. Create, create, create. Nah itu sample. Berarti kalau cocokan dengan links yang terbaru kita itu sampelnya diklik dari sendiri tuh. Wah, kamu geser ah...

**[66]**
**Anggota Tim 3:** ...dia enggak boleh kena sentuhan sentuhan sensitif. Nah, sebnya terus sos ini kalau ngedit tampilan real-time bisa enggak?
**Anggota Tim 2:** Enggak bisa. Ngedit tampilan real-time enggak bisa. Enggak bisa. Paling kalau ganti-ganti kayak gambar yang itu bisa.
**Anggota Tim 3:** Oh ganti gambarnya.
**Anggota Tim 2:** Di media center untuk admin dia bisa ganti kayak card modul dari lab data dan lain itu. Oh oke oke. Jadi source-nya berarti gimana car eh lebih mending ngikutin beberapa ngikutin kalau di itu kan dia ada k unit kanan yang mana sini.

**[67]**
**Anggota Tim 3:** Iya itu itu oke. Ee atasnya sampel kita kan harus ngebedain ini user internal atau user eksternal. Eksternal itu dalam artian siapa? Memungkinkan adanya laboratorium luar untuk ee minta pengujian.
**Anggota Tim 1:** Iya itu. Heeh. Oke. Ee mereka dikasih akses sini juga kan atau kita create manual?
**Anggota Tim 3:** Harusnya akses ini sih. Akses ini berarti kan scale-nya nanti harus harusnya gitu atau fase dua aja.
**Anggota Tim 1:** Fase dua aja sori dua. Soalnya kalau eksternal dia ini masih jadi satu kan sama internal, kecuali dia cuma bisa oh bisa aja jadi dashboard-nya nanti beda. Kalau ini kan kita bisa lihat full ya secara admin yang terlalu eksternal cuma ini sama LHU.

**[68]**
**Anggota Tim 3:** LHU?
**Anggota Tim 1:** Iya toh?
**Anggota Tim 3:** Iya.
**Anggota Tim 1:** Kalau yang aku tahu ya kalau di LIMS-nya RU tuh ya cuma itu sama LHU. Berarti admin yang nge-create sendiri kan yang yang register sampelnya. Yang register sampelnya admin. Aku juga enggak ada register.
**Anggota Tim 3:** Oke. Berarti eh source location-nya itu diganti sample type berarti. Ini ganti sample type. Heeh. Oke. Sample type. Simpel sampelnya nanti sample type itu kategorinya yang tadi air limbah. Air limbah ee... itu substance... apanya? Substance. Nah, jadi dua itu coba kalau misalkan proses tren gitu kalau soft cloud fation coba kamu sudah masukin belum? Enggak ada ini. Oh, belum kamu inputin ya kemarin ya?

**[69]**
**Anggota Tim 2:** Belum pakar ya. Yang mana? Yang kayak misalkan di proses trend itu ada apa aja di apa storage loading ada apa aja. Oh belum banyak. Hm. Oke. Oke.
**Anggota Tim 3:** Berarti sori bentar berarti misalnya ada satu user minta di dua plan atau tiga plan dia harus kreate tiga kali kan? Kalau biasanya gimana?
**Anggota Tim 1:** Sebelumnya karena bisa didefining suka-suka kita ngerti gitu bisa menyampaikan pesan. Jadi ini satu arsitektur bisa tiga tapi merepotkan kita. Jadi lebih baik satu request untuk satu sampel. One request untuk satu sampel area.

**[70]**
**Anggota Tim 3:** Satu sampel satu area? Misal dia enggak bisa... Iya tapi based on area kan bisa misalkan kan areanya sama tapi sampel nya lima kan bukan based on satu sampel. Kalau sori gimana?
**Anggota Tim 1:** Misalkan areanya sama, sama-sama di plan tapi dia ngambil lima botol itu bukan berdasarkan sampelnya. Kalau kayak gitu nanti ribet bagian ee masukin LHU-nya limanya tuh, lima. Misalnya klorida sampel satu berapa, klorida sampel dua berapa ini sampel jadi ke kanan kayak misalkan MDA kita dapat sampel grup MDA kemarin tuh 20 misalkan ke kanan gitu parameternya kan gini...

**[71]**
**Anggota Tim 3:** ...iya.
**Anggota Tim 1:** ...ya udah ke kanan tapi kan dia sama-sama jenis tuh angin di lokasi yang sama. Dari data struktur lebih mending mana? Misalnya gini, kita itu ee si requestor ya, requestornya ee menuliskan misalnya dari satu tempat itu ada lima air gitu. Airnya itu masing-masing ada dua parameter pengujian misalnya pH sama temperatur gitu misalnya ya. Nah, lima-limanya ini lebih baik ee karena dari satu sumber yang sama cuman misalnya ini eh bottom-nya ini middle ini top ini drain. Ujiannya sama, asal sumbernya dari satu unitnya sama ee lebih mending dibikin lima terpisah supaya nanti kita nge-create-nya kan enak tuh sampel pertama tuh apa aja informasinya...

**[72]**
**Anggota Tim 1:** ...ee apa pH sama temperatur berapa kita isi dari sisi admin setelah selesai pengujian.
**Anggota Tim 3:** Iya.
**Anggota Tim 1:** Baru send untuk evaluate. Jadi kalau dibikin ee lima tadi kita bisa menolak salah satu misalnya mereka repot kan bikin lima kali ya, tapi in case misalnya ada sampel yang broken incident misalnya terus mereka enggak ada lagi. Jadi, itu enggak ketolak semuanya. Kalau kalau langsung dibikin satu sampel satu langsung semua itu... langsung lima-limanya. Terus pada saat dievaluasi tiba-tiba ada salah satunya satu error atau pengujiannya malah ee minta analisis sendiri. Ya, ini tambahan ekstra nih. Ada ada temperatur eh bukan temperatur sama pH doang ada warna misalnya gitu.

**[73]**
**Anggota Tim 1:** Jadi kan kita mengevaluate-nya susah.
**Anggota Tim 3:** Iya. Karena per batch request itu adalah bundle. Kalau ini kan per batch itu adalah ya per satu sampel botol tadi. Iya. Kecuali ee ya yang mending kayak gitu ya, satu sampel terakhir sehingga selesai satu sampel itu enggak nunggu teman-temannya dulu bisa langsung submit. Kita update dulu first karena bisa berarti akan banyak LHU-nya. LHU-nya nanti apakah mau ada per nomor tiket? Eh sori LHU ini LHU kan kita generate. Nah bentar aku mau ngelihatin yang punyanya RU V Pak ya. Aku cari dulu linknya. Dia enggak nge-jar Pak dia nge-jader. H kita tuh enggak ideal karena normalnya satu...

**[74]**
**Anggota Tim 3:** ...itu satu sampel itu satu sampel idealnya. Kita kanan pakai Excel zaman dulu aku ingatnya itu kayak ya kan itu juga satu-satu deh kayaknya singkat aku. Kayaknya satu-satu biarin aja bisa sih gampang secara nganalisanya juga ini sih maksudnya secara... nah LHU itu dia bukan LHU gimana ya... Iya. Kalau kita tapi enggak tapi jadi report bisa. Iya tapi keluar LHU kan keluar LHU. Heeh. Oh kalau kita kan sekarang kita ekstra nih, lima ini LHU-nya satu kan. Ya kan kita LHU kan? Betul itu aku maunya ada generasi report jadi bisa dilihat based on kayak PODS gitu by system langsung...

**[75]**
**Anggota Tim 3:** ...dilihat dari report gala dia berbeda dengan... sori. Kalau rutin kan user enggak minta lagi kan? Kalau user enggak... kalau rutin yang biasa kita tutup itu harus create request enggak harus pakai ini?
**Anggota Tim 1:** Kalau di sini aku enggak tahu. Nah di sini tuh aku maunya tetap request sih tapi ribet ya.
**Anggota Tim 3:** Enggak enggak enggak apa-apa kalau mau dibikin request kayak gitu. Kalau nah kalau misalkan dia rutin kan enggak mungkin orang itu operation nih ngreate. Eh sori kalau rutin pun sekarang orang ngreiate dong enggak sih? Engak...

**[76]**
**Anggota Tim 1:** ...enggak. Rutin enggak. Nah maksudku tuh kalau rutin nanti ada patch yang kalau tadi kan nonrutin. Kalau yang rutin itu ada lagi patchnya kita cuma nonrutin aja nih belum ke default. Kita masih nonrutin kan tadi beda. Jadi udah ke default makin ya dia enggak usah ngisi-ngisinya ini kan orangnya tinggal oh ini ini ini ada tambahan ekstra dia bisa nambahin satu ada form buat... dia bisa... mana? Form buat dia perlu ada bakal beda. Kayaknya bakal beda udah share bisa? Oh udah itu. Udah nyambung ininya masih ini ee kita di sini ya. Jadi ini lainnya tool sampel kita request pakai tadi RMS informasinya adalah e ngasih tahu ke kita apakah ee nama sampelnya apa, berapa jumlahnya dan sebatas itu doang ya.

**[77]**
**Anggota Tim 3:** Iya. Dan itu masih typing tadi karena mungkin zaman dulu masih yang udah yang penting berubah tadinya nulis di kertas jadi gitu kan.
**Anggota Tim 1:** Betul karena di kertas enggak mungkin ada dropdown menu kan. Iya. Iya. Nah, kita sekarang mikirnya ya mendingan kalau template ya dropdown menu aja. Habis itu ee setelah dapat nomor tiket mereka ee kan ada pas request itu menentukan ee apa namanya tuh berapa cepat pengujiannya pengin diminta. Berarti kan ada role priority tuh. Iya. Ada prioritynya level 1 2 3. Kalau di operation ada work order. Kalau ini sama level urgency-nya seperti apa nanti disebut level 1 2 3.

**[78]**
**Anggota Tim 3:** Kalau di kita tuh ada normal, high priority, sama critical ada tiga. Oke. Nah, ya ee sama didefinisikan kayak gitu nanti itu akan menentukan approval level.
**Anggota Tim 1:** Oh, oke. Berarti nanti di disorting berarti ya.
**Anggota Tim 3:** Iya. Kita kita boleh diminta kalau di Badak ada WO, WO1, WO2. WO itu harus selesai di hari itu apapun yang terjadi. Critical saya betul yang normal bisa ditunda-tunda dulu. Sama lab juga kita bisa menaikkan yang ee priority paling bawah ke atas selama urgennya seperti itu dengan catatan ee persetujuannya enggak naik enggak nyampai manajer langsung satu atas di satu level di atasnya.

**[79]**
**Anggota Tim 1:** Oh oke gitu. Misalnya kalau rutin-rutin aja nyampai supervisor cukup. Di WhatsApp aku ada lir. Jadi selain yang kritikal banget tadi yang yang tier paling utama ya itu hanya nyampai manajer selebihnya cukup nyampai e level supervisor.
**Anggota Tim 3:** Oke berarti yang cuma untuk manajer doang berarti. Iya. Harus kritikal yang bisa ngerap apapun di manajer itu enggak cuma ini ya approval yang berarti misalkan user dia juga seperti manajernya dia kan? Enggak kalau yang rutin enggak perlu nyampai manajer. Kalau kritikal...

**[80]**
**Anggota Tim 3:** ...kritikal manajerial approve kalau yang kritikal tadi kan pakai manajer tuh.
**Anggota Tim 1:** Iya karena dia harus selesai hari itu. Nah approve kan kalau kemarin kan atasan tuh yang aku bilang supervisor ya?
**Anggota Tim 3:** Supervisor. Itu enggak kalau dia kritikal berarti yang approve atasnya lagi si manajernya ini, manajer itu manajer... manajer dong. Oke. Nah coba mau buka yang tadi. Ini Pak aku lihatin yang... oh aku siap ke apa ini Pertamina RU V atau ini selesai dulu yang data yang kita miliki ya itu kan tadi selesai dapat nomor tiket kita ngevaluasi tuh...

**[81]**
**Anggota Tim 3:** ...ee lab itu boleh menolak sampel jadi setelah mereka submit disetujuin oleh eh approval di si apa user kita nanti kita evaluate kita receive eh kemudian mengevaluasi ini sanggup atau tidak, ini cukup atau tidak. Nah, kita bisa menolak setelah misalnya kita receive berarti kita melakukan pekerjaan. Pada saat melakukan pekerjaan itu ee saya sih pikirnya ada ada apa namanya tuh ee delegasi pekerjaan ke siapa? Ada. Coba lihatnya back to LIMS kita. Eh, enggak lanjut dulu sini ya. Jadi nanti setelah fiturnya itu di pas workflow...

---

### Bagian 8: Kelanjutan Alokasi Alur Kerja & Persiapan Pengujian

**[82]**
**Anggota Tim 3:** ...artinya kita sudah menerima pekerjaan, nanti sama supervisor diforward ini itu tim siapa yang mengerjakan. Diforward ke analis siapa. Analis analisis sign to analis lah. Betul. He itu masih bagian dari dari chat ya.
**Anggota Tim 1:** Iya. Ada nih. Coba Pak kita lihat dulu. Masih masih di anu masih di situ mirror. Coba coba ganti HDMI-nya dua kan. He coba HDMI dua HDMI dua coba coloknya. Itunya itu ini ada yang satu biar biar... Oh ini punya Paul. Iya dari Paul juga bisa. Ya udah enggak apa-apa dari dari nanti B...

**[83]**
**Anggota Tim 2:** ...coba ini apa di ini nih yang pertama kayaknya ya ini kayaknya satu kan enggak tahu nih coba masih bisa kan ditarik apa bisa ditarik bisa harusnya ini apa deh proyektor ganti jadi ada dua ini satu ini ada dua enggak sih eh satu duanya enggak apa oh berarti satu anu si hah? Oh iya benar tadi tadi punya Pak. Oh yang tadi sudah benar tadi saya. Eh aku satu berarti. Oh kita gak kita ulang dari register tadi yang on mana? Masuk ke emailnya berarti dia mereka ya. Terus eh enggak tahu ya masuk...

**[84]**
**Anggota Tim 1:** ...di enggak ada cuy bungkus anjir. Iya enggak ada berarti kita acc aja data kan. Nah tapi di sini nya ee ini yang ee oke mau di lanjutkan atau enggak? Nah, ini ini iya aja ini dari mana nih menurut dari awal paling atas ini yang salah register. Register. Oh, oke. Habisnya di nih sama supervisornya, Pak. Oke. Entar atau dari Paul aja dah ininya. Ee saya udah share screen juga sih. Saya harus sambil share screen juga. Oke. Nah, ini misalkan dia enggak bisa kena angin tuh. Ajgak bisa. Nah, nah kita.

**[85]**
**Anggota Tim 1:** Nah, misalkan approve nih. Ini dari pasra Pak. Nah, sudah tuh kan dari supervisornya si user lanjut ke EC di kita kita allocate and receive dari supervisor kita. Nah, berarti di allocate nah ini allocate nih kita di sini ngeli eh slide dulu mana? Udah deh ini udah sign baru kita. Nah, bentar bentar coba kamu biar enggak bingung exit samping kanan dulu. Nah, bukan discroll kanan tuh. Nah, itu kan ada set. Nah, itu. Nah. Oh, ini enggak ada ya. Nah, analisnya masih kosong tuh, Pak. Heeh. Kalau kita mau lanjut si supervisor itu nanti akan si analisnya mau siapa? Contoh misalkan ee Sekar nih tulis Sekar. Nah, misalkan Sekar analisnya oke sudah ke assign tuh si Sekar untuk mengerjakan itu testing itu.

**[86]**
**Anggota Tim 3:** Oke, setelah itu lanjut. Lanjut ke preparation. Preparation. He di preparation dari satu sampel yang sekarang itu kan banyak parameternya. Heeh. Mau digunakan alat apa itu juga kita detailkan. Misal pH memakainya titrator manakah itu didetailkan sebenarnya untuk sebagai catatan kita juga sih buat teks alat gitu ya dia terakhirnya di situ kan sudah terus coba disimpan dulu nanti statusnya jadi udah ke ya alat-alat bisa sudah dipilih gitu kan kalau pilih metode uji gimana uji ya? Ee iya harus satu.

**[87]**
**Anggota Tim 1:** Oh tambahin di sini berarti. Iya berarti di preparation ini. Di preparation kamu tambahin metodologi okok di samping di samping kolom metode uji sampingnya kirinya instrumen aja. Oke instrumen tu. Hati-hati sini bukan sini. Nah masing-masing test code itu dia punya eh sori masing-masing parameter dia punya apa ya? Punya unit number bukan unit number sori ya punya kode number dari masing-masing parameter. Misal parameternya tuh temperatur temperatur tuh punya kode misal eh C30 gitu. Itu C30 itu temperaturnya temperatur...

**[88]**
**Anggota Tim 3:** ...buat apa? Enggak buat apa sih? Cuma buat ee komparasi itu enggak ada sih sebenarnya. Kalau misalnya untuk misalnya kode itu kode itu ya kalau ditransform dari teks sifatnya otomatis kan biasanya kode mempermudah untuk categorizing ya. Iya categorizing kalau misalnya categorizingnya sekarang sudah bisa tinggal filtering by text gitu. Jadi code itu jadi lagi. Oh, berarti konten harus aja. Heeh. Kecuali kotak di awal. Jadi, misalnya kan kayak kayak dulu misalnya nama-nama di kontak kita pengin ee nama sekolah di depan gitu a semua kan sebenarnya untuk mempermudah kita ng-filter karena cuman kalau di kita nge-filternya di Excel kan bodo amat ya.

**[89]**
**Anggota Tim 1:** Iya. Tinggal searching type yang ada kata kunci itu mau di first text, middle atau end juga bakal show kan. Makanya ee di kondisi sekarang ketika filtering itu ee lebih mudah kode kode itu ee enggak begitu banyak membantu. Nah, kalau misalnya tadi kolom metode uji kayaknya kedua deh setelah ee itu setelah tes code. Tes tes code. Oh, berarti sini berarti test code-nya itu langsung aja parameter tes code-nya langsung. Oh, tes code parameter yang kanannya itu ee metode uji. Jadi, tes code itu diganti kita enggak ada tes code.

**[90]**
**Anggota Tim 1:** Jadi namanya ganti diganti parameter. Parameter itu langsung pH parameter uji misalkan pH kalala itulah yang point. Nah, itu parameter uji namanya. Tes description itu enggak usah langsung aja di uji dan itu dropdown dan itu dropdown jadi memungkinkan ada satu parameter uji dua metode tiga metode banyak. Nanti kita jadi satu metode satu parameter misalkan pH bisa diukur dengan standar metode satu, standar metode dua, standar metode tiga gitu oke. Nah itu harusnya udah diiniin udah di udah dimapping di...

**[91]**
**Anggota Tim 2:** ...udah dimapping heeh di awal jadi misalkan kan e-coli nih anggaplah parameternya e-coli ya e-coli parameternya eh sori metode ujinya metode uji A, B, C. Iya kan metode uji A, B, C itu enggak bisa dong digunain untuk mengukur pH dan lain-lain. pH kan punya metode metodenya sendiri. Jadi nanti disesuaikan sama...
**Anggota Tim 3:** Oh, berarti masing-masing parameter itu punya metode masing-masing.
**Anggota Tim 2:** Yes. Betul. Dan enggak cuma satu itu.
**Anggota Tim 1:** Iya. Oke. Parameter tiga variabel ya sama alatnya. Oke. Jadi mungkin ee parameter ujinya A...

**[92]**
**Anggota Tim 1:** ...ee metode ujinya A, B, C, D, E, F, G, alatnya A, B, C, D, F, G juga. Oke. Berarti alat masing-masing parameter juga punya instrumen alat juga beda-beda. Nanti gimana? Gimana masing? Oh iya kalau misalkan A benar. Iya oke masing-masing instrumen masing-masing parameter punya instrumen yang berbeda. Oke. Kan enggak mungkin kita untuk di-strol gitu kan. Enggak mungkin. Ada ini enggak kreativitas alat...
**Anggota Tim 3:** ...oh alat ini masing-masing dan jadi itu bisa, bisa di itu ada loh. Apa? Di itu ada. Oh iya.

**[93]**
**Anggota Tim 3:** Ini business ininya alatnya. Ini ini eh window terpisah ee misalnya bikin bikin tools eh window-nya terpisah di misalnya di Quality Management System gitu QMS ada satu list isinya daftar peralatan. Nah, daftar peralatan itu adalah ee picture tentang ee gambar alatnya di box gitu. Di bawahnya kan kita ada nomor aset. Nomor aset itu digenerate sama perusahaan. Oke. Sama bawahnya itu adalah kode sederhana. Jadi nama panggilan lah misalnya tadi pH meter 1, pH 2 dan seterusnya ini. Oke. Heeh. Itu di dashboard daftar peralatan.

---

### Bagian 9: Pembahasan QMS - Matriks Kompetensi & Profil Personel

**[94]**
**Anggota Tim 1:** Oke. Di situ juga kita bisa masukin informasi termasuk calibration-nya. Intinya dan calibration modul 2 tuh modul modul 2 itu yang part calibration pindah ke QMSnya. Oh ini berarti kan belum belum ada belum ada alat kalibrasi. Ya, belum ada apa isinya cuma soft Pak kayak ada register alat alat kita apa aja, jadwal kalibrasinya kayak gimana, hasil kalibrasi gimana coba yang kalibrasi ada apa aja ya putus-putusin. Iya kesingan atau pakai saja Pak ada yang penting ada tadi kayaknya enggak nyala ya.

**[95]**
**Anggota Tim 2:** Iya ini gak nyala. Enggak rusak kayak ya. USB-nya orang sih kalau IT pakai mouse bisa tapi biasanya pakai mouse normal sih bisa berarti atau gak HDMI-nya yang bermasalah bisa jadi normal sih tadi belingi masih search kayaknya masih search udah. Noh bisa masuk, bisa. Nah jadi saya masih action eh jangan duplicate duplicate duplicate aja duplicate. Sekarang apa? Sip. Oke. Ini enggak bakal putus-putus lagi. Iya. Ini persatu kan? Persatu kan gedein ya biar udah cukup cukup cukup 110 ya, 110 ya.

**[96]**
**Anggota Tim 3:** Kita per satu aja ya. Heeh. Iya benar sih. Tapi kita kelihatan kalau dia del gimana user? Oke. Terus dia dia iya sudah kan gini misalnya lima lima sensor di mana aja nanti kita tentukan enggak bisa ke situ dari awal sudah berapa tahun gitu iya ke sana pas mobilnya di mana kalau di sini eh tambah lagi di situ. Nah kita bisa lima kita yang lain a dua gitu kadang kan mereka kan ada di atas di tengah segala rupa. Mereka sini berarti tadi modulnya apa? Kalibrasi ya. Ee ini. Iya. Maintenance and kalibrasi. Coba kalibrasi itu apa nih?

**[97]**
**Anggota Tim 3:** Judul judul besarnya apa? Maintenance and kalibrasi. Maintenance and calibration. Calibration nanti nanti dimasukin QMS. Nanti dimasukin QMS kalau ini. Oke. Heeh. Nanti kalau di QMS jangan jangan langsung kalian ini aja buat yang... iya yang kayak drop itu. Heeh. Bawahnya dropdown atas menu. Coba buka. Nah itu nanti tambahin ya pojok kanan atas tuh and calibration gitu. Oke, drop. Berarti kalau mau berarti yang di bagian environmental juga dimasukin di QMS karena dia cuma simpel doang yang itu beda bisa aja nanti soalnya banyak.

**[98]**
**Anggota Tim 1:** Oh, banyak. Tenang, tenang masih seminggu di sini masih ada masih ada yang penerus penerus di samping kamu berapa di sini sampai September? Ah, sudah oke yang ini ee masuk ke laboratorium yang di labor. Nah, jadi masuk ini ya sebelum ini ya preparation. Ini preparation ya. Heeh. Berarti tadi ditambahin tadi kan ee order apaan ya ini? Oh parameter maksudnya order tuh nomor kali ya. Parameter order itu ya ee urutan parameter parameter aja sih. Nama nomor aja. Nomor aja. Nomor aja. Number number...

**[99]**
**Anggota Tim 1:** ...number aja. Number number. Kanannya kanannya lagi parameter uji terus kanannya lagi metode uji uji lagi nanti instrumen atau alat. Iya. Oke. Status statusnya dari status itu terus dipilih. Oh ini loh ada ada ini tah benar ya kalau terapin ya ada suatu metode yang harus emang dia punya sertifikasinya itu contoh apa SRF yang di SRF kan enggak semua orang punya TLD-nya kan. Iya itu mau dimasukin kalau di Gemini sebenarnya ada gitu. Jadi misalkan orang tersebut belum... contohlah orang tersebut belum itu mau geser ya...

**[100]**
**Anggota Tim 1:** ...biar ini bisa lebih luas digeser di atas dia. SS nah itu untuk perbaiki idealis kembali ke sebinya ini kan setelah disposisi netuin siapa yang ngerjain kerjaan kan. Dari Sekar iya heeh itu dari supervisor nah yang isi ini yang kalau roles-nya tadi itu ee misalnya kita set kalau yang bersangkutan itu ada ada kompetensi personel enggak? Belum ada, belum ada. Belum ada. Harusnya nanti dia ngelink kompetensi personel. Oh, berarti jadi nanti kan e ini disposisi ini hanya boleh disposisi ke orang yang capable.

**[101]**
**Anggota Tim 1:** Oh, yang yang bisa aja berarti yang terkunci itu orang yang capable. Nah, capability berarti kan ada profil orang sama capability-nya apa kan capability kerjanya ini ini gitu. Sehingga nanti ee yang muncul di dalam typing yang ee disposisi tadi hanya orang dalam list saja. Oh, dalam list. Nah, tapi untuk yang datang ke capable tuh itu datanya dari gimana ya? Kayak misal profile. Oh, berarti ada window lagi sendiri. Oh, ada. Heeh. Yang misalnya tadi ada sub baru lagi laboratorium personel.

**[102]**
**Anggota Tim 3:** Oke. Nah, sudah ada library. Habis itu ee disposisi ini hanya bisa diteruskan ke yang ada. Nah, itu harusnya di IFS. Oke. Entar dibikinin kayaknya di aku lupa deh di ada training ini lebih penting gimana kali apa dari kita Excel-Excel-nya kayak gitu. Karena tampilan kan ee Excel-nya kita kirain aja Excel-nya dulu dari kita gimana tampilan. Beberapa formulir yang kita kan kayaknya... iya berarti kan isinya nanti CV-nya. Iya kan CV terus kompetensinya apa aja sama ceklist katalah misalkan nih aku sih dapatnya punya training matriks ini harusnya disinkronkan situ.

**[103]**
**Anggota Tim 1:** ...training matriks itu kan tapi per tahun. Iya tapi orang punya misalkan kayak contoh setelah kita analisis dia punya dua kompetensi nih dia baru punya ternyata sertifikat dia harus penguji 20 arti kan dia mengejar itu aku tuh belum pernah lihat yang as personel kalau training matriksnya per tahun itu aku ada tapi kalau training market nih udah 10 tahun kerja gitu terus apa aja kompetensi apa eh di posisi sekarang nih harusnya sudah punya kompetensi apa aja itu kayaknya belum kali ya. Of sistem praktikum sistem praktik ada tes asp kita punya tuh kayak misalkan di Sekar harusnya dia punya di W sebenarnya dia punya ee 20 ee kompetensinya apa-apa aja gitu. Kalau dia bisa yang gas atau bisa itu ya sebuah opsi eh bukan sebuah opsi sebuah tambahan lah ketika dia digas berarti dia sudah nabung dulu berapa dari web gitu kan. Nah aku kalau training praktik yang per tahun enggak ada.

**[104]**
**Anggota Tim 3:** Ada chart organization enggak sih? Enggak ada tambahan juga chart organization chart chart chart organization tambahnya di luar ya?
**Anggota Tim 1:** Iya di luar di luar bagian eh di di tetap di bagian nanti kan ada ada organization. Iya ada organization ada eh list personal. Oke. Nah ee nanti memudahkan oleh apa namanya bisa diset gini enggak kalau tadi kan pekerjaannya didisposisi ke orang-orang tertentu. He orang tertentunya baik gitu ya ee ngedisposisinya. Kalau tik nanti kan bisa sebenarnya eh tapi ya dropdown juga ya...

**[105]**
**Anggota Tim 3:** ...kan kita ada 20 orang.
**Anggota Tim 1:** Iya pilih si supervisor kan milih, milih milih kalau mau ngend analis siapa gitu. Cuma enggak ada ketentuan. Kalau yang di Gemini LIMS kalau kamu ingat kemarin sebenarnya di misalkan di parameter A terus dia butuh kualifikasi sesuatu gitu yang kualifikasinya harusnya parameter A ini kualifikasinya kualifikasi Z gitu. Ketika kita klik Sekar misalkan ternyata dia punya kualifikasi ini, ini kualifikasinya akan merah. Oh orang ini tuh belum menuhi kualifikasi apakah tetap dilanjutkan atau...

**[106]**
**Anggota Tim 3:** ...iya, ganti lainnya. Nah, bagusnya gitu, Mas. Karena kalau misalkan anggap nih parameternya tuh enggak ada yang terkualifikasi, otomatis yang di itu on nol. Jadi enggak bisa dilanjutkan. Oke. Kalau misalnya ngasih mark, kasih bintang kalau mark itu bisa jadi nama bintang. Berarti kalau nama doang dia qualified. Kalau nama belum bintang itu dilanjutkan dengan catatan gitu maksudnya. Oke, boleh. Oke. Jadi, jadi intervensinya tetap dari dari dia berarti tetap bisa bisa gimana ya? Lanjut tapi dengan catatan...

**[107]**
**Anggota Tim 3:** ...tapi artinya ee yang atau kita tadi sudah tahu nih ini seorang nih belum punya kualifikasi tersebut tapi dia sudah notice oh ya udahlah karena enggak ada orang lanjut aja gitu karena mau enggak mau orang tersebut gitu tapi kita jadi notice gitu. Nah itu nanti ngaruhnya ke mana? Ngaruhnya ke artinya training koordinatornya di sini harus notice nih si anak ini perlu sebenarnya. Iya kita enggak jadi bikin gitu. Heeh. Kayak gitu. Oke. Nah, itu masuknya nanti di QMS coba. QMS-nya ada apa aja? Coba ada enggak nih? Nah, itu tuh personel matriks itu enggak sih?

**[108]**
**Anggota Tim 1:** Nah, ini rencananya di situ enggak sih atasnya. Oh, ini udah udah udah ada masukin aja. Nah, tinggal dimasukin detailnya. Tambah tambah kolom-kolom kanannya lagi. Oke, coba apa aja sori personel tadi apa aja dropdown-nya tuh? Job description. Job. Nah, ini kan ada nanti kan gini aku ngelink kompetensi matriks kan juga ada tuh yang kemarin aku bilang dari sini sih gitulah cuma aku belum pernah tahu per individual itu katakanlah analis nih atau analis kimia nih dari aku deh aku harus punya kualifikasi apa aja itu gimana sih kita lihat kan kalau job itu kan terlalu umum ya kalau analis...

**[109]**
**Anggota Tim 3:** ...kita set aja sendiri berarti dari kita ya enggak pernah ngasih?
**Anggota Tim 1:** Enggak enggak.
**Anggota Tim 3:** Oh itu sebagai jabatannya jadi misalnya kayak tadi ya. Ya, kita bagian awal yang yang tulis orang-orang tadi. Heeh. Ini kan data data semua informasi ada di sini. Karena kita kan batasan ee ee baris ke kanan tuh ya. Ee ininya yang tadi ee posisi eh unit coba overall-nya. Ini sinkron sama data organisasi di HC enggak?
**Anggota Tim 1:** Ee sebenarnya ini ngambil dari data 577 karyawan yang di... per saat ini.
**Anggota Tim 3:** Iya.
**Anggota Tim 1:** ...ee apa namanya tuh sudah link ke organisasi misalnya nya di sana bisa ganti.

**[110]**
**Anggota Tim 3:** Oh, belum. Belum. Tapi memungkinkan nanti di notes di situ bisa. Oke. Ee kalau misalnya gitu kan ini kemakan nama benar posisi. Posisi itu jabatan atau apa? Jabatan jabatan diganti dengan jabatan. Oh ini jabatan berarti. Iya. Nah ini ada supervisornya dihapus saja hemat uang karena semuanya masih di situ. Posisi posisinya di jabatannya hapus. Supervisor ini apa ya? Bukan supervisor sih kayak atasannya lah. Oh ini atasannya apa yang Supervisor ya? Ini. Ini enggak ee supervisor enggak perlu kayaknya.

**[111]**
**Anggota Tim 3:** Enggak perlu lupa kenapa yang ini kemarin kalau mau kayak gini kan ee ini tuh kecampur antara personal dengan data triknya nanti kan harapan kita ada organization chart.
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** Kalau organization chart nanti bisa enggak masalah itu kayak library kamu sudah ada datanya di situ semua. Nanti kalau mau dikembangkan, mau divisualisasinya seperti apa, data-datanya tinggal narik dari sini. Oke. Oke. Kebayang kan kalau kita sebenernya data mentah aja di sini nih.
**Anggota Tim 1:** Iya. Data mentah. Heeh. Data nanti supervisor hapus aja ya.

**[112]**
**Anggota Tim 3:** Hapus aja. Iya. Tinggal kalau itu kan nama jabatan siswa. Ee coba kalau rekam di ya aku kok ini kompetensi itu form tuh kompetensi kan?
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** E coba ini detail detail isinya apa? Makanya kalau kompetensi otorisasi sama trainingnya. Otorisasi bedanya sama ini job desc kah? Coba atasnya ada enggak profil ini CV ini CV ya maksudnya kemiskinan dari sini aja ya nah isinya dari sini tapi job desc tadi berarti summary-nya summary kalau misalkan orang sudah ngisi masuknya ke sini ya enggak sih?

**[113]**
**Anggota Tim 2:** Iya yang depan tadi ya yang depan tuh summary ngerti.
**Anggota Tim 1:** Iya. Eh sori ini kan ini kan ini kan list coba buka lagi personelnya ini kan orangnya nih orang ni e si buka gitu kan punya dia orang tu dipastikan ya jangan sampai orang tu bisa buka punya orang lain enggak sih? Oke bisa bisa gitu enggak ini untuk ini untuk admin. Kan untuk kem kan bisa dibuka pas cuma cuma manajer doang kalau enggak salah. Entar kalau enggak bisa semua... oh bisa semua tapi maksud aku enggak knya bisa buka semuanya maksud aku tuh tadi jangan sampai orang katakanlah aku nih bisa ngedit-ngedit datanya Pak Aul.

**[114]**
**Anggota Tim 2:** Oh gitu si Pak.
**Anggota Tim 1:** Iya soalnya takut entar ada yang enggak apa-apa juga sih tapi tetap harus di... harus pribadi pribadi sih enggak boleh. Kecuali admin admin bisa lihat semuanya. Admin gunanya kenapa bisa lihat semua cas orangnya nih lama nih ngupload ini itu upload-in gitu. Oke tapi kayak misalkan Pak Aul itu enggak bisa lihatin data yang lainnya gitu tapi bisa lihat oke bisa siapa aja lihat gitu cuma editnya doang ya enggak bisa ya. Misalkan ini kan dia punyanya Mas Abi nih nah profil kelompok ini CV aja itu langsung ini kalau isi profile gimana coba?

**[115]**
**Anggota Tim 2:** Belum untuk isi file belum sih dia paling masih...
**Anggota Tim 1:** Berarti kalau mau di sini bisa upload file CV atau gimana?
**Anggota Tim 2:** Ee CV itu biasanya sekali itu kan dari HC itu enggak sih gak tahu.
**Anggota Tim 1:** Apanya? CV itu. Kamu tahu enggak HC punya CV? HC punya CV enggak sih?
**Anggota Tim 3:** Punya.
**Anggota Tim 1:** Nah ngadaptasi dari sana aja bisa enggak langsung narik jadi kita enggak perlu ini.
**Anggota Tim 2:** Kalau dia bisa sebenarnya langsung narik ke HC cuma kamu harus tahu HC itu apa-apa aja. Aku enggak belum tahu sih di HC gimana ya. Apa nih? Ee nanti kalau ke HC harus harus ngambil ke HC karena simpel aja kayaknya sudah di internet kita dulu aja ya di mana sama si si super user nanti bisa...

**[116]**
**Anggota Tim 3:** ...bisa sih profil kita kan informasi awal yang dibuka di sini cuma ee biasanya kan data pendidikan-pendidikan dan eksperimen kita eh ini set aku foto sip ya kalau job description tuh yang dari sana dari kita tanda tangan di HC itu tuh kan semua dapat tuh kalau CV itu kan ada foto terus nanti ada... dari kita si Halo. Eh, kan bisa juga ya kalau CV misalkan kalau diisi profil nanti kayak kita tinggal ngisi-ngisi di situ terus nanti kalau dicetak langsung jadi suatu template. Oh, bisa. Bisa kan?

**[117]**
**Anggota Tim 2:** Bisa.
**Anggota Tim 1:** Oh, tapi ya kayak berarti sih kayak formulir gitu form-form gitu terus nanti jadi... heeh. Pas dicetak kamu jadi kayak ke... ke template-nya gitu template gitu nanti. Heeh. Kalau gak ada berarti CV ya coba dari nanti kita kasih aja template CV-nya tuh kayak gimana enggak lurus itu. Nah nanti yang di job yang tadi Pak di CV tadi tinggal gabungannya gede doang buat nanti dibuatin kayak template gitu ya. Kamu pernah ngisi ini enggak? Rekrutmen yang Pertamina? Belum? Belum. Tapi nanti kalau misalnya di sini buka ya. Kamu buka ee akun rekrutmennya Pertamina.

**[118]**
**Anggota Tim 1:** ...ini kayak sertifikasi yang tadi yang kualifikasi.
**Anggota Tim 3:** Ah, benar. Kualifikasi itu berarti Pak yang...
**Anggota Tim 1:** Iya. Training dan kompetensi. Iya. Training kompetensi. Training dan... Nah, tambahin nanti ya training dan kompetensi. Oke. Tapi nanti dia ini listnya misal ee katalis per pribadi ya. Oke. Misalkan harusnya orang ini dia sudah punya eh maksudnya orang ini harusnya dia du ee mau menguasai 20 kompetensi dia baru lima atau baru dua berarti tapi ada udah ada listnya belum untuk kompetensi buat? Oh belum dibuat ya oke berarti...

**[119]**
**Anggota Tim 3:** ...ee iya di kompetensinya ini ada dua ini ya dua training dan kompetensi cek cek cek mark iya sama di kanannya ada upload dokumen oke ya sebagai evidence berarti. Heeh jadi misalnya kan ada kita kita nge-picture ada total di lab itu ada 50 kompetensi gitu ya nah jadi ada tinggal cekmark gitu karena ini ada upload sehingga nanti kalau mau diekstrak datanya udah sudah selat gitu. Oke. Ee berarti nanti datanya tetap akan yang ee diupload tuh bakal bisa diliat orang lain juga berarti?
**Anggota Tim 1:** Enggak enggak.

**[120]**
**Anggota Tim 3:** Enggak bisa berarti. Enggak enggak bisa. Ternyata yang diupload bisa dong. Yang bisa diupload yang dilihat orang lain itu cuman ee... oh dia sudah kompeten di... iya cuman misalnya tadi ee kompetensinya pertama nimbang misalnya gitu nimbang aja jadi menimbang dokumen itunya hanya dipakai pada saat nanti audit. Saya cuma melihat ee evidence bahwa yang bersangkutan itu ee sudah kompeten baru dibuka lewat akunnya admin. Enggak bisa dari masing-masing. Aku enggak bisa buka enggak bisa buka apanya. Bisa loh maksudnya...

**[121]**
**Anggota Tim 3:** ...apanya?
**Anggota Tim 1:** Aku bisa ngelihat tapi enggak bisa...
**Anggota Tim 3:** Oh, kalau di sini rata-rata ngikutin ke tree atasnya. Jadi atasan kita bisa ngelihat yang di bawah.
**Anggota Tim 1:** Oh, berarti kalau sesama...
**Anggota Tim 3:** Sesama enggak bisa. Sesama enggak bisa. Enggak bisa.
**Anggota Tim 1:** Oh, berarti...
**Anggota Tim 3:** Harusnya enggak bisa. Enggak bisa. Oh, ya. Jadi ngikutin proses pada umumnya aja ya. Atasan punya punya superioritas terhadap kita. Oke. Tapi atasannya juga enggak bisa lihat punya atasannya berarti? Enggak bisa. Jadi nanti kalaupun mau diaudit itu ee bisa pakai akun super user tadi...

**[122]**
**Anggota Tim 3:** ...atau atasan kita kalau lihat di bawahnya. Oke. Copy kan? Oh itu untuk lihat detail dokumen ya. Kalau ngelihat cuma kayak kompetensi doang list aja dia. Jadi enggak perlu dibuktiin. Enggak. Oke. Yang enggak bisa dilihat itu cuma evidence-nya doang. Evidence-nya aja. Evidence doang. Oke. He. Tapi kan ada listnya kan. Misalkan nomor satu kita ada 20 kompetensi. Nomor satu kita bisa menimbang atau ee misalkan menimbang terus apa lah gitu ya lainnya membaca gitu ya. Nah, menimbang itu bisa dilihat nih sama yang lain tapi evidence-nya itu enggak bisa kan. Evidence itu adalah bukti berarti sertifikatnya.

**[123]**
**Anggota Tim 1:** Iya. Nah, sertifikatnya enggak bisa tuh dilihat sesama yang level kecuali bisa di sama atasnya. Berarti supervisor dia enggak bisa ngelihat punyanya manajer. Manajer bisa ngelihat ke bawah semuanya. Oke. Nah, tapi untuk yang CV ini bisa dilihat semua orang berarti atau...
**Anggota Tim 2:** CV CV CP bakal nanti kalau misalkan isinya kan bakal ke-generate itu ke-generate. Nah, itu bakal bisa dilihat orang lain atau cuma sebagai table seperti ini di aja ya?
**Anggota Tim 1:** Sih kalau aku tuh mikirnya kan dia table tuh. Iya table terus nanti ke-generate di kayak template CV-nya kan.

**[124]**
**Anggota Tim 2:** Template CV-nya masuk di yang menu tadi atasnya personal and competency bisa di C enggak sih? Belum ada belum ada? Oh, harusnya di sini ada kayak ee CV-nya orang-orang gitu. Oh, jadi misalkan CV orang kalau mau lihat CV-nya si A B C dia harusnya bisa kalau CV H... kalau CV bisa enggak sih? Atau mau langsung lihat di profile profile ini masing-masing biar enggak usah. Tapi yang lain bisa lihat enggak? Itu bebas mau bisa di-on-kan atau lihat doang atau atau enggak boleh lihat?
**Anggota Tim 1:** Kalau aku sih bisa lihat sih.

**[125]**
**Anggota Tim 1:** Iya kalau bisa lihat berarti ada di sini kayak lihat CV-nya gitu.
**Anggota Tim 3:** Kalau kebutuhan ISO harus bisa semuanya, super user kalau... gimana caranya? Oh, dari yang sebelum patch sebelum ini ya.
**Anggota Tim 1:** Iya. Iya. Coba back to sebelum ini sebener yang ada nama-nama tadi banyak. Nah, berarti di sebelah kanan ini bisa ngelihat CV ya. Oh, bisa lihat CV. CV yang udah di-generate template kan action itu kan buat ngedetailin masing-masing. Tapi aku gimana cara tahunya aku si admin kalau ketika audit aku mau ngelihat CV-nya misalkan Mas Ali, Mas Adi sampingnya. Heeh. C...

**[126]**
**Anggota Tim 2:** ...tapi itu untuk eh CV berarti bukan untuk bukan user biasa berarti bukan? Eh atau semuanya? Ini admin kan kalau admin kan semua tapi kalau misalkan kayak CV eh supervisor dia bisa ngelihat bawah kita bisa. Oh yang tadi apa lagi sih di bawah ini? Otorisasi. Otorisasinya teks doang di situ biasanya berganti apa dia modenya nambah gitu ya?
**Anggota Tim 1:** Iya. He tambah otorisasi gitu. Ini enggak usah. Tinggal saya ini. Kalau ini bisa diganti yang lain. Eh, ini informasi kontak belum ada di atas. Oh, oh informasi kontak...

**[127]**
**Anggota Tim 3:** ...maksudnya CV dong.
**Anggota Tim 2:** Belum berarti atas. Oh, di atas ya.
**Anggota Tim 3:** Heeh. Email. Terus...
**Anggota Tim 2:** Oh, berarti ini bisa ditambahin.
**Anggota Tim 3:** Iya. Informasi profile. Oke. Profil pelengkap nih CV kategorinya kan biasanya ee pendidikan kayak... yang data training itunya di bawah ya.
**Anggota Tim 1:** Iya. Iya yang di kompetensi kompetensinya training cuma pada kompetensi matriks nanti ee yang kayak ada kompetensi itu maksudnya masuknya di sini berarti nanti ada kayak listnya yang belum kompeten. Masih dalam pelatihan, sudah kompeten gitu. Oke. Ini yang ngisi siapa?

**[128]**
**Anggota Tim 3:** H... yang ngisi ini siapa?
**Anggota Tim 1:** Personel masing-masing. Personel masing-masing kan tadi ada data ada kayak ini kan kelihatan nih belum ngisi. Oh, inti hijau. Oh, iya. Pastinya kalau udah tampilan ee web ke HP sudah nyesuain kan ininya.
**Anggota Tim 2:** Oh, kalau itu belum. Belum ke mobile frame dulu. Belum belum belum.
**Anggota Tim 1:** Berarti ini juga mau bisa dipakai di HP berarti ya. Iya, lebih baik. Oke. Akses tablet lah ya. Ee tablet atau... beda ya? Beda. Tablet aja. Tablet berarti ya? Tablet enggak? Nanti kita request satu tablet. Iya sih benar tablet. Karena di inventory aku juga minta request tablet untuk K anu enggak sih udah otomatis responsif cuman dibug aja.

---

### Bagian 10: Pengelolaan Kode Sumber & Masalah Keamanan PDF/Dokumen

**[129]**
**Anggota Tim 1:** Iya tapi tampilan yang di web juga masih kayak timpa-timpa gitu. Coba yang di yang mana? F121 yang di ini udah bagus itu. Bagus tapi pas di anunya yang ini kita gak ada enggak muncul ini kayak... ini ya. Oh Kom. Eh, ini udah pakai Java kan?
**Anggota Tim 2:** Udah, udah. Udah, udah, udah. Saya udah tekt kalau dulu repot ini sebesar udah udah di refactor. Bro refactor di sikat pak Fatur lagi. Tapi baru Pak Fatur Pak lak putri kodingannya gimana jelasin Pak enggak bisa ditanyain ini kayak gimana ini kalau ditanya ini gimana cara buatnya ini gimana juga sih paling cuman Pak K minta ini sih minta kodenya gimana...

**[130]**
**Anggota Tim 1:** ...misal kontrolnya gimana mati c. Kontrolnya di mana tu banyak banget anjir ya tergantung ke fitur apa orang mau lihat e terlalu banyak sih. Ini kamu kamu tarik ke lokal enggak? Apa? Source code-nya ada di di laptopmu enggak?
**Anggota Tim 2:** Ada. Ada. Ada. Tapi ini yang ini belum ku tarik lagi. Harusnya jawabnya tu ada ada. Des apa tarik generate PDF juga.
**Anggota Tim 1:** Tarik untuk apa? Sori generate PDF itu kalau misalnya PDF-nya secure gimana bisa enggak? Maksudnya enak ya yang enggak bisa diedit PDF ada tipe PDF. Oh, enggak bisa disearch itu loh.

**[131]**
**Anggota Tim 2:** ...search juga bisa diedit juga bisa enggak? Atau kalian nge-encrypt lah begitu dia di-ditransform pakai aplikasi PDF to Word atau kalian langsung diopen semua. Bisa gitu sih. Kok bisa to? Belum pernah dicoba sih coba dulu.
**Anggota Tim 3:** Nah kata kuncinya itu cari tahu aja soalnya ada beberapa beberapa ee PDF kayak misalnya invoice-nya tiket.com itu kan text base tuh ee begitu kalian generate eh reverse ke pakai mikro atau apa yang canggih sekalipun datanya berantakan, di-encrypt gitu. Ada juga yang tadinya OCR-nya dimatiin jadi curve.

**[132]**
**Anggota Tim 2:** Oh. Oh, mencarilah kalian kan pasti jago-jago lah dicoba nanti.
**Anggota Tim 3:** Heeh. Atau biasanya kalaupun mau lebih strong ee kita generate font yang unik. Jadi font itu hanya ada di kita. Jadi misalnya kan data digital kalau kita pakai kalin atau apapun terus ada hasil uji digital. Kemudian cara nginspect eh data soft file PDF ini original atau tidak. Kalau dari font kan tinggal kelihat aja mereka enggak punya akses gitu font-nya. Font internal kita develop font sendiri.
**Anggota Tim 2:** Oh kita developer sedikit font.

**[133]**
**Anggota Tim 3:** Iya. Jadi begitu dia di PDF reader-nya kan dapat data font itu kan kesimpan kan.
**Anggota Tim 2:** Iya.
**Anggota Tim 3:** Ini tuh diedit pakai font yang enggak recognized di situ namanya. Kita cari misalnya badak font atau apa itu dipakai untuk security ee entah itu dokumen ee apa tulis-tulisan kita jangan pakai yang sudah tersedia. Karena kan bikin font sekarang sudah gitu ya. Tinggal kita ubah sedikit-sedikit aja. Sehingga itu bisa diterapkan langsung misalnya untuk mailing sistem di badak pakainya itu semua komputer yang ada di sini diinstal si font yang sama mulai dari situ selesai itu urusan enggak bisa ng-replicate dari pihak luar...

**[134]**
**Anggota Tim 2:** ...bisa sih itu itu harus kita.
**Anggota Tim 1:** Itu ide buat internal internal semua. Apa ya? Itu buat internal IT bisa. Oh gitu. Iya itu proses internal IT. Udah udah ada bahasan? Belum. Belum tapi itu idenya bagus ya.
**Anggota Tim 3:** Iya karena memang security sekarang gimana ceritanya memvalidasi dokumen digital ini gitu. Kalaupun digenerate dari internal kita ya silakan di internal. Cuman kalau di lab itu ada ada audit trail kan di eksternal itu ya dokumen tuh ada figure frame digital yang yang buat ngvalidate-nya dari situ. Nah, bentuknya beda-beda karena kan makin canggih tuh yang lain. Saya baru ee tiket.com 2 tahun lalu masih ee sekedar font enggak ada enggak di-encrypt gitu. Sekarang kita transform acak-acakan kayaknya jadi di-encrypt. kan. Tapi pas di kita find masih ada. Jadi dia masih OCR masih dikenalin,

**[135]**
**Anggota Tim 3:** ...masih bisa kenalin apa? Misalnya cari invoice gitu masih. Nah eh GC kita alat ukur kita nggenerate PDF itu walaupun ada angka 25 gitu. 25-nya itu kalau kita search di PDF reader enggak muncul. Heh. Jadi kalau mau ditransform pun aplikasi transform bingung ini cuman shape doang. Jadi kayak PDF yang generate dari Corel draw yang dijadiin curve. Oh, kecuali pakai AI mungkin bisa ngenalin shape ya. Iya, bisa. Cuman kalau yang bisa terus kita harapannya bisa di situ. Nah, ini kan ada approval juga desain sudah jadi ya...

**[136]**
**Anggota Tim 3:** ...yang ada aplikasi kita sudah desain. Oh, desain. Heeh. Nah, jadi keluaran dari sini itu pakai pakai ee teknologinya desain aja untuk ngformat. Oke. Oke. Bisa dicolong misalnya bisa dipinjam alurnya ke sana enggak gitu? Untuk untuk generate ee LHU. Oh, untuk ininya ya, sign-nya ya. Iya. Kalau sign-nya kalau ada tuh sign iya kalau sign yang di sini itu kan paling sudah tertandai oleh sistem by berapa gitu atau kalau kita bikin QR sendiri ee juga enggak dikenalin secara global. Nah, karena badak sudah ada desain-nya tempelin aja ke situ. Gimana alur kerjanya desain? Intinya dokumen yang keluar dari sini tercatat juga didesain sebagai dokumen yang ditandatangani oleh manajer laboratory dan EC.

**[137]**
**Anggota Tim 3:** Oke. Tapi kalau desain kita bisa lihat dokumennya enggak sih? Super users ya. Kalau aplikasi natifnya mungkin hanya dokumen yang di di-upload lewat desain. Kalau kita aku belum pakai juga sih desain-nya itu. Nanti ditanyain aja ke timnya ya. Kita pokoknya LIMS pengin minta tanda tangan ee digital yang pakai pakai prosedurnya desain itu di ini berarti untuk approval-nya ini eh validation generate itu untuk generate apa tuh approval LHU tuh untuk approval LHU kan ada kan jar kita approval LHU tuh misalkan ee nah oh bentar bentar kita loncat dulu ke approval nah di approval ini kan ada nih...

---

### Bagian 11: Pengunggahan Data CSV vs. Input Manual (GC)

**[138]**
**Anggota Tim 1:** ...masih ada. Nah ini kemarin kamu gimana ya? Kemarin belum ada ya?
**Anggota Tim 2:** Belum belum sampai sini soalnya.
**Anggota Tim 1:** Belum sampai sini ya coba kita nanti lagi. Nah ini yang kemarin pakai... nah jadi tadi yang training tadi connect ke sini ya Jar? Maksudnya tadi kalau dia belum punya rincian kompetensi. Iya. Copy kan tadi. Berarti dia ada semacam notification-nya lah ya di situ bintang atau apa gimana di di nama analisnya kali ya?
**Anggota Tim 2:** Oke.
**Anggota Tim 1:** Atau misalkan parameter itu butuh keahlian lain keahlian khususnya ada notes-nya gitu berarti tambahin notes aja kali Pak gitu ya.

**[139]**
**Anggota Tim 3:** H... tambahin notes ya misalkan parameter suatu parameter butuh keahlian khusus gitu coba buka yang tadi punya Sekar. Ini result entry ya?
**Anggota Tim 2:** Iya. Sebelum tadi... sebelum tadi itu preparation.
**Anggota Tim 1:** Nah, di preparation ini maksudnya ketika dia butuh keahlian khusus nanti ada notes-nya. Oke. Per parameter itu di bawahnya itu aja. Jadi tadi kan metode sambil apa parameter uji, metode uji, instrumen, analisisnya kan masih di atas ya. Analis ini itu ya berarti nanti aja sini analis bisa. Nah, terus lanjut prepare juga. Nah, ini result entry, Pak. Yang kemarin sempat result entry kan kita maunya jadi ini kan pakai CSV gitu kan bisa pakai CSV bisa juga manual. Ah, boleh langsung sini aja.

**[140]**
**Anggota Tim 3:** CSV CSV aja mau diketik aja. Heeh. Kalau CSV lama enggak sih kita jawabnya?
**Anggota Tim 2:** Enggak. Tergantung CSV-nya tergantung harus nyesuain sama CSV kita. CSV CSV-nya. Iya. Harus template-nya CSV yang dimaksud ini. Kalau GC pakai aja CSV. Iya. Kita hanya ada beberapa pengujian yang membuka akses dari CSV supaya kalian template-nya kan enggak banyak. CSV itu kan digenerate dari beberapa alat beda-beda itu kan formatnya karena bawaan alat ee hanya parameter mungkin ini tergantung fase aja ya. Fase satu yang mau di dari CSV sebentar baru GC doang.

**[141]**
**Anggota Tim 3:** GC doang atau...
**Anggota Tim 1:** GC aja sih. Apa doang saja GC sudah ke CSV. Kalau lewat kan kita belum. Jadi kalau di... yang terkait GC semua langsung CSV sisanya jadi kita bisa pilih nih manual sama mau manual atau automatic. Kalau dia automatic itu CSV tadi upload CSV, kalau manual ya masih ketik gitu. Nah, coba yang kalau manual gimana? Lihat ini tuh.
**Anggota Tim 2:** Nah, yang manual tuh dia kemarin tuh saya setting tuh biar kan kita upload kiraan itu semuanya upload file CSV. Jadi kalau misalkan ada yang enggak kebaca, nah itu baru input manualnya.

**[142]**
**Anggota Tim 3:** Nah, tapi yang ini dia masih berupa hanya file CSV doang. Jadi kalau misalkan saya plot ini, nah ngebaca kan karena dia enggak ngebaca kolomnya kayak parameter nilai itu tidak dikenali jadi dia enggak ada muncul sama sekali. Kalau misalkan ini dia, Jer dia kelemahannya adalah yang data itu kan banyak ya. He. Jadi enggak bisa. Kalau yang aku bilang kan kalau misalkan si itu maunya ditik gitu loh dalam satu hasil analisa keluaran-nya si Sekar tadi itu kan bisa lima kali analisa ya. Iya selalu membantu bisa aja lima kali analisa bisa aja di analisa keempat itu fail.

**[143]**
**Anggota Tim 1:** Otomatis kan dia baru punya empat analisa perlu satu lagi. Nah yang mau dipakai itu yang ditik yang di checklist. Iya. Heeh. Yang enggak dipakai nanti dibuang. Nah, itu mana? Belum ya?
**Anggota Tim 2:** Belum. Itu soalnya kalau misalkan langsung masukin file-nya di masing-masing parameter kan di CSV itu banyak data-datanya. Entar takutnya enggak emang dia enggak bisa enggak akan bisa ngebaca ininya sih. Oke.
**Anggota Tim 1:** Jadi enaknya kayak langsung gimana ya masukin CSV terus dia ditik gitu loh. Checklist checklist. Ada checklist. Heeh. Ada checkboxnya gitu. Jadi kalau misalkan enggak dipakai ya udah. Tetap ter... tetap ter-record kita menganalisa itu tapi fail tapi enggak kita pakai.

**[144]**
**Anggota Tim 3:** Kita harus lihat eh sampel CSV-nya ya.
**Anggota Tim 2:** Iya harus punya sampel CSV-nya dulu biar jadi hasil di sini nyesuain dulu CSV-nya gimana kita. Dalam satu lembar itu kan bisa ada lima analisa kan? Parameternya dia gimana? Capek kita satu lembar satu. Apa? Satu lembar satu to? Iya katanya satu lembar satu jadi model jadi agak terganti lagi. Tapi yang kemarin yang pas kemarin itu oh dia harus lima ya. Makanya apa kalau misalkan kan itu kalau di itu kan satu lembar satu kalau misalkan mau sih harusnya minta upload-an kalau...

**[145]**
**Anggota Tim 3:** ...mau misalkan nih dia maukur mau ukur ee komposisi gitu ya. Heeh. Kan dia butuhnya dua kali analisa. Oh bukan dari buat banyakan. Satu semuanya. Kalau itu kan dia kan cuma satu ya satu analisa. Empat halaman satu lembar per sampel. Satu lembar tu baru repetisi pertama, perlu repetisi kedua toh kita kalau ininya kupas semua rangkum barulah muncul. Ya rangkum dulu. Bingung kan copas rangkumannya suruh aja badannya satu satu masih ada per... oh jadi adalah blank calibration sample. Iya. Nah, kalau yang itu hanya spektrum dan pH.

**[146]**
**Anggota Tim 3:** Kalau GC? Kalau kalau GC satu sample injection report sample injection report juga sama. Cuma kalau misalkan selama ini misalkan teman-teman ambil sampel di trend kan mau mereka kan enggak cuma satu kali running kan?
**Anggota Tim 1:** Iya. Kan dua kali running buatnya bagus nih. Oke diupload yang diupload itu rata-rata kah atau...
**Anggota Tim 3:** Kalau yang ini ada dua kondisi. Selama ini repeat itu hanya digunakan kalau di gas yang di trend sekali ini. Oh sekali tapi salah ini ya. Harusnya tetap ada ada. Kalau maksud aku tadi kan balik lagi tadi misalkan ini ke katakanlah repeat tadi ya repeatable tadi ya kita mau enggak mau ada dua perangkap hasil tuh. Satu repetisi pertama satu repetisi kedua. Kan masing-masing punya program ini kan kayak ada kan kalau masukin si sini dia masukin dua file itu kan baru muncul checkbox-nya itu.

**[147]**
**Anggota Tim 2:** Iya.
**Anggota Tim 1:** Nah cuma yang dipakai itu aku enggak tahu biasanya itu yang mana yang mau dipakai itu biasanya sekarang satu dua jadi satu itu ya.
**Anggota Tim 3:** Iya satu dua. Kalau misalkan kita titiknya berarti rata-rata. Rata-rata rata-rata bisa dijadiin misalnya dua injection juga. Dua injection kan harus dirata-ratain. Nah cara ngerata-ratainnya bukan pakai upload di sini. Jadi dari software-nya itu ngcombine dua dua injection jadi satu value kan. Heeh. Satu value hasil rata-rata dua tadi. Sehingga yang kebaca di sini cuma satu value rata-rata tadi enggak perlu upload dua files gitu untuk nanti dia lebih ribet lagi.

**[148]**
**Anggota Tim 1:** Itu aja. Kayak gitu aja kayak gitu pos. Tapi gimana caranya aku bisa tahu kan tadi katanya dirata-rata ya. Heeh. Kita cuma ngupload satu file doang. Gimana caranya aku bisa tahu file-nya rata-rata sebelum dua tadi yang sebelum dirata-rata untuk di gas?
**Anggota Tim 3:** Ee kalau kalau kita upload PDF gimana? Mending CSV atau PDF?
**Anggota Tim 1:** Kalau mending CSV sih karena kan lebih lebih... kalau PDF kan harus ada format ada enggak ada template-nya. Kalau CSV kan sudah ada kayak sudah ada kolomnya kolom-kolom eksternya kan.

**[149]**
**Anggota Tim 3:** Iya. Jadi misalnya kan gini CSV yang di keluaran alat itu kan banyak kita kan hanya men-select yang penting aja kan. He. Jadi kalau tadi ada dua repeatable pengujian yang ditampilkan hasil rata-rata. Kalau kita mau peduli ngambil rata-ratanya doang bisa. Cuman kalau CSV itu bisa preview text box di kanan gitu enggak? Hasil... eh kayak kayak PDF kan kita klik langsung ada preview-nya di Windows. Di Windows gitu kan suka ada. Kalau CSV itu kan basisnya kayak gitu kayak Excel atau textbox gitu ya.

**[150]**
**Anggota Tim 3:** Iya. Ee kita misalnya upload CSV tahap satu kita cuma memilih yang dibutuhkan saja. Iya. Tapi file yang CSV kita upload tadi bisa di-view keseluruhan data?
**Anggota Tim 2:** Bisa kan bisa kan itu ada selfie kan ada kayak kolom-kolom itu itu bisa digenerate jadi laporan gitu jadi teks itu kayak ini berapa... jadi tabel, jadi tabel. Jadi dibuat jadi tabel-tabel yang bisa di... kamu ada enggak pernah project yang CSV yang kemarin tunjuk itu CSV enggak? Iya itu pakai CSV juga itu tapi itu untuk pemetaan sih sebenarnya kan tuh data-data CSV doang...

**[151]**
**Anggota Tim 2:** ...pakai ya buat piping itu.
**Anggota Tim 1:** Iya. Cakep. Dan kamu kalau di tambang pakai ini kamu dibayar besar nih. Apa pakai ini pakai data CSV juga kan untuk input kayak data-data ee titik koordinatnya longitude dan latitude-nya gitu. Mana yang baru kemarin kamu tunjukin ke aku. Nah, dia kalau misalkan pakai CSV kan kayak langsung kayak contoh ini. Ini CSV ni deh. Nah, iya ini kan file CSV di sini ada cuma file ini kan kayak nama tempat ini kategori longitude dan latitude-nya. Langsung aja ya dia ya. Entar ini enggak ada basemap-nya. Masih...

**[152]**
**Anggota Tim 3:** ...mungkin template-nya sama sih. Nah, ini kan ada kayak bisa di-show gitu kayak kayak dari kolom-kolomnya. A kelihatan entar langsung aja label nih kayak ada show dia kolom-kolomnya. Jadi tergantung dari kolomnya sih. Kalau masuk tuh buat ngelihat dua data original. Jadi kan kalau misalkan tadi kan kepikir kalau harus upload satu-satu kan eh harus upload dua file kan bisa rata-rata. Mereka kan bisa langsung dirata-rata gitu. Kalau rata-rata kan berarti kita upload satu file doang. He. Nah gimana caranya aku tahu file itu tuh udah benar gitu dia udah benar rata-rata dari yang bijis-nya? Sekarang aku nih... enggak ya kita harusnya tahu oh file raw-nya yang sebelum dirata-rata itu kan dua tadi itu yang mana file-nya sebagai apa ya sebagai evidence aja kok itu rata-ratanya rata-rata dari ini loh.

**[153]**
**Anggota Tim 1:** ...kan ada nih satu kedua ya kan tes satu tes dua terus baru dirata-rata toh. Hasil rata-rata tadi yang masuk ke sini kan CSV-nya. Iya kan itu kita satu baris data hasil komposisi LPG misalkan. Gimana caranya aku sebagai ee analis/chemist gitu ya tahu oh ini tuh benar ternyata dari dua data ini.
**Anggota Tim 3:** Oh di kita enggak mungkin karena model-nya itu dengan mempercayakan CSV generator dari software nanti langsung tanpa kita analisa otak-atik. Jadi enggak ada enggak ada poin otak-atik karena itu hanya digenerate dari situ.
**Anggota Tim 1:** Berarti perlunya banget itu.

**[154]**
**Anggota Tim 3:** Iya. Eh kita tuh ada software gini kan ee si PDF yang CSV generator tadi sebenarnya software-nya bisa jadi PDF. Bisa Word, bisa Excel, salah satunya CSV. Nah, ada kata kunci di situ. Kalau ada data diapa-apain nanti ada muncul bintang. Oke. Tapi bintang itu kan enggak semua data-data di semua... eh semua manual intervensi heeh dari data yang sebelum dikirim itu nanti akan muncul manual. Nah, dengan begitu nanti CSV-nya kan memuat konten ee konten bahwa data ini tuh ada manual manual edit.

**[155]**
**Anggota Tim 3:** Iya. Sehingga nanti si supervisor melihat kalau ini ada manual edit kita bisa declare kenapa dimanualkan gitu. Oke. Jadi nanti munculnya manual itu ada satu kalau saya saya coba eh Excel-nya dulu ya.
**Anggota Tim 1:** Oke. Kalau jual ini apa? Nanti bisa jual ini jadi kaya... langsung ditangkap. Langsung ditangkap kamu hujan, kamu jangan dijual ya. Iya dijual. Aku jadi pengusahanya kalian inilah jadi ini programnya buka perusahaan ya. Juga startup programmernya Claude. Iya, kami yang melo... kalau misalkan ya tapi enggak bisa sih kalian kalau misalnya kayak Claude ya kalau kebuka perusahaan kita bikin begini...

---

### Bagian 12: Pembahasan Lisensi & Kredit AI (Claude Pricing Discussion)

**[156]**
**Anggota Tim 2:** ...bisa. Bisa. Bisa cuma modalnya gede berarti modalnya mahal juga.
**Anggota Tim 1:** Apa juga termasuk mahal? Claudenya berapa jadinya? Yang pakai Badak berapa? 20 kali? 20 kali dolar kali 20 maksudnya tuh effortnya itu kan ada paketnya 5 kali ya kayak tenaganya gitu. Tapi yang...
**Anggota Tim 2:** Iya. Jadi kreditnya lebih banyak dikali 20 kreditnya. Jangan-jangan 200...
**Anggota Tim 1:** Kreditnya tuh kayak... jangan-jangan 200. Bahkan punya duit nih. Duitnya bakal pakai terus nanti kalau habis enggak bisa pakai kodenya kodenya kan gitu. Nah jadi lima kali itu maksudnya kita pakainya itu cuman cuman dikali lima...

**[157]**
**Anggota Tim 2:** ...kreditnya itu perkali 5 tuh aku belum membatasi itu kredit dari yang basic akun basicnya. Iya basicnya bomba peri kan. Enggak pernah search GPT? GPT kan itu dia ada limit. Limitnya itu kan bisa 1 m 1 m konteks. Nah, itu bisa di* itu dikali 5 jadi 5. Kalau dikali 20 jadi 20 m gitu kalian sampai pakai di... tapi per tahun gitu ya? Ada yang ada yang tadi. Kalau yang ini tuh kalau kayak tadi 20 kali itu apa? Itu kayak ee... itu penggunaannya toh?
**Anggota Tim 1:** Limitasinya banyak, lebih banyak. Berarti dia maksud aku gini kalau kalau kayak kayak ini kan per bulan per tahun...

**[158]**
**Anggota Tim 1:** ...kayak gitu. Seberapa pun ya udah bayar itu enggak ada.
**Anggota Tim 2:** Kalau ini itu dia terbatasnya berarti harus terbatas sama limit. Iya kreditnya bisa habis. Sebenarnya yang kekurangan Claude yang ya yang ya namanya AI kan terlalu bisa dibilang kalau misalkan enggak ada limitasi terlalu liar terlalu i... apa ya karena ya enggak untung juga perusahaan juga. Ini limitasinya adalah limitasi tadi itu ya?
**Anggota Tim 2:** Iya itu cuma yang paling krusial bagi kita.
**Anggota Tim 1:** Enggak ada tahunnya? Enggak ada tahunnya misalnya aku beli 20 kali...

**[159]**
**Anggota Tim 2:** ...iya.
**Anggota Tim 1:** ...terus ee apa namanya kayak aku beli makainya enggak cuma di tahun ini, tahun depan atau sampai 5 tahun lagi yang penting limitku belum habis.
**Anggota Tim 2:** Enggak kalau ini... oh itu bisa itu bisa itu kalau pakai sistem API. Jadi kita beli token berapa ini beli anggap ya beli Rp2 juta untuk tokennya ya itu bebas tokennya enggak bakal habis kalau enggak dipakai.
**Anggota Tim 1:** Enggak dipakai?
**Anggota Tim 2:** Itu sama kredit sistem token. Iya. Oh. Iya. Kita pakai beli tokennya.
**Anggota Tim 1:** Nah biasanya big bad gimana? Enggak ada beli yang ee max yang 20 kali...

**[160]**
**Anggota Tim 2:** ...20 itu berapa? Bayarnya itu per bulan yang itu per bulan katanya. 20 kali. 20 kali itu ee limitasinya. Iya, limitasi kan. Iya, kan ada yang 5 kali, ada yang 20 kali. Kalau 5 kali itu kita pakai bentar. Kan biasanya tuh kan kayak kan kayak kita beli pulsa deh. Ya kan kita beli pulsa nih misalkan aku beli pulsa Rp100.000.
**Anggota Tim 1:** Oh, beda kalau yang ini dia kayak kita pakai... kalau beli pulsa itu namanya itu sistemnya token. Jadi kalau misalnya kita beli anggap apa ya? Beli kuota 20 gig. Heeh.

**[161]**
**Anggota Tim 2:** ...kalau kita enggak pakai enggak enggak bakal habis.
**Anggota Tim 1:** Habis dong. Eh, habis unlimited waktunya.
**Anggota Tim 2:** Nah, tapi kalau ee yang dia enggak ada enggak ada waktunya. Jadi berarti misalkan aku beli 20 kali.
**Anggota Tim 1:** Iya.
**Anggota Tim 2:** Terus per tadi per bulan ya. Iya. Nah, tapi kalau yang 20 kali itu dia ada ee risetnya. Iya. Jadi saya anggap ya udah limit, udah habis nih. Karena kita ada per sesi tuh 5 jam. He. Nah, di 5 jam tuh kalau misalkan udah 100% enggak bisa dipakai bakal riset 5 jam tadi ya. Iya. Bakal riset di jam berikutnya. Nah,

**[162]**
**Anggota Tim 2:** ...itu kan udah limit kan ya. Udah limit. Nah, bakal riset. Tapi ada ada juga itu kan ee limitasi untuk per hariannya. Per harian itu bisa tiga kali riset. Nah, tapi kalau ada weekly limitnya juga, kalau weekly-nya juga nambah terus kalau weekly-nya habis dan juga itu belum minggu itu enggak bakal bisa dipakai.
**Anggota Tim 1:** 20 kali bisa dipakai berapa sebulan?
**Anggota Tim 2:** Bisa dipakai sebulan tergantung. 20 itu berapa ya? 20 kali itu emang ada yang emang untuk hitungannya per bulan. Sejak sejuta 20 ada juta. Apa? Berapa tuh?

**[163]**
**Anggota Tim 2:** Lebih dari harusnya lebih dari Rp2 juta sih kalau yang... wah Rp2 juta 20 itu enggak tahu ya. Buka buka aja dulu di situ ada kan? Karena yang entar karena di Claude ini kan yang pembayaran kan yang yang sebelumnya kan lima kali. Heeh. Nah, tapi yang di sini masih 100 dolar juga tetap hitungannya. Belum ketrack. Kayaknya belum ketrack deh. Atau payment-nya... kita jual ini, Pak. Apa? Kita kita buka jualan LIMS aja kayak Pak Lin. Mereka pakai punyanya laptop ya kelihatan apa sih sekarang kan web-based semua ya lebih tampilannya tuh...

---

### Bagian 13: Detail Format Output CSV dan Penutupan Rapat

**[164]**
**Anggota Tim 2:** ...iya lebih fresh kalau kelihatan tampilan kotak-kotak kayak tahun 2010 2011. Tapi IT itu kalau bikin web itu di kiri tuh tahu enggak sih kayak eh IT Badak itu kan di kiri kan apa namanya sih das atasnya tu sidebar iya itu karena bawaan dari PT Badak. Cuma kayak itu kan jadul banget ya di kiri. Sekarang sekarang sudah pertimbangan user experience jadi kita karena kita cuma segini fokus kita gitu kan ada ada mikirin kalau dulu kan sekedar ya bodo amatlah kita nyari di mana. Iya di kiri kayak ini kiri banget gitu kayak ini ini website jadul.

**[165]**
**Anggota Tim 2:** Itu yang mau templatnya PT Badak yang gitu ketemuan dari...
**Anggota Tim 1:** ...tapi kan ini enggak apa-apa juga kan kita di atas gini kan. Kemarin kan sudah ee konfirmasi Fatur udah terbiasa sih karena buat... eh bentar Badak ya ini sampai tadi oh ini tadi yang... ee si ini ternyata tidak bisa tidak bisa ee dua jadi dua jadi satu dua jadi satu itu jadinya B. Nah dia tadi masuk waktu. Heeh kalau misalkan nih satu CSV kan tadi satu CSV 1 CSV terus dimasukin ke dalam ini tadi di apon. Maksudku tuh ketika masuk satu langsung ke generate kita tadi tuh kamu masukin satu...

**[166]**
**Anggota Tim 1:** ...nama apa apa nomor satu nanti aku upload file kedua baru nomor dua. Ini ini nanti yang kita pilih tinggal dichecklist-checklist aja. Oke tapi masing-masing file CSV itu enggak ada data duplikasi kan? Misalkan ee yang di file CSV tuh udah ada li... sudah ada limanya, lima parameternya tuh yang diuji kan. Ini ini ini ini jadi itu nih CSV1 atau yang yang mana yang di ini CSV1 CSV CSV1 kan dia ada komposisi tuh. Misalkan dia parameter ujinya adalah namanya komposisi. Iya. Dalam komposisi itu kan banyak komposisinya misal C1, C2, C3.

**[167]**
**Anggota Tim 1:** ...hasilnya berapa? Tadi kan tuh kita upload di CSV2 kan dia juga sama tuh ada ada C1 C2-nya juga. Iya itu kan yang diujikan hasilnya tapi beda.
**Anggota Tim 2:** Hasilnya beda.
**Anggota Tim 1:** Hasilnya beda.
**Anggota Tim 2:** Oh oke. Bisa sih itu. Berarti intinya datanya beda ya dari...
**Anggota Tim 1:** ...datanya beda dong harusnya beda. Bisa yang sama ya cuma paling yang ada ada komposisinya itu kan yang sama ada kan data komposisinya ke misalkan di repeat satu tadi ya pertama di CSV tertulis kan C1 C2 parameternya bukan parameter parameternya kan komposisi ya C1 C2 C3 itu coba itu ini misalnya ya. Iya.

**[168]**
**Anggota Tim 3:** Ini ada dua dua tipe CSV. Jadi alat ukur itu ada yang setelah satu sampel itu bisa ngukur ee 10 senyawa nih. Ini dari satu sampel yang sama ya.
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** Ini sampelnya ini misalnya ee sampelnya itu mana nih? Ee nama sampel LCS 20 something. Ini itu dua injeksi, dua sampel.
**Anggota Tim 1:** Oke.
**Anggota Tim 3:** Dibikin reporting style mereka jadi two-in-one. Tapi bukan default. Default-nya itu setelah selesai analisis langsung ngeluarin satu satu e hasil. Nah, ee kalau tadi Mbak Chem kan mau dua pengujian dirata-ratain berakhir ke nilainya ini. Nilai ini kemudian di-copy ke sana. Sayangnya ini enggak bisa bentuk CSV.

**[169]**
**Anggota Tim 3:** Oh, ini enggak bisa. Enggak bisa. Jadi hanya jadi PDF. PDF. Heeh. Jadi kalau upload PDF mungkin ngekser datanya lebih susah.
**Anggota Tim 1:** Iya.
**Anggota Tim 3:** Ya kan yang CSV itu datanya tunggal. Jadi misalnya ini hapus yang bawah ya cuma satu injeksi yang atas doang. Ini kan ada first run, second run. Jadi ini enggak ada adanya cuma depan. Terus ini juga sama ini. Ini pun sama. Nah, dapatlah hasil ini yang satu berarti kan ee upload CSV 1, iya kan. Data yang kedua ini ada CSV keduanya kan upload CSV2. Nah, informasi yang pertama dari CSV1 kan kalian ambil yang ini, CSV2 juga ambil yang itu yang sama, terus di kolom selanjutnya baru kalian rata-ratain kan.

**[170]**
**Anggota Tim 2:** Iya.
**Anggota Tim 3:** Karena ee fitur rata-rata enggak berlaku e CSV-nya enggak ada rata-rata kan. Jadi kalian ngerata-ratain sendiri. Sama ngitung sudah selesai. Oke, hitung itu kalau sampel yang seperti ini ada juga model kedua sampelnya. Jadi ke bawah itu anggap oksigen, nitrogen, metan itu adalah nama sampel. Misalnya kayak pH tadi ada yang dari atas, bawah tengah, bawah. Semuanya diukur pH-nya. Jadi ini tuh ee pH di sampel pertama, pH di sampel kedua, pH sampel ketiga. Kadang kita itu sampel ketiga kok pH-nya ngawur kita ngulang. Oke,

**[171]**
**Anggota Tim 3:** ...jadi kan ada duplicate nama kan?
**Anggota Tim 2:** Iya, duplicate nama.
**Anggota Tim 3:** Nanti di model kayak gitu kita lebih prefer model-nya checkbox.
**Anggota Tim 2:** Oke.
**Anggota Tim 3:** Jadi, CSV ini ada semua informasi nama sampel. Let's say ada 10 nama sampel. Dari 10 nama sampel itu yang mau kita ambil yang mana? Identitasnya adalah misalnya oksigen yang di sini atau oksigen yang di bawah. Oke. Terus nitrogen yang di sini atau yang di bawah. Jadi nanti setelah kita checkbox tadi, berarti kita upload CSV mentah, show sebagai tabel, tampil aja ya. Iya. Yang bisa dicheckbox nanti dari checkbox-nya baru processing hanya yang di checkbox saja gitu.

**[172]**
**Anggota Tim 2:** Oke kayak gitu kan. Itu saya bisa foto kan? Apa berkasnya?
**Anggota Tim 1:** E nanti kirimin file CSV aja. Oh ya kita kita lihat dulu e file CSV-nya. Kalau bisa model kedua yang tadi yang selain ini hampir ada empat alat. Empat alat itu format format reportnya sama kayak gitu. Baris ke bawah.
**Anggota Tim 2:** Oke bisa.
**Anggota Tim 1:** Nanti setelah makan siang aja. Iya. Iya kita... kalian bareng aku aja mobil. Ya mobil ya dong aku enggak bisa ke atas kalian tinggal sini aja ini laptopnya enggak bakal hilang. Oke di dikunci kalau pakai gembok pakai gembok masih ada gembok fisik enggak ya di laptop sekarang oh masih ada...

**[173]**
**Anggota Tim 2:** ...ada.
**Anggota Tim 1:** Loh apa namanya tuh kunci buat lubangnya ee Kensington lock apa itu ee...
**Anggota Tim 2:** Iya fix. Iya Kensington lock.
**Anggota Tim 1:** Iya. Ini kalau kunci ini dibuka ini... enggak? Itu buat ngunci buat masang lock biar enggak kemalaman. Iya. Kalau ditarik enggak pakai. Eh, aku tunggu di depan ya.
**Anggota Tim 2:** Oke. Iya.
**Anggota Tim 1:** Cabut dulu. Enggak sih? Tas. Bawa. Tas. Tas. Ambil minum aja. Minum aja. Heeh. Kending. Learning lah. Learning. Terus baliknya masa gua bisa nyantar ke doang enggak sih? Oh. Heeh. Kan ambil.
