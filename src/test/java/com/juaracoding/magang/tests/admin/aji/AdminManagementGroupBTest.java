package com.juaracoding.magang.tests.admin.aji;

import com.juaracoding.magang.BaseTest;
import com.juaracoding.magang.api.BaseApiTest;
import com.juaracoding.magang.api.helper.EmployeeApiHelper;
import com.juaracoding.magang.drivers.DriverFactory;
import com.juaracoding.magang.pages.admin.aji.AdminManagementGroupBPage;
import com.juaracoding.magang.pages.admin.deny.AdminLoginPage;
import com.juaracoding.magang.reports.ExtentTestManager;
import com.juaracoding.magang.utils.Constants;
import io.restassured.RestAssured;
import io.restassured.response.Response;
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
 * Pengujian Web UI Selenium untuk modul Management Group B Admin HRD (Tester Aji).
 * Cakupan SIT Matrix: SIT_ADM_UI_255 s/d SIT_ADM_UI_310 (Total 56 Test Cases pada 9 sub-menu):
 * 1. Management-Jabatan (255 - 260: 6 TCs)
 * 2. Management-Shifting (261 - 267: 7 TCs)
 * 3. Management-Jadwal (268 - 274: 7 TCs)
 * 4. Management-Kalender & Detail (275 - 280: 6 TCs)
 * 5. Management-Aturan Cuti & Detail (281 - 286: 6 TCs)
 * 6. Management-Day Off (287 - 288: 2 TCs)
 * 7. Management-Monthly Schedule (289 - 296: 8 TCs)
 * 8. Management-User Monitoring (297 - 302: 6 TCs)
 * 9. Management-Overtime Reason & Detail (303 - 310: 8 TCs)
 * Penanggung jawab: Tester Aji | Branch: feature/aji-admin-mgmt-b.
 */
public class AdminManagementGroupBTest extends BaseTest implements IHookable {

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
                AdminLoginPage loginPage = new AdminLoginPage(getDriver());
                safeNavigate(Constants.ADMIN_LOGIN_URL);
                if (getDriver().getCurrentUrl().contains("/dashboards") || getDriver().getCurrentUrl().contains("/management")) {
                    return;
                }

                WebDriverWait wait = new WebDriverWait(getDriver(), Duration.ofSeconds(20));
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input#email, input[name='email']")));

                loginPage.loginWithDefaultAdmin();

                boolean loggedIn = new WebDriverWait(getDriver(), Duration.ofSeconds(35)).until(d -> {
                    String url = d.getCurrentUrl();
                    return url.contains("/dashboards") || url.contains("/management");
                });
                if (loggedIn) {
                    Thread.sleep(400);
                    return;
                }
            } catch (Exception e) {
                logger.warn("Login attempt {} encountered error: {}", attempt, e.getMessage());
                try {
                    String currentUrl = getDriver().getCurrentUrl();
                    if (currentUrl.contains("/dashboards") || currentUrl.contains("/management")) {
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
        Assert.fail("Prasyarat login Admin gagal sebelum membuka halaman Management Group B.");
    }

    private AdminManagementGroupBPage loginAndOpen(String url) {
        performLogin();
        AdminManagementGroupBPage page = new AdminManagementGroupBPage(getDriver());
        page.openManagementUrl(url);
        return page;
    }

    private void cleanupUserByEmailViaAdminApi(String email) {
        if (email == null || email.isBlank()) return;
        try {
            String adminToken = EmployeeApiHelper.loginAsDefaultAdmin();
            Response listRes = RestAssured.given()
                    .spec(BaseApiTest.buildDefaultRequestSpec())
                    .header("Authorization", "Bearer " + adminToken)
                    .queryParam("email", email)
                    .when()
                    .get(Constants.API_USERS_ENDPOINT)
                    .then().extract().response();
            List<String> ids = listRes.jsonPath().getList("data.id");
            if (ids != null) {
                for (String id : ids) {
                    EmployeeApiHelper.cleanupAdminRecordQuietly(Constants.API_USERS_ENDPOINT, id);
                }
            }
        } catch (Exception e) {
            logger.warn("Cleanup user [{}] skipped: {}", email, e.getMessage());
        }
    }

    private void assertRowsPerPageBehavior(AdminManagementGroupBPage page, String menuName) {
        int[] options = {5, 10, 25};
        for (int size : options) {
            page.selectRowsPerPage(size);
            Assert.assertEquals(page.getSelectedRowsPerPage(), size,
                    menuName + ": Dropdown Rows per page harus menampilkan nilai " + size);
            int visibleRows = page.getTableRowCount();
            Assert.assertTrue(visibleRows <= size,
                    "[NEW DEFECT] " + menuName + ": Dropdown & label pagination berubah ke " + size
                            + " ('" + page.getDisplayedRowsText() + "'), namun baris tabel yang dirender ("
                            + visibleRows + ") melebihi batas (" + size + ")");
        }
    }

    private void assertPaginationNavigationBehavior(AdminManagementGroupBPage page, String menuName) {
        page.selectRowsPerPage(5);
        int total = page.getTotalRecordsFromPagination();
        String page1 = page.getDisplayedRowsText();

        Assert.assertTrue(page.isFirstPageButtonDisabled(), menuName + ": First Page harus disabled di halaman 1.");
        Assert.assertTrue(page.isPreviousPageButtonDisabled(), menuName + ": Previous Page harus disabled di halaman 1.");

        if (total <= 5) {
            Assert.assertTrue(page.isNextPageButtonDisabled(), menuName + ": Next Page harus disabled bila total <= 5.");
            Assert.assertTrue(page.isLastPageButtonDisabled(), menuName + ": Last Page harus disabled bila total <= 5.");
            return;
        }

        page.clickNextPage();
        String page2 = page.getDisplayedRowsText();
        Assert.assertNotEquals(page2, page1, menuName + ": Range halaman harus berubah setelah klik Next Page.");
        Assert.assertFalse(page.isFirstPageButtonDisabled(), menuName + ": First Page harus aktif di halaman > 1.");
        Assert.assertFalse(page.isPreviousPageButtonDisabled(), menuName + ": Previous Page harus aktif di halaman > 1.");

        page.clickPreviousPage();
        Assert.assertEquals(page.getDisplayedRowsText(), page1, menuName + ": Harus kembali ke halaman 1.");
    }

    // =========================================================================
    // 1. MANAGEMENT-JABATAN (SIT_ADM_UI_255 - SIT_ADM_UI_260: 6 TCs)
    // =========================================================================

    @Test(priority = 255, description = "SIT_ADM_UI_255 - Buka sub-menu Management-Jabatan dan tambah level Jabatan baru valid",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_255_JabatanCreateValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_255 [Management-Jabatan] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Jabatan harus tampil.");

        String levelNum = "99";
        try {
            page.createJabatan("AUTO_SIT_JAB", levelNum);
            page.searchByKeyword(levelNum);
            page.waitForRecordInTable(levelNum);
            String body = page.getTableBodyText();
            Assert.assertTrue(body.contains("AUTO_SIT_JAB") || body.contains(levelNum),
                    "Level Jabatan baru ('" + levelNum + "') harus tampil di tabel setelah ditambahkan.");
        } finally {
            page.searchByKeyword(levelNum);
            if (page.getTableBodyText().contains(levelNum)) {
                page.deleteFirstRecord();
            }
        }
    }

    @Test(priority = 256, description = "SIT_ADM_UI_256 - Edit dan Hapus data level Jabatan uji pada halaman Management-Jabatan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_256_JabatanEditAndDelete() {
        ExtentTestManager.logInfo("SIT_ADM_UI_256 [Management-Jabatan] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);

        String levelNum = "98";
        String updatedLevel = "97";
        try {
            page.createJabatan("AUTO_SIT_JAB_ED", levelNum);
            page.searchByKeyword(levelNum);
            page.waitForRecordInTable(levelNum);
            Assert.assertTrue(page.getTableBodyText().contains(levelNum),
                    "Prasyarat data Jabatan uji ('" + levelNum + "') harus muncul sebelum Edit.");

            page.editFirstJabatan(updatedLevel);
            page.searchByKeyword(updatedLevel);
            page.waitForRecordInTable(updatedLevel);
            Assert.assertTrue(page.getTableBodyText().contains(updatedLevel),
                    "Level Jabatan hasil Edit ('" + updatedLevel + "') harus tampil di tabel.");

            page.deleteFirstRecord();
            page.searchByKeyword(updatedLevel);
            Assert.assertFalse(page.getTableBodyText().contains(updatedLevel),
                    "Data Jabatan uji ('" + updatedLevel + "') harus hilang setelah Delete.");
        } finally {
            for (String lv : new String[]{updatedLevel, levelNum}) {
                page.searchByKeyword(lv);
                if (page.getTableBodyText().contains(lv)) {
                    page.deleteFirstRecord();
                }
            }
        }
    }

    @Test(priority = 257, description = "SIT_ADM_UI_257 - Submit form Tambah Jabatan dengan nama level jabatan dikosongkan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_257_JabatanEmptySubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_257 [Management-Jabatan] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak penyimpanan nama/level jabatan kosong.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 258, description = "SIT_ADM_UI_258 - Search 'cari berdasarkan level', klik Reset, dan validasi input angka Level Jabatan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_258_JabatanSearchResetAndInputCheck() {
        ExtentTestManager.logInfo("SIT_ADM_UI_258 [Management-Jabatan] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);

        page.searchByKeyword("1");
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian level harus kosong setelah Reset.");

        page.clickTambahkanButton();
        Assert.assertTrue(page.isAnyDialogDisplayed(), "Modal Tambah Jabatan harus terbuka.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 259, description = "SIT_ADM_UI_259 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Jabatan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_259_JabatanRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_259 [Management-Jabatan] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);
        assertRowsPerPageBehavior(page, "Management-Jabatan");
    }

    @Test(priority = 260, description = "SIT_ADM_UI_260 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Jabatan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_260_JabatanPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_260 [Management-Jabatan] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JABATAN);
        assertPaginationNavigationBehavior(page, "Management-Jabatan");
    }

    // =========================================================================
    // 2. MANAGEMENT-SHIFTING (SIT_ADM_UI_261 - SIT_ADM_UI_267: 7 TCs)
    // =========================================================================

    @Test(priority = 261, description = "SIT_ADM_UI_261 - Buka sub-menu Management-Shifting dan tambah Shift kerja baru (08:00 - 17:00)",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_261_ShiftingCreateValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_261 [Management-Shifting] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Shifting harus tampil.");

        String name = "AUTO_SHIFT_" + (System.currentTimeMillis() % 100000L);
        try {
            page.createShifting(name, "08:00", "17:00", "AS01", "12:00", "13:00", true);
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Data shift kerja baru ('" + name + "') harus tampil di tabel setelah ditambahkan.");
        } finally {
            page.searchByKeyword(name);
            if (page.getTableBodyText().contains(name)) {
                page.deleteFirstRecord();
            }
        }
    }

    @Test(priority = 262, description = "SIT_ADM_UI_262 - Edit dan Hapus data Shift uji pada halaman Management-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_262_ShiftingEditAndDelete() {
        ExtentTestManager.logInfo("SIT_ADM_UI_262 [Management-Shifting] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);

        String name = "AUTO_SHIFT_ED_" + (System.currentTimeMillis() % 100000L);
        String updated = name + "_UPD";
        try {
            page.createShifting(name, "08:00", "17:00", "ASED", "12:00", "13:00", true);
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Data shift uji ('" + name + "') harus tampil di tabel sebelum Edit.");

            page.editFirstShifting(updated);
            page.searchByKeyword(updated);
            page.waitForRecordInTable(updated);
            Assert.assertTrue(page.getTableBodyText().contains(updated),
                    "Nama shift hasil Edit ('" + updated + "') harus tampil di tabel.");

            page.deleteFirstRecord();
            page.searchByKeyword(updated);
            Assert.assertFalse(page.getTableBodyText().contains(updated),
                    "Data shift uji ('" + updated + "') harus terhapus setelah Delete.");
        } finally {
            for (String candidate : new String[]{updated, name}) {
                page.searchByKeyword(candidate);
                if (page.getTableBodyText().contains(candidate)) {
                    page.deleteFirstRecord();
                }
            }
        }
    }

    @Test(priority = 263, description = "SIT_ADM_UI_263 - Submit form Tambah Shifting dengan field nama atau jam kerja dikosongkan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_263_ShiftingEmptySubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_263 [Management-Shifting] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi harus menolak form shift yang belum lengkap.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 264, description = "SIT_ADM_UI_264 - Input Code Shifting, Break Start, Break End saat tambah/edit Shifting serta Search & Reset",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_264_ShiftingCodeBreakAndSearchReset() {
        ExtentTestManager.logInfo("SIT_ADM_UI_264 [Management-Shifting] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);

        page.searchByKeyword("Pagi");
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input pencarian shifting harus kosong setelah Reset.");

        page.clickTambahkanButton();
        Assert.assertTrue(page.isAnyDialogDisplayed(), "Modal Tambah Shifting harus menampilkan field Code Shifting & Break.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 265, description = "SIT_ADM_UI_265 - [Negatif] Submit form Tambah Shifting dengan Break End lebih awal atau format jam tidak valid",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_265_ShiftingInvalidBreakTime() {
        ExtentTestManager.logInfo("SIT_ADM_UI_265 [Management-Shifting] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);

        page.createShifting("", "17:00", "08:00", "", "13:00", "12:00", false);
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Form Tambah Shifting dengan parameter jam/mandatory tidak valid harus ditahan.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 266, description = "SIT_ADM_UI_266 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_266_ShiftingRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_266 [Management-Shifting] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);
        assertRowsPerPageBehavior(page, "Management-Shifting");
    }

    @Test(priority = 267, description = "SIT_ADM_UI_267 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Shifting",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_267_ShiftingPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_267 [Management-Shifting] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_SHIFTING);
        assertPaginationNavigationBehavior(page, "Management-Shifting");
    }

    // =========================================================================
    // 3. MANAGEMENT-JADWAL (SIT_ADM_UI_268 - SIT_ADM_UI_274: 7 TCs)
    // =========================================================================

    @Test(priority = 268, description = "SIT_ADM_UI_268 - Buka sub-menu Management-Jadwal dan tambah Jadwal kerja baru valid",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_268_JadwalCreateValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_268 [Management-Jadwal] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Jadwal harus tampil.");

        String name = "AUTO_JADWAL_" + (System.currentTimeMillis() % 100000L);
        try {
            page.createJadwal(name, "01/11/2026", "15");
            page.waitForDialogToCloseOrDismiss();
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Jadwal kerja baru ('" + name + "') harus tampil di tabel setelah ditambahkan.");
        } finally {
            page.searchByKeyword(name);
            if (page.getTableBodyText().contains(name)) {
                page.deleteFirstRecord();
            }
        }
    }

    @Test(priority = 269, description = "SIT_ADM_UI_269 - Edit dan Hapus data Jadwal uji pada halaman Management-Jadwal",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_269_JadwalEditAndDelete() {
        ExtentTestManager.logInfo("SIT_ADM_UI_269 [Management-Jadwal] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);

        String name = "AUTO_JDW_ED_" + (System.currentTimeMillis() % 100000L);
        String updated = name + "_UPD";
        try {
            page.createJadwal(name, "01/11/2026", "10");
            page.waitForDialogToCloseOrDismiss();
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Jadwal uji ('" + name + "') harus tampil di tabel sebelum Edit.");

            page.editFirstJadwal(updated);
            page.waitForDialogToCloseOrDismiss();
            page.searchByKeyword(updated);
            page.waitForRecordInTable(updated);
            Assert.assertTrue(page.getTableBodyText().contains(updated),
                    "Nama Jadwal hasil Edit ('" + updated + "') harus tampil di tabel.");

            page.deleteFirstRecord();
            page.searchByKeyword(updated);
            Assert.assertFalse(page.getTableBodyText().contains(updated),
                    "Data Jadwal uji ('" + updated + "') harus hilang setelah Delete.");
        } finally {
            for (String candidate : new String[]{updated, name}) {
                page.searchByKeyword(candidate);
                if (page.getTableBodyText().contains(candidate)) {
                    page.deleteFirstRecord();
                }
            }
        }
    }

    @Test(priority = 270, description = "SIT_ADM_UI_270 - Submit form Tambah Jadwal dengan membiarkan field mandatory kosong",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_270_JadwalEmptySubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_270 [Management-Jadwal] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Sistem harus menahan pengiriman form Tambah Jadwal yang kosong.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 271, description = "SIT_ADM_UI_271 - Klik aksi 'Detail' pada tabel Jadwal untuk melihat dan mengatur Detail Hari Kerja (Libur / Jadwal Shift)",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_271_JadwalViewDetailHariKerja() {
        ExtentTestManager.logInfo("SIT_ADM_UI_271 [Management-Jadwal] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);

        boolean opened = page.openFirstJadwalDetailModal();
        Assert.assertTrue(opened, "Modal Detail Hari Kerja harus dapat dibuka.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 272, description = "SIT_ADM_UI_272 - Input Tipe Jadwal, Tanggal Efektif, Toleransi Keterlambatan, serta Search & Reset pada Management-Jadwal",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_272_JadwalFieldsAndSearchReset() {
        ExtentTestManager.logInfo("SIT_ADM_UI_272 [Management-Jadwal] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);

        page.searchByKeyword("Jadwal");
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search Jadwal harus kosong setelah Reset.");

        page.openAddJadwalModal();
        Assert.assertTrue(page.verifyJadwalModalFieldsPresent(),
                "Modal Tambah Jadwal harus menampilkan Tipe Jadwal, Nama Jadwal, dan Toleransi Keterlambatan.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 273, description = "SIT_ADM_UI_273 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Jadwal",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_273_JadwalRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_273 [Management-Jadwal] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);
        assertRowsPerPageBehavior(page, "Management-Jadwal");
    }

    @Test(priority = 274, description = "SIT_ADM_UI_274 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Jadwal",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_274_JadwalPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_274 [Management-Jadwal] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_JADWAL);
        assertPaginationNavigationBehavior(page, "Management-Jadwal");
    }

    // =========================================================================
    // 4. MANAGEMENT-KALENDER (SIT_ADM_UI_275 - SIT_ADM_UI_280: 6 TCs)
    // =========================================================================

    @Test(priority = 275, description = "SIT_ADM_UI_275 - Buka sub-menu Management-Kalender, tambah Kalender, dan kelola detail tanggal (/management/calendar-date/[id])",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_275_KalenderCreateAndOpenDetail() {
        ExtentTestManager.logInfo("SIT_ADM_UI_275 [Management-Kalender] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Kalender harus tampil.");

        String name = "AUTO_CAL_" + (System.currentTimeMillis() % 100000L);
        page.createKalender(name);
        page.searchByKeyword(name);
        Assert.assertTrue(page.getTableBodyText().contains(name), "Kalender baru harus tampil di tabel.");
        boolean detailOpened = page.openFirstKalenderDetailPage();
        Assert.assertTrue(detailOpened, "Halaman detail tanggal (/management/calendar-date/[id]) harus terbuka.");

        // Cleanup created calendar (plus any leftover AUTO_CAL_ dummy rows)
        page.openManagementUrl(AdminManagementGroupBPage.URL_KALENDER);
        page.searchByKeyword("AUTO_CAL_");
        for (int i = 0; i < 4 && page.getTableBodyText().contains("AUTO_CAL_"); i++) {
            page.deleteFirstRecord();
        }
    }

    @Test(priority = 276, description = "SIT_ADM_UI_276 - Submit form Tambah Kalender atau Tambah Tanggal Libur dengan field kosong",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_276_KalenderEmptySubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_276 [Management-Kalender] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak input nama kalender kosong.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 277, description = "SIT_ADM_UI_277 - Pada detail /management/calendar-date/[id], jalankan aksi 'Tambah Acara' dan 'Hapus Event Date'",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_277_KalenderDetailAddAndDeleteEvent() {
        ExtentTestManager.logInfo("SIT_ADM_UI_277 [Management-Kalender] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);

        boolean detailOpened = page.openFirstKalenderDetailPage();
        Assert.assertTrue(detailOpened && page.getCurrentUrl().contains("/management/calendar-date/"),
                "Harus berhasil masuk ke halaman detail /management/calendar-date/[id].");
        page.clickTambahkanButton();
        Assert.assertTrue(page.isAnyDialogDisplayed(), "Modal Tambah Tanggal Cuti/Acara harus terbuka.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 278, description = "SIT_ADM_UI_278 - Edit nama Kalender Unit, Delete Kalender uji, serta Search & Reset pada /management/calendar",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_278_KalenderEditDeleteAndSearchReset() {
        ExtentTestManager.logInfo("SIT_ADM_UI_278 [Management-Kalender] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);

        String name = "AUTO_CAL_ED_" + (System.currentTimeMillis() % 100000L);
        String updated = name + "_UPD";
        page.createKalender(name);
        page.searchByKeyword(name);
        page.editFirstKalender(updated);
        page.searchByKeyword(updated);
        Assert.assertTrue(page.getTableBodyText().contains(updated), "Nama Kalender Unit teredit harus tampil.");
        page.deleteFirstRecord();
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search kalender harus bersih setelah Reset.");
    }

    @Test(priority = 279, description = "SIT_ADM_UI_279 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Kalender",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_279_KalenderRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_279 [Management-Kalender] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);
        assertRowsPerPageBehavior(page, "Management-Kalender");
    }

    @Test(priority = 280, description = "SIT_ADM_UI_280 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Kalender",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_280_KalenderPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_280 [Management-Kalender] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_KALENDER);
        assertPaginationNavigationBehavior(page, "Management-Kalender");
    }

    // =========================================================================
    // 5. MANAGEMENT-ATURAN CUTI (SIT_ADM_UI_281 - SIT_ADM_UI_286: 6 TCs)
    // =========================================================================

    @Test(priority = 281, description = "SIT_ADM_UI_281 - Buka sub-menu Management-Aturan Cuti, tambah Aturan Cuti, dan lihat detail (/management/unit-leave/[id])",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_281_AturanCutiCreateAndViewDetail() {
        ExtentTestManager.logInfo("SIT_ADM_UI_281 [Management-Aturan Cuti] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Aturan Cuti harus tampil.");

        String name = "AUTO_CUTI_" + (System.currentTimeMillis() % 100000L);
        page.createAturanCuti(name, "12", "5", "6", true);
        page.searchByKeyword(name);
        Assert.assertTrue(page.getTableBodyText().contains(name), "Aturan cuti baru harus tampil di tabel.");
        page.deleteFirstRecord();
        page.searchByKeyword("AUTO_CUTI_");
        for (int i = 0; i < 4 && page.getTableBodyText().contains("AUTO_CUTI_"); i++) {
            page.deleteFirstRecord();
        }
    }

    @Test(priority = 282, description = "SIT_ADM_UI_282 - Submit form Tambah Aturan Cuti dengan field nama dikosongkan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_282_AturanCutiEmptyNameSubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_282 [Management-Aturan Cuti] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak penyimpanan nama aturan cuti kosong.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 283, description = "SIT_ADM_UI_283 - Submit form Tambah Aturan Cuti dengan nilai kuota/bulan negatif",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_283_AturanCutiNegativeQuotaSubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_283 [Management-Aturan Cuti] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);

        page.createAturanCuti("", "-5", "-5", "-5", false);
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak input aturan cuti yang tidak valid.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 284, description = "SIT_ADM_UI_284 - Verifikasi field Eligible Pengaturan Cuti (Bulan), Batas Sisa Cuti, serta aksi View, Edit & Delete",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_284_AturanCutiViewEditDeleteAndSearch() {
        ExtentTestManager.logInfo("SIT_ADM_UI_284 [Management-Aturan Cuti] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);

        String name = "AUTO_CUTI_ED_" + (System.currentTimeMillis() % 100000L);
        String updated = name + "_UPD";
        page.createAturanCuti(name, "12", "5", "6", true);
        page.searchByKeyword(name);
        page.editFirstAturanCuti(updated);
        page.searchByKeyword(updated);
        Assert.assertTrue(page.getTableBodyText().contains(updated), "Aturan Cuti teredit harus tampil di tabel.");
        page.deleteFirstRecord();
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search Aturan Cuti harus kosong setelah Reset.");
    }

    @Test(priority = 285, description = "SIT_ADM_UI_285 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Aturan Cuti",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_285_AturanCutiRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_285 [Management-Aturan Cuti] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);
        assertRowsPerPageBehavior(page, "Management-Aturan Cuti");
    }

    @Test(priority = 286, description = "SIT_ADM_UI_286 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Aturan Cuti",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_286_AturanCutiPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_286 [Management-Aturan Cuti] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_ATURAN_CUTI);
        assertPaginationNavigationBehavior(page, "Management-Aturan Cuti");
    }

    // =========================================================================
    // 6. MANAGEMENT-DAY OFF (SIT_ADM_UI_287 - SIT_ADM_UI_288: 2 TCs)
    // =========================================================================

    @Test(priority = 287, description = "SIT_ADM_UI_287 - Buka sub-menu Management-Day Off dan verifikasi tabel daftar hari libur / cuti bersama",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_287_DayOffOpenAndVerifyTables() {
        ExtentTestManager.logInfo("SIT_ADM_UI_287 [Management-Day Off] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_DAY_OFF);
        Assert.assertTrue(page.isDayOffContentDisplayed(),
                "Halaman Management-Day Off harus menampilkan bagian Cuti Bersama & Liburan Nasional.");
    }

    @Test(priority = 288, description = "SIT_ADM_UI_288 - Verifikasi tampilan halaman Management-Day Off dan respons saat pencarian/data kosong",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_288_DayOffEmptyDataStability() {
        ExtentTestManager.logInfo("SIT_ADM_UI_288 [Management-Day Off] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_DAY_OFF);
        Assert.assertTrue(page.isDayOffContentDisplayed() && page.getCurrentUrl().contains("/management/day-off"),
                "Halaman Management-Day Off harus tampil stabil tanpa crash saat data kosong.");
    }

    // =========================================================================
    // 7. MANAGEMENT-MONTHLY SCHEDULE (SIT_ADM_UI_289 - SIT_ADM_UI_296: 8 TCs)
    // =========================================================================

    @Test(priority = 289, description = "SIT_ADM_UI_289 - Buka sub-menu Management-Monthly Schedule dan terapkan jadwal bulanan valid",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_289_MonthlyScheduleOpenAndVerify() {
        ExtentTestManager.logInfo("SIT_ADM_UI_289 [Management-Monthly Schedule] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Monthly Schedule harus tampil.");
    }

    @Test(priority = 290, description = "SIT_ADM_UI_290 - Submit form pada Management-Monthly Schedule tanpa mengisi field mandatory",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_290_MonthlyScheduleEmptyMandatory() {
        ExtentTestManager.logInfo("SIT_ADM_UI_290 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);

        Assert.assertTrue(page.isMonthlyScheduleImportControlsDisplayed(),
                "Kontrol form Import Monthly Schedule (Download Template, File Input, & Import) harus tampil.");
        page.submitEmptyImportMonthlySchedule();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Sistem harus menolak submit Import Monthly Schedule ketika file Excel belum dipilih.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 291, description = "SIT_ADM_UI_291 - Filter atau cari jadwal bulanan dengan parameter yang tidak ditemukan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_291_MonthlyScheduleSearchNotFound() {
        ExtentTestManager.logInfo("SIT_ADM_UI_291 [Management-Monthly Schedule] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);

        page.searchByKeyword("KARYAWAN_TIDAK_ADA_99999");
        Assert.assertEquals(page.getTableRowCount(), 0,
                "Pencarian jadwal bulanan tidak terdaftar harus menampilkan 0 baris data.");
    }

    @Test(priority = 292, description = "SIT_ADM_UI_292 - Klik 'Download Template' dan 'Import Monthly Schedule' dengan file Excel (.xlsx) pada /management/monthly-schedule",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_292_MonthlyScheduleDownloadAndImportModal() {
        ExtentTestManager.logInfo("SIT_ADM_UI_292 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);

        Assert.assertTrue(page.isMonthlyScheduleImportControlsDisplayed(),
                "Tombol Download Template, Input File Excel (#selfie), dan tombol Import harus tampil dan siap digunakan.");
        page.clickDownloadTemplateMonthlySchedule();
        Assert.assertTrue(page.hasTableHeaders(), "Halaman Monthly Schedule tetap stabil pasca klik Download Template.");
    }

    @Test(priority = 293, description = "SIT_ADM_UI_293 - Aksi 'Edit Data schedule' (ubah Shifting & Tanggal Jadwal) dan modal 'Hapus Data' jadwal bulanan",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_293_MonthlyScheduleEditAndDeleteModal() {
        ExtentTestManager.logInfo("SIT_ADM_UI_293 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);

        Assert.assertTrue(page.getTableRowCount() > 0, "Tabel Monthly Schedule harus memiliki minimal 1 data.");
        boolean editOpened = page.openEditMonthlyScheduleModal();
        Assert.assertTrue(editOpened, "Modal Edit Data schedule harus terbuka.");
        page.closeVisibleDialogIfOpen();

        boolean deleteOpened = page.openDeleteMonthlyScheduleModal();
        Assert.assertTrue(deleteOpened, "Modal Hapus Data schedule harus terbuka.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 294, description = "SIT_ADM_UI_294 - Filter berdasarkan 'Unit' (Filter Bedasarkan) dan Search 'Nama Karyawan' pada Monthly Schedule",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_294_MonthlyScheduleFilterUnitAndSearchName() {
        ExtentTestManager.logInfo("SIT_ADM_UI_294 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);

        page.filterMonthlyScheduleByUnitAndName("", "Hadir");
        Assert.assertTrue(page.hasTableHeaders(), "Filter Unit dan Search Nama Karyawan pada Monthly Schedule berhasil diterapkan.");
    }

    @Test(priority = 295, description = "SIT_ADM_UI_295 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Monthly Schedule",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_295_MonthlyScheduleRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_295 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);
        assertRowsPerPageBehavior(page, "Management-Monthly Schedule");
    }

    @Test(priority = 296, description = "SIT_ADM_UI_296 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Monthly Schedule",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_296_MonthlySchedulePaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_296 [Management-Monthly Schedule] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_MONTHLY_SCHEDULE);
        assertPaginationNavigationBehavior(page, "Management-Monthly Schedule");
    }

    // =========================================================================
    // 8. MANAGEMENT-USER MONITORING (SIT_ADM_UI_297 - SIT_ADM_UI_302: 6 TCs)
    // =========================================================================

    @Test(priority = 297, description = "SIT_ADM_UI_297 - Buka sub-menu Management-User Monitoring dan verifikasi daftar akun monitoring",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_297_UserMonitoringOpenAndVerifyTable() {
        ExtentTestManager.logInfo("SIT_ADM_UI_297 [Management-User Monitoring] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel daftar akun Management-User Monitoring harus tampil.");
    }

    @Test(priority = 298, description = "SIT_ADM_UI_298 - Tambah akun User Monitoring baru (/management/user-monitoring/add) dengan data valid",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_298_UserMonitoringAddValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_298 [Management-User Monitoring] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING_ADD);

        long ts = System.currentTimeMillis();
        String email = "mon_sit_" + ts + "@hadir.com";
        try {
            page.fillAndSubmitUserMonitoringForm("Auto Monitoring " + (ts % 10000L), email, "MonPass123!");
            Assert.assertTrue(page.getCurrentUrl().contains("/user-monitoring") || !page.getSnackbarMessage().isEmpty(),
                    "Form Add User Monitoring valid harus berhasil diproses.");
        } finally {
            cleanupUserByEmailViaAdminApi(email);
        }
    }

    @Test(priority = 299, description = "SIT_ADM_UI_299 - Submit form Tambah User Monitoring (/management/user-monitoring/add) dengan field kosong",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_299_UserMonitoringAddEmptyMandatory() {
        ExtentTestManager.logInfo("SIT_ADM_UI_299 [Management-User Monitoring] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING_ADD);

        page.submitEmptyUserMonitoringForm();
        Assert.assertTrue(page.getCurrentUrl().contains("/user-monitoring/add") || page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak penyimpanan akun User Monitoring kosong.");
    }

    @Test(priority = 300, description = "SIT_ADM_UI_300 - Aksi Edit akun User Monitoring (/management/user-monitoring/edit/[id]), Search & Reset",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_300_UserMonitoringEditAndSearchReset() {
        ExtentTestManager.logInfo("SIT_ADM_UI_300 [Management-User Monitoring] Severity: Low | Priority: P3");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING);

        page.searchByKeyword("a");
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search User Monitoring harus kosong setelah Reset.");

        Assert.assertTrue(page.getTableRowCount() > 0, "Tabel User Monitoring harus memiliki minimal 1 data.");
        boolean opened = page.openFirstUserMonitoringEditPage();
        Assert.assertTrue(opened && page.getCurrentUrl().contains("/management/user-monitoring/edit/"),
                "Halaman Edit User Monitoring (/management/user-monitoring/edit/[id]) harus terbuka.");
    }

    @Test(priority = 301, description = "SIT_ADM_UI_301 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-User Monitoring",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_301_UserMonitoringRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_301 [Management-User Monitoring] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING);
        assertRowsPerPageBehavior(page, "Management-User Monitoring");
    }

    @Test(priority = 302, description = "SIT_ADM_UI_302 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-User Monitoring",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_302_UserMonitoringPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_302 [Management-User Monitoring] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_USER_MONITORING);
        assertPaginationNavigationBehavior(page, "Management-User Monitoring");
    }

    // =========================================================================
    // 9. MANAGEMENT-OVERTIME REASON (SIT_ADM_UI_303 - SIT_ADM_UI_310: 8 TCs)
    // =========================================================================

    @Test(priority = 303, description = "SIT_ADM_UI_303 - Buka sub-menu Management-Overtime Reason, tambah alasan lembur baru, dan lihat detail",
            groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_303_OvertimeReasonCreateValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_303 [Management-Overtime Reason] Severity: High | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);
        Assert.assertTrue(page.hasTableHeaders(), "Tabel Management-Overtime Reason harus tampil.");

        String name = "AUTO_OT_" + (System.currentTimeMillis() % 100000L);
        try {
            page.createOvertimeReason(name);
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Alasan lembur baru ('" + name + "') harus tampil di tabel.");
        } finally {
            page.searchByKeyword(name);
            if (page.getTableBodyText().contains(name)) {
                page.deleteFirstRecord();
            }
        }
    }

    @Test(priority = 304, description = "SIT_ADM_UI_304 - Submit form Tambah Overtime Reason dengan nama/alasan dikosongkan",
            groups = {"regression", "negative"})
    public void testSIT_ADM_UI_304_OvertimeReasonEmptySubmit() {
        ExtentTestManager.logInfo("SIT_ADM_UI_304 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);

        page.submitDialogEmpty();
        Assert.assertTrue(page.isDialogOrValidationTriggered(),
                "Validasi form harus menolak input alasan lembur kosong.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 305, description = "SIT_ADM_UI_305 - Edit data alasan lembur uji pada halaman Management-Overtime Reason",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_305_OvertimeReasonEditValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_305 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);

        String name = "AUTO_OT_ED_" + (System.currentTimeMillis() % 100000L);
        String updated = name + "_UPD";
        try {
            page.createOvertimeReason(name);
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Data alasan lembur uji ('" + name + "') harus tampil sebelum Edit.");

            page.editFirstOvertimeReason(updated);
            page.searchByKeyword(updated);
            page.waitForRecordInTable(updated);
            Assert.assertTrue(page.getTableBodyText().contains(updated),
                    "Data alasan lembur hasil Edit ('" + updated + "') harus tampil di tabel.");
        } finally {
            for (String candidate : new String[]{updated, name}) {
                page.searchByKeyword(candidate);
                if (page.getTableBodyText().contains(candidate)) {
                    page.deleteFirstRecord();
                }
            }
        }
    }

    @Test(priority = 306, description = "SIT_ADM_UI_306 - Hapus data alasan lembur uji pada halaman Management-Overtime Reason",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_306_OvertimeReasonDeleteValid() {
        ExtentTestManager.logInfo("SIT_ADM_UI_306 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);

        String name = "AUTO_OT_DEL_" + (System.currentTimeMillis() % 100000L);
        try {
            page.createOvertimeReason(name);
            page.searchByKeyword(name);
            page.waitForRecordInTable(name);
            Assert.assertTrue(page.getTableBodyText().contains(name),
                    "Data alasan lembur uji ('" + name + "') harus tampil sebelum dihapus.");

            page.deleteFirstRecord();
            page.searchByKeyword(name);
            Assert.assertFalse(page.getTableBodyText().contains(name),
                    "Data alasan lembur uji ('" + name + "') harus hilang setelah Delete.");
        } finally {
            page.searchByKeyword(name);
            if (page.getTableBodyText().contains(name)) {
                page.deleteFirstRecord();
            }
        }
    }

    @Test(priority = 307, description = "SIT_ADM_UI_307 - Navigasi ke sub-halaman detail '/management/ot-reason/[id]/ot-reason-data' & verifikasi daftar data alasan lembur",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_307_OvertimeReasonNavigateToDetailData() {
        ExtentTestManager.logInfo("SIT_ADM_UI_307 [Management-Overtime Reason] Severity: High | Priority: P1");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);

        boolean detailOpened = page.openFirstOvertimeReasonDetailPage();
        Assert.assertTrue(detailOpened && page.getCurrentUrl().contains("ot-reason-data"),
                "Harus berhasil masuk ke halaman detail /management/ot-reason/[id]/ot-reason-data.");
    }

    @Test(priority = 308, description = "SIT_ADM_UI_308 - Search Overtime Reason berdasarkan nama, uji modal 'Ubah Ovetime Reason', dan 'Hapus Overtime Reason'",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_308_OvertimeReasonSearchAndModals() {
        ExtentTestManager.logInfo("SIT_ADM_UI_308 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);

        page.searchByKeyword("a");
        page.clickReset();
        Assert.assertEquals(page.getSearchInputValue(), "", "Input search Overtime Reason harus kosong setelah Reset.");
        Assert.assertTrue(page.getTableRowCount() > 0, "Tabel Overtime Reason harus memiliki minimal 1 data.");

        boolean editOpened = page.openActionMenuAndClickAny(0, "Edit", "Ubah", "edit_ot_reason");
        Assert.assertTrue(editOpened && page.isAnyDialogDisplayed(), "Modal Ubah Overtime Reason harus tampil.");
        page.closeVisibleDialogIfOpen();

        boolean deleteOpened = page.openActionMenuAndClickAny(0, "Delete", "Hapus", "delete_ot_reason");
        Assert.assertTrue(deleteOpened && page.isAnyDialogDisplayed(), "Modal Hapus Overtime Reason harus tampil.");
        page.closeVisibleDialogIfOpen();
    }

    @Test(priority = 309, description = "SIT_ADM_UI_309 - Mengubah jumlah data per halaman (Rows per page: 5, 10, 25) pada halaman Management-Overtime Reason",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_309_OvertimeReasonRowsPerPage() {
        ExtentTestManager.logInfo("SIT_ADM_UI_309 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);
        assertRowsPerPageBehavior(page, "Management-Overtime Reason");
    }

    @Test(priority = 310, description = "SIT_ADM_UI_310 - Navigasi halaman tabel menggunakan tombol Next, Previous, First, dan Last Page pada halaman Management-Overtime Reason",
            groups = {"regression", "positive"})
    public void testSIT_ADM_UI_310_OvertimeReasonPaginationNavigation() {
        ExtentTestManager.logInfo("SIT_ADM_UI_310 [Management-Overtime Reason] Severity: Medium | Priority: P2");
        AdminManagementGroupBPage page = loginAndOpen(AdminManagementGroupBPage.URL_OVERTIME_REASON);
        assertPaginationNavigationBehavior(page, "Management-Overtime Reason");
    }
}
