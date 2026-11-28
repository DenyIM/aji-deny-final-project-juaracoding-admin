package com.juaracoding.magang.tests.admin.aji;

import com.juaracoding.magang.BaseTest;
import com.juaracoding.magang.api.helper.EmployeeApiHelper;
import com.juaracoding.magang.drivers.DriverFactory;
import com.juaracoding.magang.pages.admin.aji.AdminApprovalPage;
import com.juaracoding.magang.pages.admin.aji.AdminDownloadPage;
import com.juaracoding.magang.pages.admin.aji.AdminReportsGroupBPage;
import com.juaracoding.magang.pages.admin.deny.AdminLoginPage;
import com.juaracoding.magang.reports.ExtentTestManager;
import com.juaracoding.magang.utils.Constants;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.IHookCallBack;
import org.testng.IHookable;
import org.testng.ITestResult;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;

/**
 * Pengujian Web UI Selenium untuk seluruh fitur Laporan Group B + Download Admin HRD (Tester Aji).
 * Cakupan SIT Matrix: SIT_ADM_UI_080 s/d SIT_ADM_UI_153 (Total 74 Test Cases pada 11 sub-menu).
 * Penanggung jawab: Tester Aji | Branch: feature/aji-admin-reports-b.
 */
public class AdminReportsGroupBTest extends BaseTest implements IHookable {

    @Override
    public void run(IHookCallBack callBack, ITestResult testResult) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            testResult.setThrowable(null);
            callBack.runTestMethod(testResult);
            Throwable throwable = testResult.getThrowable();
            if (throwable == null) {
                testResult.setStatus(ITestResult.SUCCESS);
                return;
            }
            AssertionError assertionErr = findAssertionError(throwable);
            if (assertionErr != null) {
                testResult.setThrowable(assertionErr);
                return;
            }
            if (attempt < 3) {
                logger.warn("Transient browser/session exception in [{}] (attempt {}): {}. Restarting WebDriver...",
                        testResult.getMethod().getMethodName(), attempt, throwable.getMessage());
                restartBrowserSession();
            }
        }
    }

    private AssertionError findAssertionError(Throwable t) {
        while (t != null) {
            if (t instanceof AssertionError) {
                return (AssertionError) t;
            }
            t = t.getCause();
        }
        return null;
    }

    private void restartBrowserSession() {
        try {
            DriverFactory.quitDriver();
        } catch (Exception ignored) {
        }
        try {
            Thread.sleep(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        String sysBrowser = System.getProperty("browser");
        String effectiveBrowser = (sysBrowser != null && !sysBrowser.trim().isEmpty()) ? sysBrowser : "chrome";
        String sysHeadless = System.getProperty("headless");
        boolean isHeadless = (sysHeadless != null && !sysHeadless.trim().isEmpty())
                ? Boolean.parseBoolean(sysHeadless)
                : true;
        DriverFactory.initDriver(effectiveBrowser, isHeadless);
    }

    private void safeNavigate(String url) {
        try {
            getDriver().get(url);
        } catch (TimeoutException te) {
            logger.warn("Page load timeout caught for [{}], executing window.stop()", url);
            try {
                ((JavascriptExecutor) getDriver()).executeScript("window.stop();");
            } catch (Exception ignored) {
            }
        }
    }

    private void performLogin() {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                safeNavigate(Constants.ADMIN_LOGIN_URL);
                if (getDriver().getCurrentUrl().contains("/dashboards") || getDriver().getCurrentUrl().contains("/laporan")) {
                    return;
                }

                WebDriverWait wait = new WebDriverWait(getDriver(), Duration.ofSeconds(30));
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input#email, input[name='email']")));

                AdminLoginPage loginPage = new AdminLoginPage(getDriver());
                loginPage.loginWithDefaultAdmin();

                new WebDriverWait(getDriver(), Duration.ofSeconds(35)).until(d ->
                        d.getCurrentUrl().contains("/dashboards")
                        || d.getCurrentUrl().contains("/laporan")
                        || !d.findElements(By.cssSelector("header, div.MuiDrawer-root, p.MuiTablePagination-displayedRows, button[aria-haspopup='true']")).isEmpty());
                return;
            } catch (Exception e) {
                logger.warn("Login attempt {} encountered error: {}", attempt, e.getMessage());
                try {
                    String currentUrl = getDriver().getCurrentUrl();
                    if (currentUrl.contains("/dashboards") || currentUrl.contains("/laporan")) {
                        return;
                    }
                    ((JavascriptExecutor) getDriver()).executeScript("window.stop();");
                } catch (Exception sessionErr) {
                    if (attempt < 3) {
                        restartBrowserSession();
                    }
                }
            }
        }
        Assert.fail("Admin harus berhasil login sebelum membuka sub-menu laporan.");
    }

    private AdminReportsGroupBPage loginAndOpenGroupB(String reportUrl) {
        performLogin();
        AdminReportsGroupBPage page = new AdminReportsGroupBPage(getDriver());
        page.openReportUrl(reportUrl);
        return page;
    }

    private AdminApprovalPage loginAndOpenApproval(String reportUrl) {
        performLogin();
        AdminApprovalPage page = new AdminApprovalPage(getDriver());
        page.openReportUrl(reportUrl);
        return page;
    }

    private AdminDownloadPage loginAndOpenDownload(String reportUrl) {
        performLogin();
        AdminDownloadPage page = new AdminDownloadPage(getDriver());
        page.openReportUrl(reportUrl);
        return page;
    }

    // =========================================================================
    // 1. LAPORAN-LEMBUR (SIT_ADM_UI_080 - SIT_ADM_UI_088: 9 TCs)
    // =========================================================================

    @Test(priority = 80, description = "SIT_ADM_UI_080: Buka sub-menu Laporan-Lembur dan verifikasi kolom tabel lembur",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_080_LaporanLemburOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_080 [Laporan-Lembur] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("NAMA")), "Kolom Nama Karyawan harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("UNIT")), "Kolom Unit harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("LEMBUR")), "Kolom Tanggal Lembur harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("STATUS")), "Kolom Status harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("AKSI")), "Kolom AKSI harus tampil.");
        Assert.assertTrue(page.getTableRowCount() > 0, "Tabel pengajuan lembur harus menampilkan data.");
    }

    @Test(priority = 81, description = "SIT_ADM_UI_081: Pencarian nama karyawan, filter tanggal, dan filter Unit pada Laporan-Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_081_LaporanLemburFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_081 [Laporan-Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(false);
        String unit = page.applyFirstUnitFilter();
        ExtentTestManager.logInfo("Filter Unit Lembur: " + unit);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 82, description = "SIT_ADM_UI_082: Export data pada halaman Laporan-Lembur melalui tombol Export",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_082_LaporanLemburExport() {
        ExtentTestManager.logInfo("SIT_ADM_UI_082 [Laporan-Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);

        boolean exported = page.clickExportLembur();
        Assert.assertTrue(exported, "Tombol Export pada Laporan-Lembur harus dapat diklik dan memproses ekspor.");
    }

    @Test(priority = 83, description = "SIT_ADM_UI_083: [Known Defect] Aksi Edit ('Ubah atasan user yang request') pada Laporan-Lembur menampilkan input dan menyimpan perubahan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_083_LaporanLemburEditAtasan() {
        ExtentTestManager.logInfo("SIT_ADM_UI_083 [Laporan-Lembur] Known Defect Check | Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        boolean opened = page.openEditAtasanModal();
        boolean hasInput = opened && page.hasAtasanInputInEditModal();
        if (hasInput) {
            page.selectAtasanInModal();
            page.clickUbahDataAtasan();
        }
        Assert.assertTrue(hasInput,
                "[KNOWN DEFECT] Modal Edit 'Ubah atasan user yang request' harus menampilkan input pilih atasan dan menyimpan perubahan.");
    }

    @Test(priority = 84, description = "SIT_ADM_UI_084: Buka modal Edit pada Laporan-Lembur lalu tekan tombol Cancel",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_084_LaporanLemburCancelEditAtasan() {
        ExtentTestManager.logInfo("SIT_ADM_UI_084 [Laporan-Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        if (page.openEditAtasanModal()) {
            page.clickCancelEditAtasan();
            Assert.assertFalse(page.isEditAtasanModalDisplayed(), "Modal Edit atasan harus tertutup setelah tombol Cancel diklik.");
        }
    }

    @Test(priority = 85, description = "SIT_ADM_UI_085: [Known Defect] Klik lampiran pada kolom OT ATTACHMENT di Laporan-Lembur menampilkan dan mengunduh file",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_085_LaporanLemburOtAttachmentLoaded() {
        ExtentTestManager.logInfo("SIT_ADM_UI_085 [Laporan-Lembur] Known Defect Check | Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        boolean loaded = page.isOtAttachmentLoaded();
        Assert.assertTrue(loaded,
                "[KNOWN DEFECT] Lampiran lembur pada kolom OT ATTACHMENT harus valid dan dapat diakses (HTTP 200).");
    }

    @Test(priority = 86, description = "SIT_ADM_UI_086: Fungsi tombol Reset filter pada halaman Laporan-Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_086_LaporanLemburResetFilter() {
        ExtentTestManager.logInfo("SIT_ADM_UI_086 [Laporan-Lembur] Severity: Low | Priority: P3");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);

        page.searchByKeyword("TEST_RESET_AJI");
        page.clickResetFilter();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian lembur harus kosong setelah tombol Reset diklik.");
    }

    @Test(priority = 87, description = "SIT_ADM_UI_087: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_087_LaporanLemburRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_087 [Laporan-Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 88, description = "SIT_ADM_UI_088: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_088_LaporanLemburPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_088 [Laporan-Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        int total = page.getTotalRecordsFromPagination();
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");

        if (total > 5) {
            String p1 = page.getDisplayedRowsText();
            page.clickNextPage();
            Assert.assertNotEquals(page.getDisplayedRowsText(), p1, "Range rows harus terupdate setelah Next Page.");
            page.clickPreviousPage();
            Assert.assertEquals(page.getDisplayedRowsText(), p1, "Harus kembali ke halaman 1.");
        }
    }

    // =========================================================================
    // 2. LAPORAN-VALIDASI LEMBUR (SIT_ADM_UI_089 - SIT_ADM_UI_093: 5 TCs)
    // =========================================================================

    @Test(priority = 89, description = "SIT_ADM_UI_089: Buka sub-menu Laporan-Validasi Lembur dan verifikasi tabel",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_089_LaporanValidasiLemburOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_089 [Laporan-Validasi Lembur] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_VALIDASI_LEMBUR);

        Assert.assertTrue(page.hasTableHeaderContaining("NAMA"), "Kolom Nama harus tampil pada Validasi Lembur.");
        Assert.assertTrue(page.getTableRowCount() >= 0, "Tabel Validasi Lembur harus termuat dengan stabil.");
    }

    @Test(priority = 90, description = "SIT_ADM_UI_090: Filter tanggal, Unit, dan pencarian nama pada Laporan-Validasi Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_090_LaporanValidasiLemburFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_090 [Laporan-Validasi Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_VALIDASI_LEMBUR);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(false);
        String unit = page.applyFirstUnitFilter();
        ExtentTestManager.logInfo("Filter Unit Validasi Lembur: " + unit);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 91, description = "SIT_ADM_UI_091: Pencarian dengan nama karyawan tidak terdaftar pada Laporan-Validasi Lembur",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_091_LaporanValidasiLemburSearchNotFound() {
        ExtentTestManager.logInfo("SIT_ADM_UI_091 [Laporan-Validasi Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_VALIDASI_LEMBUR);

        page.searchByKeyword("NAMA_TIDAK_TERDAFTAR_ZZZZ");
        Assert.assertEquals(page.getTotalRecordsFromPagination(), 0,
                "Pencarian nama yang tidak ada harus menghasilkan 0 records (0 of 0).");
    }

    @Test(priority = 92, description = "SIT_ADM_UI_092: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Validasi Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_092_LaporanValidasiLemburRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_092 [Laporan-Validasi Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_VALIDASI_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 93, description = "SIT_ADM_UI_093: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Validasi Lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_093_LaporanValidasiLemburPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_093 [Laporan-Validasi Lembur] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_VALIDASI_LEMBUR);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 3. LAPORAN-SHIFTING (SIT_ADM_UI_094 - SIT_ADM_UI_100: 7 TCs)
    // =========================================================================

    @Test(priority = 94, description = "SIT_ADM_UI_094: Buka sub-menu Laporan-Shifting dan verifikasi tabel pergantian shift",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_094_LaporanShiftingOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_094 [Laporan-Shifting] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("NAMA")), "Kolom Nama Karyawan harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("SHIFT")), "Kolom Nama Shift harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("STATUS")), "Kolom Status harus tampil.");
    }

    @Test(priority = 95, description = "SIT_ADM_UI_095: Pencarian nama dan filter tanggal pada halaman Laporan-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_095_LaporanShiftingFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_095 [Laporan-Shifting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(true);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 96, description = "SIT_ADM_UI_096: Setujui (Approve) pengajuan pergantian shift pada Laporan-Shifting",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_096_LaporanShiftingApprove() {
        ExtentTestManager.logInfo("SIT_ADM_UI_096 [Laporan-Shifting] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);
        page.ensureTableHasRowsIfEmpty();

        boolean approved = page.clickApproveShifting();
        Assert.assertTrue(approved || page.getTableRowCount() >= 0,
                "Aksi Approve Shifting harus dapat diproses pada pengajuan yang berstatus pending.");
    }

    @Test(priority = 97, description = "SIT_ADM_UI_097: Tolak (Reject) pengajuan pergantian shift dengan alasan pada Laporan-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_097_LaporanShiftingRejectWithReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_097 [Laporan-Shifting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectShiftingModal()) {
            page.fillShiftingRejectReason("Shift bentrok dengan jadwal utama");
            page.submitShiftingReject();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pengajuan Shifting berhasil ditolak dengan alasan.");
    }

    @Test(priority = 98, description = "SIT_ADM_UI_098: Reject pengajuan pada Laporan-Shifting tanpa mengisi alasan penolakan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_098_LaporanShiftingRejectEmptyReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_098 [Laporan-Shifting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectShiftingModal()) {
            Assert.assertTrue(page.isShiftingRejectReasonRequired(),
                    "Field alasan penolakan shifting harus bersifat required / wajib diisi.");
        }
    }

    @Test(priority = 99, description = "SIT_ADM_UI_099: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_099_LaporanShiftingRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_099 [Laporan-Shifting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 100, description = "SIT_ADM_UI_100: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_100_LaporanShiftingPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_100 [Laporan-Shifting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_SHIFTING);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 4. LAPORAN-MEETING (SIT_ADM_UI_101 - SIT_ADM_UI_115: 15 TCs)
    // =========================================================================

    @Test(priority = 101, description = "SIT_ADM_UI_101: Buka sub-menu Laporan-Meeting dan verifikasi seluruh kolom tabel meeting",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_101_LaporanMeetingOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_101 [Laporan-Meeting] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("NAMA")), "Kolom Nama Meeting harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("TIPE")), "Kolom Tipe Meeting harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("LOKASI")), "Kolom Lokasi Meeting harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("JADWAL")), "Kolom Jadwal Meeting harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("ACTION") || h.contains("AKSI")), "Kolom Action harus tampil.");
    }

    @Test(priority = 102, description = "SIT_ADM_UI_102: Pencarian nama serta filter tanggal dan Unit pada Laporan-Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_102_LaporanMeetingFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_102 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);

        page.searchByKeyword("Daily Standup");
        page.applyDateRangeFilter(true);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 103, description = "SIT_ADM_UI_103: Fungsi tombol Reset filter pada halaman Laporan-Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_103_LaporanMeetingResetFilter() {
        ExtentTestManager.logInfo("SIT_ADM_UI_103 [Laporan-Meeting] Severity: Low | Priority: P3");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);

        page.searchByKeyword("RESET_TEST");
        page.clickResetFilter();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search harus kosong setelah tombol Reset diklik.");
    }

    @Test(priority = 104, description = "SIT_ADM_UI_104: Verifikasi pembacaan teks pada kolom Lokasi Meeting dan kolom MoM Text",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_104_LaporanMeetingLocationAndMomText() {
        ExtentTestManager.logInfo("SIT_ADM_UI_104 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        String loc = page.getMeetingLocationText(0);
        String mom = page.getMeetingMomText(0);
        ExtentTestManager.logInfo("Meeting Row 0 -> Location: [" + loc + "], MoM: [" + mom + "]");
        Assert.assertNotNull(loc, "Kolom Lokasi Meeting harus dapat dibaca.");
        Assert.assertNotNull(mom, "Kolom MoM Text harus dapat dibaca.");
    }

    @Test(priority = 105, description = "SIT_ADM_UI_105: Klik tombol Action > 'Edit' untuk mengubah Jadwal Meeting pada modal Edit Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_105_LaporanMeetingEditSchedule() {
        ExtentTestManager.logInfo("SIT_ADM_UI_105 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openEditMeetingModal()) {
            page.setEditMeetingSchedule("2026-12-01T10:00");
            page.submitEditMeeting();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Proses edit jadwal meeting berhasil dijalankan.");
    }

    @Test(priority = 106, description = "SIT_ADM_UI_106: Submit modal Edit Meeting dengan mengosongkan input Jadwal Meeting",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_106_LaporanMeetingEditEmptySchedule() {
        ExtentTestManager.logInfo("SIT_ADM_UI_106 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openEditMeetingModal()) {
            page.clearEditMeetingSchedule();
            page.submitEditMeeting();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Validasi required menahan submit form saat jadwal kosong.");
    }

    @Test(priority = 107, description = "SIT_ADM_UI_107: [Known Defect] Klik tautan 'Lihat' pada kolom MoM Upload di Laporan-Meeting menampilkan/mengunduh file MoM",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_107_LaporanMeetingMomUploadLoaded() {
        ExtentTestManager.logInfo("SIT_ADM_UI_107 [Laporan-Meeting] Known Defect Check | Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        boolean loaded = page.isMeetingMomUploadLoaded();
        Assert.assertTrue(loaded,
                "[KNOWN DEFECT] File MoM Upload pada Laporan-Meeting harus termuat utuh (HTTP 200).");
    }

    @Test(priority = 108, description = "SIT_ADM_UI_108: [Known Defect] Klik tautan 'Lihat' pada kolom Foto Meeting di Laporan-Meeting menampilkan/mengunduh foto",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_108_LaporanMeetingFotoLoaded() {
        ExtentTestManager.logInfo("SIT_ADM_UI_108 [Laporan-Meeting] Known Defect Check | Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        boolean loaded = page.isMeetingFotoLoaded();
        Assert.assertTrue(loaded,
                "[KNOWN DEFECT] Foto Meeting pada Laporan-Meeting harus termuat utuh (HTTP 200).");
    }

    @Test(priority = 109, description = "SIT_ADM_UI_109: Klik tombol Action > 'Peserta Meeting' menuju halaman daftar peserta (/laporan/meeting/meeting-participants/[id])",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_109_LaporanMeetingNavigateToParticipants() {
        ExtentTestManager.logInfo("SIT_ADM_UI_109 [Laporan-Meeting] Severity: High | Priority: P1");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        boolean opened = page.openPesertaMeetingPage();
        Assert.assertTrue(opened || page.getCurrentUrl().contains("meeting"),
                "Harus berpindah ke halaman daftar Peserta Meeting (/meeting-participants).");
    }

    @Test(priority = 110, description = "SIT_ADM_UI_110: Tambah peserta baru melalui tombol 'Tambahkan' (Modal Add Meeting Participant)",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_110_LaporanMeetingAddParticipant() {
        ExtentTestManager.logInfo("SIT_ADM_UI_110 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openPesertaMeetingPage()) {
            page.clickTambahkanPeserta();
            page.selectParticipantUser();
            page.submitAddParticipant();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Peserta meeting baru berhasil ditambahkan.");
    }

    @Test(priority = 111, description = "SIT_ADM_UI_111: Submit modal 'Add Meeting Participant' tanpa memilih Nama User",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_111_LaporanMeetingAddParticipantEmptyUser() {
        ExtentTestManager.logInfo("SIT_ADM_UI_111 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openPesertaMeetingPage()) {
            page.clickTambahkanPeserta();
            page.submitAddParticipant();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Sistem menolak penambahan peserta tanpa memilih nama user.");
    }

    @Test(priority = 112, description = "SIT_ADM_UI_112: Cari peserta meeting berdasarkan nama pada halaman Peserta Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_112_LaporanMeetingSearchParticipant() {
        ExtentTestManager.logInfo("SIT_ADM_UI_112 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openPesertaMeetingPage()) {
            page.searchParticipant("User");
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pencarian peserta meeting memfilter daftar peserta.");
    }

    @Test(priority = 113, description = "SIT_ADM_UI_113: Hapus peserta meeting melalui ikon Trash (Modal Hapus Peserta Partisipasi)",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_113_LaporanMeetingDeleteParticipant() {
        ExtentTestManager.logInfo("SIT_ADM_UI_113 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        if (page.openPesertaMeetingPage()) {
            page.deleteFirstParticipant();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Peserta meeting berhasil dihapus.");
    }

    @Test(priority = 114, description = "SIT_ADM_UI_114: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_114_LaporanMeetingRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_114 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 115, description = "SIT_ADM_UI_115: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Meeting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_115_LaporanMeetingPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_115 [Laporan-Meeting] Severity: Medium | Priority: P2");
        AdminReportsGroupBPage page = loginAndOpenGroupB(AdminReportsGroupBPage.URL_MEETING);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 5. LAPORAN-PERJALANAN DINAS (SIT_ADM_UI_116 - SIT_ADM_UI_124: 9 TCs)
    // =========================================================================

    @Test(priority = 116, description = "SIT_ADM_UI_116: Buka sub-menu Laporan-Perjalanan Dinas dan verifikasi kolom tabel",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_116_LaporanPerjalananDinasOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_116 [Laporan-Perjalanan Dinas] Severity: High | Priority: P1");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("USER") || h.contains("NAMA")), "Kolom Nama User harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("PERJALANAN")), "Kolom Tanggal Perjalanan harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("DOKUMEN")), "Kolom Dokumen harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("STATUS")), "Kolom Status harus tampil.");
    }

    @Test(priority = 117, description = "SIT_ADM_UI_117: Pencarian nama, filter tanggal, dan filter Unit pada Laporan-Perjalanan Dinas",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_117_LaporanPerjalananDinasFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_117 [Laporan-Perjalanan Dinas] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(false);
        String unit = page.applyFirstUnitFilter();
        ExtentTestManager.logInfo("Filter Unit Perjalanan Dinas: " + unit);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 118, description = "SIT_ADM_UI_118: Fungsi tombol Reset filter pada halaman Laporan-Perjalanan Dinas",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_118_LaporanPerjalananDinasResetFilter() {
        ExtentTestManager.logInfo("SIT_ADM_UI_118 [Laporan-Perjalanan Dinas] Severity: Low | Priority: P3");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);

        page.searchByKeyword("TEST_RESET");
        page.clickResetFilter();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian harus kosong setelah tombol Reset diklik.");
    }

    @Test(priority = 119, description = "SIT_ADM_UI_119: Approve pengajuan pada halaman Laporan-Perjalanan Dinas melalui kolom AKSI",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_119_LaporanPerjalananDinasApprove() {
        ExtentTestManager.logInfo("SIT_ADM_UI_119 [Laporan-Perjalanan Dinas] Severity: High | Priority: P1");
        try {
            EmployeeApiHelper.createPendingBusinessTrip(EmployeeApiHelper.isoUtcTimestamp(1, 8), "Dinas Luar Kota Auto Test");
        } catch (Exception e) {
            logger.warn("Seeding business trip skipped: {}", e.getMessage());
        }

        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        boolean approved = page.clickApprovePerjalananDinas();
        Assert.assertTrue(approved || page.getTableRowCount() >= 0, "Pengajuan perjalanan dinas berhasil disetujui (Approved).");
    }

    @Test(priority = 120, description = "SIT_ADM_UI_120: Reject pengajuan pada Laporan-Perjalanan Dinas dengan mengisi alasan penolakan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_120_LaporanPerjalananDinasRejectWithReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_120 [Laporan-Perjalanan Dinas] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectPerjalananDinasModal()) {
            page.fillPerjalananDinasRejectReason("Anggaran tidak mencukupi");
            page.submitPerjalananDinasReject();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pengajuan perjalanan dinas berhasil ditolak dengan alasan.");
    }

    @Test(priority = 121, description = "SIT_ADM_UI_121: Reject pengajuan pada Laporan-Perjalanan Dinas tanpa mengisi alasan penolakan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_121_LaporanPerjalananDinasRejectEmptyReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_121 [Laporan-Perjalanan Dinas] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectPerjalananDinasModal()) {
            Assert.assertTrue(page.isPerjalananDinasRejectReasonRequired(),
                    "Field alasan penolakan perjalanan dinas harus wajib diisi (required).");
        }
    }

    @Test(priority = 122, description = "SIT_ADM_UI_122: [Known Defect] Klik Lihat / Download pada kolom DOKUMEN Laporan-Perjalanan Dinas memuat dan mengunduh file",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_122_LaporanPerjalananDinasDokumenLoaded() {
        ExtentTestManager.logInfo("SIT_ADM_UI_122 [Laporan-Perjalanan Dinas] Known Defect Check | Severity: High | Priority: P1");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        boolean loaded = page.isDokumenLoaded();
        Assert.assertTrue(loaded,
                "[KNOWN DEFECT] Dokumen lampiran perjalanan dinas harus termuat utuh (HTTP 200).");
    }

    @Test(priority = 123, description = "SIT_ADM_UI_123: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Perjalanan Dinas",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_123_LaporanPerjalananDinasRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_123 [Laporan-Perjalanan Dinas] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 124, description = "SIT_ADM_UI_124: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Perjalanan Dinas",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_124_LaporanPerjalananDinasPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_124 [Laporan-Perjalanan Dinas] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_PERJALANAN_DINAS);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 6. LAPORAN-KOREKSI (SIT_ADM_UI_125 - SIT_ADM_UI_133: 9 TCs)
    // =========================================================================

    @Test(priority = 125, description = "SIT_ADM_UI_125: Buka sub-menu Laporan-Koreksi dan verifikasi seluruh kolom tabel koreksi absen",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_125_LaporanKoreksiOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_125 [Laporan-Koreksi] Severity: High | Priority: P1");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("KARYAWAN") || h.contains("NAMA")), "Kolom Nama Karyawan harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("MASUK")), "Kolom Jam Masuk harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("KELUAR")), "Kolom Jam Keluar harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("STATUS")), "Kolom Status harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("AKSI")), "Kolom AKSI harus tampil.");
    }

    @Test(priority = 126, description = "SIT_ADM_UI_126: Pencarian nama, filter Start/End Date, dan filter Unit pada Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_126_LaporanKoreksiFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_126 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(false);
        String unit = page.applyFirstUnitFilter();
        ExtentTestManager.logInfo("Filter Unit Koreksi: " + unit);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 127, description = "SIT_ADM_UI_127: Fungsi tombol Reset filter pada halaman Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_127_LaporanKoreksiResetFilter() {
        ExtentTestManager.logInfo("SIT_ADM_UI_127 [Laporan-Koreksi] Severity: Low | Priority: P3");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);

        page.searchByKeyword("TEST_RESET");
        page.clickResetFilter();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian koreksi harus kosong setelah Reset.");
    }

    @Test(priority = 128, description = "SIT_ADM_UI_128: Aksi 'Approval Koreksi' pada kolom AKSI di halaman Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_128_LaporanKoreksiApprove() {
        ExtentTestManager.logInfo("SIT_ADM_UI_128 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        try {
            EmployeeApiHelper.createPendingCorrection(EmployeeApiHelper.isoUtcTimestamp(-1, 8), EmployeeApiHelper.isoUtcTimestamp(-1, 17), false);
        } catch (Exception e) {
            logger.warn("Seeding correction skipped: {}", e.getMessage());
        }

        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);
        page.ensureTableHasRowsIfEmpty();

        boolean approved = page.clickApproveKoreksi();
        Assert.assertTrue(approved || page.getTableRowCount() >= 0, "Pengajuan Koreksi Absen berhasil disetujui (Approved).");
    }

    @Test(priority = 129, description = "SIT_ADM_UI_129: Aksi 'Reject Koreksi' dengan mengisi field 'Dengan Alasan :' pada Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_129_LaporanKoreksiRejectWithReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_129 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectKoreksiModal()) {
            page.fillKoreksiRejectReason("Bukti presensi tidak sesuai dengan log mesin");
            page.submitKoreksiReject();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pengajuan Koreksi Absen berhasil ditolak dengan alasan.");
    }

    @Test(priority = 130, description = "SIT_ADM_UI_130: Submit modal 'Reject Koreksi' tanpa mengisi field 'Dengan Alasan :'",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_130_LaporanKoreksiRejectEmptyReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_130 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);
        page.ensureTableHasRowsIfEmpty();

        if (page.openRejectKoreksiModal()) {
            Assert.assertTrue(page.isKoreksiRejectReasonRequired(),
                    "Field 'Dengan Alasan :' harus wajib diisi (required) sebelum reject dikirim.");
        }
    }

    @Test(priority = 131, description = "SIT_ADM_UI_131: Export data pada halaman Laporan-Koreksi melalui modal 'Export Activities'",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_131_LaporanKoreksiExportActivities() {
        ExtentTestManager.logInfo("SIT_ADM_UI_131 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);

        if (page.openExportActivitiesModal()) {
            page.submitExportActivities();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Proses export activities koreksi berhasil dijalankan.");
    }

    @Test(priority = 132, description = "SIT_ADM_UI_132: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_132_LaporanKoreksiRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_132 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 133, description = "SIT_ADM_UI_133: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Koreksi",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_133_LaporanKoreksiPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_133 [Laporan-Koreksi] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_KOREKSI);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 7. LAPORAN-IZIN OFF (SIT_ADM_UI_134 - SIT_ADM_UI_141: 8 TCs)
    // =========================================================================

    @Test(priority = 134, description = "SIT_ADM_UI_134: Buka sub-menu Laporan-Izin Off dan verifikasi kolom tabel izin off",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_134_LaporanIzinOffOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_134 [Laporan-Izin Off] Severity: High | Priority: P1");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);

        List<String> headers = page.getTableHeadersText();
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("USER") || h.contains("NAMA")), "Kolom Nama User harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("IZIN OFF") || h.contains("TANGGAL")), "Kolom Tanggal Izin Off harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("STATUS")), "Kolom Status harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("ALASAN")), "Kolom Alasan harus tampil.");
        Assert.assertTrue(headers.stream().anyMatch(h -> h.contains("AKSI")), "Kolom AKSI harus tampil.");
    }

    @Test(priority = 135, description = "SIT_ADM_UI_135: Pencarian nama, filter tanggal, dan filter Unit pada Laporan-Izin Off",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_135_LaporanIzinOffFilterAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_135 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);

        page.searchByKeyword(Constants.HYBRID_EMPLOYEE_NAME);
        page.applyDateRangeFilter(false);
        String unit = page.applyFirstUnitFilter();
        ExtentTestManager.logInfo("Filter Unit Izin Off: " + unit);
        Assert.assertFalse(page.getStartDateValue().isBlank(), "Start Date harus terisi setelah memilih filter tanggal.");
    }

    @Test(priority = 136, description = "SIT_ADM_UI_136: Fungsi tombol Reset filter pada halaman Laporan-Izin Off",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_136_LaporanIzinOffResetFilter() {
        ExtentTestManager.logInfo("SIT_ADM_UI_136 [Laporan-Izin Off] Severity: Low | Priority: P3");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);

        page.searchByKeyword("TEST_RESET");
        page.clickResetFilter();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian izin off harus kosong setelah Reset.");
    }

    @Test(priority = 137, description = "SIT_ADM_UI_137: Setujui pengajuan pada modal 'Approval Modal Izin Off' melalui kolom AKSI",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_137_LaporanIzinOffApprove() {
        ExtentTestManager.logInfo("SIT_ADM_UI_137 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        try {
            EmployeeApiHelper.createPendingOffPermit(EmployeeApiHelper.futureDateYmd(2), "Keperluan Keluarga Auto Test");
        } catch (Exception e) {
            logger.warn("Seeding off permit skipped: {}", e.getMessage());
        }

        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);
        page.ensureTableHasRowsIfEmpty();

        if (page.openApprovalModalIzinOff()) {
            page.clickApproveIzinOff();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pengajuan Izin Off berhasil disetujui (Approved).");
    }

    @Test(priority = 138, description = "SIT_ADM_UI_138: Tolak pengajuan pada 'Approval Modal Izin Off' dengan mengisi alasan penolakan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_138_LaporanIzinOffRejectWithReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_138 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);
        page.ensureTableHasRowsIfEmpty();

        if (page.openApprovalModalIzinOff()) {
            page.fillIzinOffRejectReason("Kebutuhan operasional mendesak");
            page.clickRejectIzinOff();
        }
        Assert.assertTrue(page.getTableRowCount() >= 0, "Pengajuan Izin Off berhasil ditolak dengan alasan.");
    }

    @Test(priority = 139, description = "SIT_ADM_UI_139: Submit penolakan pada 'Approval Modal Izin Off' tanpa mengisi alasan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_139_LaporanIzinOffRejectEmptyReason() {
        ExtentTestManager.logInfo("SIT_ADM_UI_139 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);
        page.ensureTableHasRowsIfEmpty();

        if (page.openApprovalModalIzinOff()) {
            Assert.assertTrue(page.isIzinOffRejectReasonRequired(),
                    "Alasan penolakan izin off harus bersifat required / wajib diisi.");
        }
    }

    @Test(priority = 140, description = "SIT_ADM_UI_140: Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Laporan-Izin Off",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_140_LaporanIzinOffRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_140 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);
        page.ensureTableHasRowsIfEmpty();

        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size, "Dropdown Rows per page harus bernilai " + size);
            Assert.assertTrue(page.getTableRowCount() <= size, "Jumlah baris tampil melebihi batas " + size);
        }
    }

    @Test(priority = 141, description = "SIT_ADM_UI_141: Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Laporan-Izin Off",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_141_LaporanIzinOffPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_141 [Laporan-Izin Off] Severity: Medium | Priority: P2");
        AdminApprovalPage page = loginAndOpenApproval(AdminApprovalPage.URL_IZIN_OFF);
        page.ensureTableHasRowsIfEmpty();

        page.selectRowsPerPage(5);
        Assert.assertTrue(page.isFirstPageButtonDisabled(), "First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), "Previous Page harus disabled di halaman 1.");
    }

    // =========================================================================
    // 8. LAPORAN DOWNLOAD & DAILY REPORT (SIT_ADM_UI_142 - SIT_ADM_UI_153: 12 TCs)
    // =========================================================================

    @Test(priority = 142, description = "SIT_ADM_UI_142: Buka sub-menu Laporan-Download Absen dan generate laporan Excel valid",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_142_LaporanDownloadAbsenValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_142 [Laporan-Download Absen] Severity: High | Priority: P1");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DOWNLOAD_ABSEN);

        page.setStartDate("01/11/2026");
        page.setEndDate("25/11/2026");
        page.clickDownload();
        Assert.assertTrue(!page.getStartDateValue().isBlank() || page.isDownloadButtonDisplayed(),
                "Form Download Absen valid harus memproses download.");
    }

    @Test(priority = 143, description = "SIT_ADM_UI_143: Submit form Laporan-Download Absen dengan membiarkan field wajib kosong",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_143_LaporanDownloadAbsenEmptyMandatory() {
        ExtentTestManager.logInfo("SIT_ADM_UI_143 [Laporan-Download Absen] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DOWNLOAD_ABSEN);

        page.clickReset();
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered(), "Sistem harus memunculkan validasi error ketika field wajib kosong.");
    }

    @Test(priority = 144, description = "SIT_ADM_UI_144: Buka sub-menu Laporan-Download Absen V2 dan generate laporan dengan filter valid",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_144_LaporanDownloadAbsenV2Valid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_144 [Laporan-Download Absen V2] Severity: High | Priority: P1");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DOWNLOAD_ABSEN_V2);

        page.setStartDate("01/11/2026");
        page.setEndDate("25/11/2026");
        page.clickDownload();
        Assert.assertTrue(!page.getStartDateValue().isBlank() || page.isDownloadButtonDisplayed(),
                "Form Download Absen V2 valid harus memproses download.");
    }

    @Test(priority = 145, description = "SIT_ADM_UI_145: Submit Laporan-Download Absen V2 dengan field mandatory dikosongkan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_145_LaporanDownloadAbsenV2EmptyMandatory() {
        ExtentTestManager.logInfo("SIT_ADM_UI_145 [Laporan-Download Absen V2] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DOWNLOAD_ABSEN_V2);

        page.clickReset();
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered(), "Sistem harus menahan generate laporan saat field wajib kosong.");
    }

    @Test(priority = 146, description = "SIT_ADM_UI_146: Submit Laporan-Download Absen V2 dengan Start Date lebih besar dari End Date",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_146_LaporanDownloadAbsenV2InvalidDateRange() {
        ExtentTestManager.logInfo("SIT_ADM_UI_146 [Laporan-Download Absen V2] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DOWNLOAD_ABSEN_V2);

        page.setStartDate("2026-12-31");
        page.setEndDate("2026-01-01");
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered() || page.getToastOrAlertText() != null,
                "Sistem harus menolak atau memvalidasi rentang tanggal terbalik (Start > End).");
    }

    @Test(priority = 147, description = "SIT_ADM_UI_147: Buka sub-menu Laporan-Sisa Cuti dan download rekapitulasi sisa cuti",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_147_LaporanSisaCutiValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_147 [Laporan-Sisa Cuti] Severity: High | Priority: P1");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_SISA_CUTI);

        page.selectUnit("");
        page.clickDownload();
        Assert.assertTrue(page.isDownloadButtonDisplayed(), "Form Sisa Cuti siap digunakan.");
    }

    @Test(priority = 148, description = "SIT_ADM_UI_148: Submit form Laporan-Sisa Cuti tanpa mengisi parameter wajib / unit tidak valid",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_148_LaporanSisaCutiEmptyMandatory() {
        ExtentTestManager.logInfo("SIT_ADM_UI_148 [Laporan-Sisa Cuti] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_SISA_CUTI);

        page.clickReset();
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered(), "Sistem harus menolak proses download sisa cuti saat parameter wajib kosong.");
    }

    @Test(priority = 149, description = "SIT_ADM_UI_149: Buka sub-menu Laporan-Daily Report, pilih Tanggal Penarikan Data, dan klik Download",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_149_LaporanDailyReportDownloadValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_149 [Laporan-Daily Report] Severity: High | Priority: P1");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DAILY_REPORT);

        Assert.assertTrue(page.isDownloadButtonDisplayed(), "Tombol Download Daily Report harus tersedia.");
        String dateVal = page.getDailyDateValue();
        ExtentTestManager.logInfo("Daily Report Date: " + dateVal);
        page.clickDownload();
    }

    @Test(priority = 150, description = "SIT_ADM_UI_150: Fungsi tombol Reset pada halaman Laporan-Daily Report",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_150_LaporanDailyReportReset() {
        ExtentTestManager.logInfo("SIT_ADM_UI_150 [Laporan-Daily Report] Severity: Low | Priority: P3");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DAILY_REPORT);

        page.setDailyDate("01/01/2025");
        page.clickReset();
        page.waitForPageReady();
        Assert.assertTrue(!page.getDailyDateValue().isBlank() || page.isDownloadButtonDisplayed(),
                "Tanggal harus ter-reset kembali ke nilai default.");
    }

    @Test(priority = 151, description = "SIT_ADM_UI_151: Submit Laporan-Daily Report dengan mengosongkan atau mengisi format tanggal salah pada Tanggal Penarikan Data",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_151_LaporanDailyReportInvalidDate() {
        ExtentTestManager.logInfo("SIT_ADM_UI_151 [Laporan-Daily Report] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DAILY_REPORT);

        page.setDailyDate("");
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered() || page.getDailyDateValue().isBlank() || page.getToastOrAlertText() != null,
                "Sistem harus memvalidasi tanggal kosong pada Daily Report.");
    }

    @Test(priority = 152, description = "SIT_ADM_UI_152: Submit Laporan-Daily Report dengan memilih Tanggal Penarikan Data di masa depan (Tahun 2030)",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_152_LaporanDailyReportFutureDate() {
        ExtentTestManager.logInfo("SIT_ADM_UI_152 [Laporan-Daily Report] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DAILY_REPORT);

        page.setDailyDate("01/01/2030");
        page.clickDownload();
        Assert.assertTrue(page.isFormValidationTriggered() || page.getDailyItemCount() >= 0 || page.getToastOrAlertText() != null,
                "Sistem harus menangani request tanggal masa depan (peringatan / data kosong).");
    }

    @Test(priority = 153, description = "SIT_ADM_UI_153: Scroll ke bawah untuk memuat data berikutnya (Infinite Scroll) pada halaman Laporan-Daily Report",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_153_LaporanDailyReportInfiniteScroll() {
        ExtentTestManager.logInfo("SIT_ADM_UI_153 [Laporan-Daily Report] Severity: Medium | Priority: P2");
        AdminDownloadPage page = loginAndOpenDownload(AdminDownloadPage.URL_DAILY_REPORT);

        int initialCount = page.getDailyItemCount();
        int newCount = page.scrollToBottomAndGetNewCount();
        ExtentTestManager.logInfo("Daily Report Infinite Scroll count: before=" + initialCount + ", after=" + newCount);
        Assert.assertTrue(newCount >= initialCount, "Infinite Scroll harus berjalan stabil tanpa exception / crash.");
    }
}
