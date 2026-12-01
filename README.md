# HADIR Magang Admin — Enterprise Test Automation Framework

Repositori **Enterprise Web UI & API Test Automation Framework** khusus untuk **Portal Admin HRD** pada platform [magang.dikahadir.com](https://magang.dikahadir.com), mencakup **464 Test Cases** (**330 Web UI** + **134 REST Assured API**) sesuai matriks [docs/SIT_Scenario_Magang_Hadir.xlsx](docs/SIT_Scenario_Magang_Hadir.xlsx) (**SIT v5.2**).

---

## ⚠️ Aturan Wajib Eksekusi (Lingkungan Staging Bersama)

> [!CAUTION]
> **Eksekusi Sekuensial / Bergantian (`final-project-admin` vs `final-project-karyawan`)**
> 
> Suite **Admin** (`final-project-admin`) dan suite **Karyawan** (`final-project-karyawan`) **DILARANG dijalankan secara paralel / bersamaan**.
> Kedua repositori menggunakan server staging (`magang.dikahadir.com` & `api-dev.dikahadir.com`) dan akun referensi yang sama (`admin@hadir.com` serta `hadirsqa1@gmail.com` NIK `D8240010`). Jalankan kedua proyek **secara bergantian** untuk mencegah tabrakan state data approval/cuti, kegagalan transaksi, maupun rate-limiting server.

---

## Tech Stack

| Komponen | Versi / Konfigurasi |
| :--- | :--- |
| **Java** | Java 21 LTS |
| **Build Tool** | Apache Maven (`maven-compiler-plugin` `3.13.0`, `maven-surefire-plugin` `3.5.0`) |
| **Web UI Automation** | Selenium WebDriver `4.52.0` (Chrome, default `headless = true`) |
| **API & Hybrid Testing** | REST Assured `6.3.0` + `json-path` + `json-schema-validator` |
| **Test Runner** | TestNG `7.12.0` |
| **Reporting** | ExtentReports `5.1.2` (`ExtentSparkReporter` Dark Theme + Base64 failure screenshot) |
| **Data & Utilities** | Apache POI `5.2.5`, Jackson Databind `2.17.2`, Commons IO `2.16.1`, SLF4J `2.0.16` |

---

## Pembagian Tugas & Cakupan Pengujian (464 Admin TCs)

| SDET / Group | Web UI & Hybrid E2E (`330 TCs`) | REST Assured API (`134 TCs`) | Total | Suite Runner |
| :--- | :--- | :--- | :---: | :--- |
| **Tester Deny** | **182 TCs**: Login (`001–012`), Laporan Group A (`026–079`), Import (`154–169`), Management Group A (`170–254`), Cross-Module E2E Deny (`311–315, 321`), Ubah Password (`322–330`) | **69 TCs** (`SIT_ADM_API_001–030, 061–095, 131–134`): Auth/JWT, Users CRUD, Activity/Corrections GET, Bulk Import Excel, Binary Export/Reports, Upload Security, Sync, RBAC & Ubah Password | **251 TCs** (`54.1%`) | `testng-deny.xml` |
| **Tester Aji** | **148 TCs**: Dashboard (`013–025`), Laporan Group B + Approval + Download (`080–153`), Management Group B (`255–310`), Cross-Module E2E Aji (`316–320`) | **65 TCs** (`SIT_ADM_API_031–060, 096–130`): Reports GET/SLA, Approvals & State Workflow, Master Data CRUD 14 Resources & Calendar Auth | **213 TCs** (`45.9%`) | `testng-aji.xml` |

---

## Struktur Direktori

```text
final-project-admin/
├── pom.xml
├── .env.example
├── README.md
├── plan.md
├── tasklist.md
├── walkthrough.md
├── WebKaryawanPrompt.md
├── docs/
│   └── SIT_Scenario_Magang_Hadir.xlsx       # Single Source of Truth SIT v5.2 (768 TCs: 464 Admin + 304 Karyawan)
├── reports/
│   ├── ExtentReport.html
│   └── screenshots/
└── src/
    ├── main/java/com/juaracoding/magang/
    │   ├── drivers/DriverFactory.java       # ThreadLocal WebDriver, headless=true default
    │   ├── pages/
    │   │   ├── BasePage.java
    │   │   └── admin/
    │   │       ├── deny/                    # AdminLoginPage, AdminChangePasswordPage, AdminReportsGroupAPage, AdminLeavePage, AdminImportPage, AdminManagementGroupAPage, AdminCrossModuleE2EPage
    │   │       └── aji/                     # AdminDashboardPage, AdminReportsGroupBPage, AdminApprovalPage, AdminDownloadPage, AdminManagementGroupBPage, AdminCrossModuleAjiE2EPage
    │   ├── reports/{ExtentManager,ExtentTestManager}.java
    │   └── utils/{Constants,EnvConfig,SecurityUtil,ScreenshotUtil}.java
    └── test/
        ├── java/com/juaracoding/magang/
        │   ├── BaseTest.java
        │   ├── listeners/TestListener.java  # Auto-tag Tester Deny/Aji, UI/API, Base64 screenshot on failure
        │   ├── api/
        │   │   ├── BaseApiTest.java         # REST Assured + relaxedHTTPSValidation()
        │   │   ├── helper/EmployeeApiHelper.java
        │   │   └── admin/{AdminGroupAApiTest,AdminGroupBApiTest}.java
        │   └── tests/admin/
        │       ├── deny/{AdminLoginTest,AdminChangePasswordTest,AdminReportsGroupATest,AdminImportTest,AdminManagementGroupATest,AdminCrossModuleDenyE2ETest}.java
        │       └── aji/{AdminDashboardTest,AdminReportsGroupBTest,AdminManagementGroupBTest,AdminCrossModuleAjiE2ETest}.java
        └── resources/
            ├── testng.xml                   # Master Suite (464 TCs)
            ├── testng-deny.xml              # Suite Tester Deny (251 TCs)
            ├── testng-aji.xml               # Suite Tester Aji (213 TCs)
            ├── testng-smoke.xml             # Smoke Critical Path Suite
            ├── testng-regression.xml        # Full Regression Suite
            ├── testng-positive.xml          # Positive Scenarios Suite
            ├── testng-negative.xml          # Negative & Security Scenarios Suite
            └── testdata/                    # Fixtures Excel (.xlsx) & Foto (.jpg/.png/.pdf)
```

---

## Setup Environment & Kredensial (`.env`)

Seluruh kredensial staging tidak disimpan di dalam kode sumber (GitHub). Sebelum menjalankan test secara lokal:

1. Salin template environment menjadi file `.env` (file `.env` otomatis di-ignore oleh `.gitignore`):
   ```bash
   cp .env.example .env
   ```
2. Isi kredensial staging pada `.env` (mendukung **plaintext** standar maupun **`_B64` Base64**):
   - Plaintext: `ADMIN_PASSWORD=...` & `HYBRID_EMPLOYEE_PASSWORD=...`
   - Base64: `ADMIN_PASSWORD_B64=...` & `HYBRID_EMPLOYEE_PASSWORD_B64=...`
3. *(Opsional jika nanti diintegrasikan ke CI/CD seperti GitHub Actions / Jenkins)* Simpan nilai variabel di atas pada **Repository Secrets**, lalu ekspor sebagai environment variable pada workflow step:
   ```yaml
   env:
     ADMIN_PASSWORD: ${{ secrets.ADMIN_PASSWORD }}
     HYBRID_EMPLOYEE_PASSWORD: ${{ secrets.HYBRID_EMPLOYEE_PASSWORD }}
   ```

Urutan prioritas pembacaan konfigurasi oleh [EnvConfig.java](src/main/java/com/juaracoding/magang/utils/EnvConfig.java):
`JVM System Property (-D...)` → `OS Environment Variable` → `.env` lokal → default fallback.

---

## Cara Menjalankan Pengujian

### 1. Kompilasi Proyek
```bash
mvn clean test-compile
```

### 2. Menjalankan TestNG Suites (Headless Default)
```bash
# Master Suite (seluruh 464 TCs Admin)
mvn clean test

# Suite per Tester
mvn test -DsuiteXmlFile=src/test/resources/testng-deny.xml
mvn test -DsuiteXmlFile=src/test/resources/testng-aji.xml

# Suite per Kategori
mvn test -DsuiteXmlFile=src/test/resources/testng-smoke.xml
mvn test -DsuiteXmlFile=src/test/resources/testng-regression.xml
mvn test -DsuiteXmlFile=src/test/resources/testng-positive.xml
mvn test -DsuiteXmlFile=src/test/resources/testng-negative.xml
```

### 3. Menjalankan Satu Kelas Spesifik / Mode Browser Terlihat
```bash
# Jalankan 1 kelas test spesifik
mvn test -Dtest=AdminGroupBApiTest
mvn test -Dtest=AdminManagementGroupBTest -Dheadless=false
```

*(Catatan Windows PowerShell: bungkus argumen `-D...` yang mengandung titik dengan tanda kutip, misal `mvn test "-DsuiteXmlFile=src/test/resources/testng-smoke.xml"`.)*

---

## Keamanan Kredensial
- Seluruh password tidak disimpan hardcoded di dalam repositori. Nilai kredensial dibaca saat runtime melalui [EnvConfig.java](src/main/java/com/juaracoding/magang/utils/EnvConfig.java) (prioritas: `-D` System Property → OS Environment Variable → file `.env` lokal git-ignored), disalurkan lewat [Constants.java](src/main/java/com/juaracoding/magang/utils/Constants.java), dan didekode di memori oleh [SecurityUtil.java](src/main/java/com/juaracoding/magang/utils/SecurityUtil.java).
- Pengujian API menggunakan endpoint FeathersJS riil (`https://api-dev.dikahadir.com/hadir-api-magang`) dengan `RestAssured.useRelaxedHTTPSValidation()` pada [BaseApiTest.java](src/test/java/com/juaracoding/magang/api/BaseApiTest.java).

---

## Laporan Hasil Pengujian
- **ExtentReport HTML**: [reports/ExtentReport.html](reports/ExtentReport.html) — mendukung filter kategori `Tester Deny`, `Tester Aji`, `Selenium Web UI`, `REST Assured API`, serta `smoke` / `regression` / `positive` / `negative`.
  - *Preview langsung di browser*: [Lihat ExtentReport via HTMLPreview](https://htmlpreview.github.io/?https://github.com/DenyIM/aji-deny-final-project-juaracoding-admin/blob/main/reports/ExtentReport.html)
- **Ringkasan Full Run Admin (1 Des 2026 — 464 TCs)**: `295 Passed` | `169 Failed` (`107` *staging login rate-limit* di tengah eksekusi beruntun, `30` *Known Defect/Security*, `32` lainnya) | `0 Skipped` | Durasi: `04:34 jam`.
- **Failure Screenshots**: [reports/screenshots/](reports/screenshots/) (disematkan juga sebagai Base64 di dalam `ExtentReport.html`).
- **Maven Surefire XML**: `target/surefire-reports/`.
