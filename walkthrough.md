# Walkthrough Final: Automation Testing Portal Admin `magang.dikahadir.com` (451 TCs)

Seluruh fase implementasi **Portal Admin HRD** (**451 Test Cases**: **321 Web UI** + **130 REST Assured API**) untuk **Tester Deny (238 TCs)** dan **Tester Aji (213 TCs)** telah selesai diintegrasikan ke branch `main`.

---

## 1. Deliverables Utama yang Diselesaikan

1. **Core Thread-Safe Engine & Keamanan `.env` + Base64**:
   - `DriverFactory` (default `headless = true`), `BasePage`, `BaseTest`, `BaseApiTest` (`RestAssured.useRelaxedHTTPSValidation()` + `SecurityUtil.decodeOrThrow`), `EnvConfig` (prioritas `-D` System Property → OS Environment Variable → `.env` lokal git-ignored), `SecurityUtil`, `Constants` (tersinkron dengan `.env` & `HYBRID_EMPLOYEE_NIK = "D8240010"`, 0 hardcoded password di `src/`), `.env.example`, `.gitignore`, `EmployeeApiHelper`, `ExtentManager` (`451 TCs`), `ExtentTestManager`, dan `TestListener`.
2. **Modul Tester Deny (`238 / 238 TCs` — 173 Web UI + 65 REST API)**:
   - POM: `AdminLoginPage`, `AdminReportsGroupAPage`, `AdminLeavePage`, `AdminImportPage`, `AdminManagementGroupAPage`, `AdminCrossModuleE2EPage`.
   - Test Classes: `AdminLoginTest` (`12`), `AdminReportsGroupATest` (`54`), `AdminImportTest` (`16`), `AdminManagementGroupATest` (`85`), `AdminCrossModuleDenyE2ETest` (`6`), `AdminGroupAApiTest` (`65`).
   - Suite XML: [testng-deny.xml](src/test/resources/testng-deny.xml).
3. **Modul Tester Aji (`213 / 213 TCs` — 148 Web UI + 65 REST API)**:
   - POM: `AdminDashboardPage`, `AdminReportsGroupBPage`, `AdminApprovalPage`, `AdminDownloadPage`, `AdminManagementGroupBPage`, `AdminCrossModuleAjiE2EPage`.
   - Test Classes: `AdminDashboardTest` (`13`), `AdminReportsGroupBTest` (`74`), `AdminManagementGroupBTest` (`56`), `AdminCrossModuleAjiE2ETest` (`5`), `AdminGroupBApiTest` (`65`).
   - Suite XML: [testng-aji.xml](src/test/resources/testng-aji.xml).
4. **Master & Category Suites (Fase 6)**:
   - Seluruh 11 kelas pengujian telah didaftarkan pada [testng.xml](src/test/resources/testng.xml), [testng-smoke.xml](src/test/resources/testng-smoke.xml), [testng-regression.xml](src/test/resources/testng-regression.xml), [testng-positive.xml](src/test/resources/testng-positive.xml), dan [testng-negative.xml](src/test/resources/testng-negative.xml).
   - Validasi parser XML pada ketujuh file `src/test/resources/testng*.xml` → **7/7 `XML OK`**.
5. **Dokumentasi & Sinkronisasi Proyek**:
   - [README.md](README.md) (mencakup panduan setup, cara run suite, dan aturan eksekusi sekuensial Admin vs Karyawan), [tasklist.md](tasklist.md), [plan.md](plan.md), [WebKaryawanPrompt.md](WebKaryawanPrompt.md), dan [docs/SIT_Scenario_Magang_Hadir.xlsx](docs/SIT_Scenario_Magang_Hadir.xlsx) (**SIT v5.1 — 755 TCs** identik dengan repositori `final-project-karyawan`).

---

## 2. Ringkasan Hasil Eksekusi Terverifikasi

| Ruang Lingkup Eksekusi | Command | Run | Pass | Fail | Skip | Catatan Hasil |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Kompilasi Lengkap** | `mvn clean test-compile` | — | — | 0 | 0 | **`BUILD SUCCESS`** (`20 main + 15 test` files; `0` hardcoded Base64 di `src/`) |
| **Verifikasi Auth `.env` (UI & API)** | `mvn test "-Dtest=AdminLoginTest#testSIT_ADM_UI_001*+testSIT_ADM_UI_007*,AdminGroupAApiTest#testSIT_ADM_API_001*+testSIT_ADM_API_091*" "-Dheadless=true"` | 4 | 4 | 0 | 0 | **100% PASS** (`Loaded 8 entries from .env`; mode `_B64`, plaintext OS Env, & fail-fast tanpa `.env` terverifikasi) |
| **Admin Group A API (Deny)** | `mvn test -Dtest=AdminGroupAApiTest` | 65 | 47 | 18 | 0 | 4 Known Defects + 14 Strict QA Validasi/RBAC/IDOR |
| **Admin Management Group B (Aji)** | `mvn test -Dtest=AdminManagementGroupBTest -Dheadless=true` | 56 | 55 | 1 | 0 | 1 `[NEW DEFECT]` pagination 5 baris pada `/management/unit-leave` (`SIT_ADM_UI_285`) |
| **Admin Cross-Module E2E (Aji)** | `mvn test -Dtest=AdminCrossModuleAjiE2ETest -Dheadless=true` | 5 | 5 | 0 | 0 | **100% PASS** (`SIT_ADM_UI_316–320` + cleanup HTTP 200) |
| **Admin Group B API (Aji)** | `mvn test -Dtest=AdminGroupBApiTest` | 65 | 52 | 13 | 0 | 1 Known Defect (`SIT_ADM_API_119` `/calendar`) + 6 RBAC Escalation + 6 Validasi/500 |
| **Smoke Critical Path (11 Kelas)** | `mvn test "-DsuiteXmlFile=src/test/resources/testng-smoke.xml" "-Dheadless=true"` | 79 | 73 | 6 | 0 | Menghasilkan [reports/ExtentReport.html](reports/ExtentReport.html) gabungan Deny + Aji (UI + API). Fail: `SIT_ADM_UI_167` (`[NEW DEFECT] Gagal import excel`), `065` (prasyarat cuti aktif), `230`/`247`/`268`/`312` (timing render saat run berurutan panjang). |

---

## 3. Temuan Defect & Celah Keamanan Utama pada SUT

- **Known Defect & Frontend Bugs (UI)**:
  - **Pagination `Rows per page = 5`**: Label berubah ke `1-5 of ...`, tetapi jumlah baris DOM tetap `10` pada `Management-User` (`SIT_ADM_UI_197`) dan `Management-Aturan Cuti` (`SIT_ADM_UI_285`).
  - **Import Cuti**: Upload `cuti_valid.xlsx` gagal dengan pesan `Gagal import excel` (`SIT_ADM_UI_167` / `SIT_ADM_API_069`).
  - **Broken Images**: Gambar dari host statis `/uploads/*` mengembalikan HTTP 404 (`SIT_ADM_API_083`).
- **Temuan Keamanan Backend (REST API — Strict QA)**:
  - **Missing Auth**: `GET /calendar` (`SIT_ADM_API_119`), `GET /export-leave` (`076`), `POST /upload-excel-status-users` (`066`), `POST /daily-report` (`081`), `POST /upload` (`086`) dapat diakses tanpa Bearer Token.
  - **Missing RBAC / Privilege Escalation**: Token karyawan biasa dapat memanggil endpoint Admin pada `/import-absen-users` (`064`), `/import-leave` (`071`), `/export-user` (`074`), `/sync-approval` (`089`), `POST /users` role admin (`093`), `DELETE /users/{id}` (`095`), `/api/approval/leave/{id}` (`098`), `/shifting-approval/{id}` (`100`), `/business-trips/{id}` (`103`), `POST /division` (`129`), dan `POST /location-point` (`130`).
  - **Unhandled HTTP 500 & Weak Validation**: Payload invalid / kosong atau UUID tidak ditemukan menghasilkan HTTP 500 SQL/null error (`007`, `037`, `040`, `055`, `070`, `106`, `115`) atau diterima `HTTP 201` (`084`, `085`, `110`).
