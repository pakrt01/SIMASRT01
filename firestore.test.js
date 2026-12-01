const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const KETUA_UID = "ketua_rudi_uid";
const KETUA_EMAIL = "anvayawijaya@gmail.com";
const WARGA1_UID = "warga_budi_uid";
const WARGA2_UID = "warga_sari_uid";
const RT_CODE = "RT01_RW02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function ketuaDb() {
  return testEnv.authenticatedContext(KETUA_UID, {
    email: KETUA_EMAIL,
    email_verified: true,
  }).firestore();
}

function spoofedKetuaDb() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: KETUA_EMAIL,
    email_verified: false,
  }).firestore();
}

function warga1Db() {
  return testEnv.authenticatedContext(WARGA1_UID, {
    email: "budi@example.com",
    email_verified: true,
  }).firestore();
}

function warga2Db() {
  return testEnv.authenticatedContext(WARGA2_UID, {
    email: "sari@example.com",
    email_verified: true,
  }).firestore();
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(WARGA1_UID).get());
  await assertFails(unauth.collection("kartu_keluarga").where("rtCode", "==", RT_CODE).get());
  await assertFails(unauth.collection("warga").where("rtCode", "==", RT_CODE).get());
  await assertFails(unauth.collection("surat_pengantar").where("userId", "==", WARGA1_UID).get());
  await assertFails(unauth.collection("kas_rt").where("rtCode", "==", RT_CODE).get());
  await assertFails(unauth.collection("iuran_warga").where("rtCode", "==", RT_CODE).get());
  await assertFails(unauth.collection("pengumuman").where("rtCode", "==", RT_CODE).get());
  await assertFails(unauth.collection("aduan_warga").where("userId", "==", WARGA1_UID).get());
});

test("Users: resident creates own profile, cannot escalate role or spoof email", async () => {
  const w1 = warga1Db();
  const spoof = spoofedKetuaDb();
  const k = ketuaDb();
  const now = pastDate();

  // Normal resident create succeeds
  await assertSucceeds(
    w1.collection("users").doc(WARGA1_UID).set({
      userId: WARGA1_UID,
      displayName: "Budi Santoso",
      email: "budi@example.com",
      role: "warga",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-escalation to ketua_rt fails
  await assertFails(
    w1.collection("users").doc(WARGA1_UID).update({
      role: "ketua_rt",
      updatedAt: pastDate(1000),
    })
  );

  // Spoofed unverified email cannot create ketua_rt profile
  await assertFails(
    spoof.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Fake RT",
      email: KETUA_EMAIL,
      role: "ketua_rt",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bootstrapped Ketua RT creates profile & cannot be listed by warga
  await assertSucceeds(
    k.collection("users").doc(KETUA_UID).set({
      userId: KETUA_UID,
      displayName: "Rudi Setiadi",
      email: KETUA_EMAIL,
      role: "ketua_rt",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(w1.collection("users").get());
  await assertSucceeds(k.collection("users").get());
});

test("Kartu Keluarga & Warga: owner isolation, relational parent check, and @DocumentId guard", async () => {
  const w1 = warga1Db();
  const w2 = warga2Db();
  const k = ketuaDb();
  const now = pastDate();

  // Warga 1 creates own KK (without @DocumentId "id")
  await assertSucceeds(
    w1.collection("kartu_keluarga").doc("kk_budi").set({
      noKk: "3510160202900002",
      kepalaKeluarga: "Budi Santoso",
      alamatRumah: "Jl. Melati No. 12 RT 01 RW 02",
      blokNomor: "Blok A-02",
      statusHunian: "Tetap",
      aktif: true,
      ownerUid: WARGA1_UID,
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost "id" field is rejected
  await assertFails(
    w1.collection("kartu_keluarga").doc("kk_ghost").set({
      id: "kk_ghost",
      noKk: "3510160202900099",
      kepalaKeluarga: "Ghost",
      alamatRumah: "Jl. Melati No. 99",
      statusHunian: "Tetap",
      aktif: true,
      ownerUid: WARGA1_UID,
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Warga 1 adds family member under existing KK
  await assertSucceeds(
    w1.collection("warga").doc("warga_dewi").set({
      kkId: "kk_budi",
      nik: "3510166207920004",
      namaLengkap: "Dewi Lestari",
      jenisKelamin: "P",
      tanggalLahir: "1992-07-22",
      hubunganKeluarga: "Istri",
      ownerUid: WARGA1_UID,
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Orphaned warga referencing non-existent KK fails
  await assertFails(
    w1.collection("warga").doc("warga_orphan").set({
      kkId: "kk_nonexistent",
      nik: "3510166207920099",
      namaLengkap: "Orphan",
      jenisKelamin: "L",
      tanggalLahir: "1995-01-01",
      hubunganKeluarga: "Anak",
      ownerUid: WARGA1_UID,
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & unfiltered list fail for Warga 2
  await assertFails(w2.collection("kartu_keluarga").doc("kk_budi").get());
  await assertFails(w2.collection("kartu_keluarga").get());
  await assertSucceeds(w1.collection("kartu_keluarga").where("memberUids", "array-contains", WARGA1_UID).get());
  await assertSucceeds(k.collection("kartu_keluarga").get());
  await assertSucceeds(k.collection("warga").get());
});

test("Surat Pengantar: resident submits Menunggu, cannot self-approve, Ketua RT approves", async () => {
  const w1 = warga1Db();
  const w2 = warga2Db();
  const k = ketuaDb();
  const now = pastDate();

  // Resident cannot create pre-approved letter
  await assertFails(
    w1.collection("surat_pengantar").doc("surat_bad").set({
      userId: WARGA1_UID,
      namaPemohon: "Budi Santoso",
      nikPemohon: "3510162003900003",
      alamatPemohon: "Blok A-02 RT 01 RW 02",
      jenisSurat: "Pengantar KTP / KK",
      keperluan: "Perpanjang KTP",
      status: "Disetujui",
      nomorSurat: "001/SP-RT01/12/2026",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Menunggu submission succeeds
  await assertSucceeds(
    w1.collection("surat_pengantar").doc("surat_1").set({
      userId: WARGA1_UID,
      namaPemohon: "Budi Santoso",
      nikPemohon: "3510162003900003",
      alamatPemohon: "Blok A-02 RT 01 RW 02",
      jenisSurat: "Pengantar KTP / KK",
      keperluan: "Pembuatan e-KTP baru di Disdukcapil",
      status: "Menunggu",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Warga 2 cannot read Warga 1's letter
  await assertFails(w2.collection("surat_pengantar").doc("surat_1").get());
  await assertSucceeds(w1.collection("surat_pengantar").where("userId", "==", WARGA1_UID).get());

  // Resident cannot approve own letter
  await assertFails(
    w1.collection("surat_pengantar").doc("surat_1").update({
      status: "Disetujui",
      nomorSurat: "001/FAKE",
      updatedAt: pastDate(1000),
    })
  );

  // Ketua RT approves letter with nomorSurat & tanggalDisetujui
  await assertSucceeds(
    k.collection("surat_pengantar").doc("surat_1").update({
      status: "Disetujui",
      nomorSurat: "001/SP-RT01/12/2026",
      catatanRt: "Disetujui oleh Ketua RT Rudi Setiadi",
      tanggalDisetujui: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state: resident cannot modify after approval
  await assertFails(
    w1.collection("surat_pengantar").doc("surat_1").update({
      keperluan: "Diubah diam-diam",
      updatedAt: pastDate(500),
    })
  );
});

test("Keuangan & Iuran: atomic Lunas batch to Kas RT, residents read Kas RT with rtCode filter", async () => {
  const w1 = warga1Db();
  const k = ketuaDb();
  const now = pastDate();

  // Setup KK first
  await assertSucceeds(
    k.collection("kartu_keluarga").doc("kk_budi").set({
      noKk: "3510160202900002",
      kepalaKeluarga: "Budi Santoso",
      alamatRumah: "Jl. Melati No. 12 RT 01 RW 02",
      blokNomor: "Blok A-02",
      statusHunian: "Tetap",
      aktif: true,
      ownerUid: WARGA1_UID,
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ketua RT creates monthly iuran bill
  await assertSucceeds(
    k.collection("iuran_warga").doc("iuran_1").set({
      kkId: "kk_budi",
      kepalaKeluarga: "Budi Santoso",
      blokNomor: "Blok A-02",
      bulan: 12,
      tahun: 2026,
      nominal: 25000,
      statusBayar: "Belum Bayar",
      memberUids: [WARGA1_UID],
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Resident uploads payment proof -> Menunggu Verifikasi
  await assertSucceeds(
    w1.collection("iuran_warga").doc("iuran_1").update({
      statusBayar: "Menunggu Verifikasi",
      buktiBayarBase64: "ZHVtbXlfYmFzZTY0X3Byb29m",
      updatedAt: pastDate(2000),
    })
  );

  // Resident cannot mark Lunas
  await assertFails(
    w1.collection("iuran_warga").doc("iuran_1").update({
      statusBayar: "Lunas",
      updatedAt: pastDate(1500),
    })
  );

  // Marking Lunas WITHOUT atomic kas_rt document fails (existsAfter check)
  await assertFails(
    k.collection("iuran_warga").doc("iuran_1").update({
      statusBayar: "Lunas",
      kasId: "kas_missing",
      updatedAt: pastDate(1500),
    })
  );

  // Atomic batch: create kas_rt + update iuran_warga to Lunas succeeds!
  const batch = k.batch();
  const kasRef = k.collection("kas_rt").doc("kas_iuran_1");
  batch.set(kasRef, {
    jenisTransaksi: "Masuk",
    kategori: "Iuran Bulanan",
    nominal: 25000,
    keterangan: "Iuran 12/2026 - KK Budi Santoso",
    tanggalTransaksi: "2026-12-01",
    dicatatOlehUid: KETUA_UID,
    dicatatOlehNama: "Rudi Setiadi",
    rtCode: RT_CODE,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  batch.update(k.collection("iuran_warga").doc("iuran_1"), {
    statusBayar: "Lunas",
    kasId: "kas_iuran_1",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Resident can list kas_rt with rtCode filter, unfiltered query rejected, cannot write kas_rt
  await assertSucceeds(w1.collection("kas_rt").where("rtCode", "==", RT_CODE).get());
  await assertFails(w1.collection("kas_rt").get());
  await assertFails(
    w1.collection("kas_rt").doc("kas_hack").set({
      jenisTransaksi: "Keluar",
      kategori: "Hack",
      nominal: 500000,
      keterangan: "Unauthorized",
      tanggalTransaksi: "2026-12-01",
      dicatatOlehUid: WARGA1_UID,
      dicatatOlehNama: "Budi",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Pengumuman & Aduan Warga: RBAC and query alignment", async () => {
  const w1 = warga1Db();
  const w2 = warga2Db();
  const k = ketuaDb();
  const now = pastDate();

  // Only Ketua RT publishes pengumuman
  await assertFails(
    w1.collection("pengumuman").doc("info_bad").set({
      judul: "Fake Info",
      isi: "Tidak sah",
      kategori: "Info Umum",
      dibuatOlehUid: WARGA1_UID,
      dibuatOlehNama: "Budi",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    k.collection("pengumuman").doc("info_1").set({
      judul: "Kerja Bakti Minggu Pagi",
      isi: "Berkumpul pukul 07.00 WIB di Pos RT 01 RW 02",
      kategori: "Kerja Bakti",
      dibuatOlehUid: KETUA_UID,
      dibuatOlehNama: "Rudi Setiadi",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(w1.collection("pengumuman").where("rtCode", "==", RT_CODE).get());
  await assertFails(w1.collection("pengumuman").get());

  // Resident submits aduan
  await assertSucceeds(
    w1.collection("aduan_warga").doc("aduan_1").set({
      userId: WARGA1_UID,
      namaPelapor: "Budi Santoso",
      judul: "Lampu PJU Blok A Mati",
      deskripsi: "Lampu jalan depan rumah Blok A-02 mati sejak kemarin malam.",
      status: "Baru",
      rtCode: RT_CODE,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read fails; Ketua RT responds
  await assertFails(w2.collection("aduan_warga").doc("aduan_1").get());
  await assertSucceeds(w1.collection("aduan_warga").where("userId", "==", WARGA1_UID).get());
  await assertSucceeds(
    k.collection("aduan_warga").doc("aduan_1").update({
      status: "Diproses",
      tanggapanRt: "Sudah dikoordinasikan dengan petugas teknisi RT.",
      updatedAt: pastDate(500),
    })
  );
});
