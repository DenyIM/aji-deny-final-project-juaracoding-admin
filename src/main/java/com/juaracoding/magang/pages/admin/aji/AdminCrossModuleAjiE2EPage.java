package com.juaracoding.magang.pages.admin.aji;

import com.juaracoding.magang.pages.BasePage;
import com.juaracoding.magang.utils.Constants;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Page Object Model mandiri khusus modul Integrasi Lintas Modul E2E — Tester Aji
 * (SIT_ADM_UI_316 s/d SIT_ADM_UI_320 — 5 Test Cases Hybrid API + UI):
 * - SIT_ADM_UI_316: Dashboard-Dashboard (/dashboards/dashboard) & Laporan-Semua (/laporan/all)
 * - SIT_ADM_UI_317: Dashboard-Pending (/dashboards/pending), Laporan-Lembur (/laporan/overtime),
 *                   & Laporan-Validasi Lembur (/laporan/validation-overtime)
 * - SIT_ADM_UI_318: Laporan-Koreksi (/laporan/koreksi) -> Approval Koreksi & sinkronisasi backend
 * - SIT_ADM_UI_319: Laporan-Izin Off (/laporan/izin-off) -> Reject Izin Off dengan alasan & sinkronisasi backend
 * - SIT_ADM_UI_320: Laporan-Perjalanan Dinas (/laporan/perjalanan-dinas) -> Approve & sinkronisasi backend
 *
 * Kelas ini dirancang 100% mandiri (tidak meng-import AdminReportsGroupBPage,
 * AdminApprovalPage, atau AdminManagementGroupBPage) agar bebas konflik antar-branch.
 */
public class AdminCrossModuleAjiE2EPage extends BasePage {

    public static final String URL_DASHBOARD = Constants.ADMIN_DASHBOARD_URL;
    public static final String URL_PENDING = Constants.ADMIN_PENDING_URL;
    public static final String URL_LAPORAN_SEMUA = Constants.BASE_URL + "/laporan/all";
    public static final String URL_LAPORAN_LEMBUR = Constants.BASE_URL + "/laporan/overtime";
    public static final String URL_VALIDASI_LEMBUR = Constants.BASE_URL + "/laporan/validation-overtime";
    public static final String URL_LAPORAN_KOREKSI = Constants.BASE_URL + "/laporan/koreksi";
    public static final String URL_LAPORAN_IZIN_OFF = Constants.BASE_URL + "/laporan/izin-off";
    public static final String URL_LAPORAN_PERJALANAN_DINAS = Constants.BASE_URL + "/laporan/perjalanan-dinas";

    // Common Filter, Search & Table Locators
    private static final By SEARCH_INPUT = By.cssSelector(
            "input#search, input[name='search'], input[placeholder='Cari berdasarkan nama'], input[placeholder*='Cari']");
    private static final By START_DATE_INPUT = By.cssSelector("input[placeholder='Start Date']");
    private static final By END_DATE_INPUT = By.cssSelector("input[placeholder='End Date']");
    private static final By CALENDAR_TOGGLE_BTNS = By.cssSelector(
            "div.search-date-group button, input[placeholder='Start Date'] ~ div button");
    private static final By CALENDAR_SAVE_BTN = By.xpath("//button[normalize-space()='save' or normalize-space()='Save']");
    private static final By CALENDAR_DAYS = By.cssSelector(
            "div.rdrCalendarWrapper button.rdrDay:not(.rdrDayPassive):not(.rdrDayDisabled)");
    private static final By SEARCH_SUBMIT_BTN = By.xpath(
            "//button[@type='submit' and (contains(.,'Search') or contains(.,'Cari'))]");
    private static final By RESET_BTN = By.xpath("//button[normalize-space()='Reset']");

    private static final By TABLE_HEADERS = By.cssSelector("table thead th");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By DATA_TABLE_ROWS = By.xpath("//table//tbody//tr[not(td[@colspan])]");
    private static final By PAGINATION_ROOT = By.cssSelector("div.MuiTablePagination-root");
    private static final By DISPLAYED_ROWS_LABEL = By.cssSelector("p.MuiTablePagination-displayedRows");

    // Action Menu, Dialog & Snackbar Locators
    private static final By VISIBLE_MENU_ITEMS = By.cssSelector(
            "ul[role='menu']:not([aria-hidden='true']) li[role='menuitem'], " +
            "div.MuiPopover-root:not([aria-hidden='true']) li");
    private static final By DIALOG_PAPER = By.cssSelector("div.MuiDialog-paper, div[role='dialog']");
    private static final By DIALOG_SUBMIT_BTN = By.xpath(
            "//div[contains(@class,'MuiDialog-paper') or @role='dialog']//button[" +
            "@type='submit' or contains(normalize-space(),'Setujui') or contains(normalize-space(),'Setuju') " +
            "or contains(normalize-space(),'Approve') or contains(normalize-space(),'Tolak') " +
            "or contains(normalize-space(),'Reject') or normalize-space()='Ya' or normalize-space()='Simpan']");
    private static final By DIALOG_REASON_INPUT = By.cssSelector(
            "div[role='dialog'] input[name='reject_reason'], div[role='dialog'] textarea[name='reject_reason'], " +
            "div[role='dialog'] input#reject_reason, div[role='dialog'] textarea#reject_reason, " +
            "div[role='dialog'] input[name='rejectReason'], div[role='dialog'] textarea[name='rejectReason'], " +
            "div[role='dialog'] input#rejectReason, div[role='dialog'] textarea#reason, " +
            "div[role='dialog'] input#reason, div[role='dialog'] textarea, div[role='dialog'] input[type='text']");
    private static final By SNACKBAR_OR_ALERT = By.cssSelector(
            "div.MuiSnackbarContent-message, div.MuiAlert-message, div.Toastify__toast-body, div[role='alert']");

    public AdminCrossModuleAjiE2EPage(WebDriver driver) {
        super(driver);
    }

    // ==========================================
    // NAVIGATION & SYNCHRONIZATION HELPERS
    // ==========================================

    public void openAdminUrl(String url) {
        logger.info("E2E Aji navigating to Admin URL: {}", url);
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                driver.get(url);
            } catch (TimeoutException e) {
                logger.warn("Page load timeout for [{}] (attempt {}), executing window.stop()", url, attempt);
                try {
                    ((JavascriptExecutor) driver).executeScript("window.stop();");
                } catch (Exception ignored) {
                }
            }
            waitForPageReady();
            if (!driver.findElements(TABLE_HEADERS).isEmpty()
                    || !driver.findElements(By.cssSelector("table")).isEmpty()) {
                return;
            }
        }
    }

    public void waitForPageReady() {
        try {
            wait.until(d -> ((JavascriptExecutor) d).executeScript("return document.readyState").equals("complete"));
        } catch (Exception ignored) {
        }
        try {
            new WebDriverWait(driver, Duration.ofSeconds(18)).until(d ->
                    !d.findElements(TABLE_HEADERS).isEmpty()
                    || !d.findElements(PAGINATION_ROOT).isEmpty()
                    || !d.findElements(By.cssSelector("table")).isEmpty());
        } catch (Exception ignored) {
        }
        waitForNextJsRouteComplete();
    }

    public void waitForNextJsRouteComplete() {
        sleepQuietly(350);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(15))
                    .until(d -> d.findElements(By.cssSelector("#nprogress")).isEmpty());
        } catch (Exception ignored) {
        }
        sleepQuietly(350);
    }

    public List<String> getTableHeadersText() {
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(TABLE_HEADERS)) {
            String t = th.getText().trim().toUpperCase();
            if (!t.isEmpty()) {
                headers.add(t);
            }
        }
        return headers;
    }

    public boolean hasTableHeaderContaining(String keyword) {
        String upper = keyword.toUpperCase();
        return getTableHeadersText().stream().anyMatch(h -> h.contains(upper));
    }

    public int getTableRowCount() {
        sleepQuietly(250);
        List<WebElement> rows = driver.findElements(DATA_TABLE_ROWS);
        if (rows.isEmpty()) {
            return 0;
        }
        if (rows.size() == 1) {
            String txt = rows.get(0).getText().trim().toLowerCase();
            if (txt.isEmpty() || txt.contains("tidak ada data") || txt.contains("no data")) {
                return 0;
            }
        }
        return rows.size();
    }

    public String getTableBodyText() {
        StringBuilder sb = new StringBuilder();
        for (WebElement row : driver.findElements(TABLE_ROWS)) {
            sb.append(row.getText()).append("\n");
        }
        return sb.toString();
    }

    public String getDisplayedRowsText() {
        List<WebElement> els = driver.findElements(DISPLAYED_ROWS_LABEL);
        return els.isEmpty() ? "" : els.get(0).getText().trim();
    }

    public void searchByKeyword(String keyword) {
        waitForNextJsRouteComplete();
        String before = getDisplayedRowsText();
        List<WebElement> inputs = driver.findElements(SEARCH_INPUT);
        if (inputs.isEmpty()) {
            return;
        }
        WebElement input = inputs.get(0);
        typeSafely(input, keyword);
        List<WebElement> btns = driver.findElements(SEARCH_SUBMIT_BTN);
        if (!btns.isEmpty() && btns.get(0).isDisplayed()) {
            click(btns.get(0));
        } else {
            input.sendKeys(Keys.ENTER);
        }
        waitForNextJsRouteComplete();
        waitForTableChange(before);
    }

    public void clickResetFilter() {
        waitForNextJsRouteComplete();
        String before = getDisplayedRowsText();
        List<WebElement> btns = driver.findElements(RESET_BTN);
        if (!btns.isEmpty() && btns.get(0).isDisplayed()) {
            click(btns.get(0));
            waitForNextJsRouteComplete();
            waitForTableChange(before);
        }
    }

    public void applyCurrentMonthDateRangeFilter(boolean clickSearchAfter) {
        String before = getDisplayedRowsText();
        try {
            List<WebElement> calButtons = driver.findElements(CALENDAR_TOGGLE_BTNS);
            if (!calButtons.isEmpty()) {
                click(calButtons.get(0));
            } else if (!driver.findElements(START_DATE_INPUT).isEmpty()) {
                click(driver.findElements(START_DATE_INPUT).get(0));
            }
            waitForVisibility(CALENDAR_DAYS);
            List<WebElement> days = driver.findElements(CALENDAR_DAYS);
            if (!days.isEmpty()) {
                click(days.get(0));
                click(days.get(days.size() - 1));
            }
            List<WebElement> saveBtns = driver.findElements(CALENDAR_SAVE_BTN);
            if (!saveBtns.isEmpty()) {
                click(saveBtns.get(0));
            }
        } catch (Exception e) {
            logger.warn("Date range picker interaction fallback: {}", e.getMessage());
        }
        sleepQuietly(300);
        if (clickSearchAfter) {
            List<WebElement> searchBtns = driver.findElements(SEARCH_SUBMIT_BTN);
            if (!searchBtns.isEmpty()) {
                click(searchBtns.get(0));
                waitForNextJsRouteComplete();
                waitForTableChange(before);
            }
        }
    }

    /**
     * Mencari baris pada tabel berdasarkan nama karyawan atau kata kunci catatan unik.
     * Jika belum tampil pada filter tanggal default, menerapkan Reset / rentang tanggal bulan berjalan.
     */
    public boolean findRecordInReportTable(String employeeName, String expectedKeyword) {
        if (employeeName != null && !employeeName.isBlank()) {
            searchByKeyword(employeeName);
        }
        String body = getTableBodyText();
        if (matchesExpected(body, employeeName, expectedKeyword)) {
            return true;
        }
        applyCurrentMonthDateRangeFilter(true);
        body = getTableBodyText();
        if (matchesExpected(body, employeeName, expectedKeyword)) {
            return true;
        }
        clickResetFilter();
        if (employeeName != null && !employeeName.isBlank()) {
            searchByKeyword(employeeName);
        }
        body = getTableBodyText();
        return matchesExpected(body, employeeName, expectedKeyword);
    }

    private boolean matchesExpected(String tableBody, String employeeName, String expectedKeyword) {
        if (tableBody == null || tableBody.isBlank()) {
            return false;
        }
        String lowBody = tableBody.toLowerCase();
        boolean nameOk = (employeeName == null || employeeName.isBlank())
                || lowBody.contains(employeeName.toLowerCase());
        boolean kwOk = (expectedKeyword == null || expectedKeyword.isBlank())
                || lowBody.contains(expectedKeyword.toLowerCase());
        return nameOk && kwOk;
    }

    // ==========================================
    // DASHBOARD-PENDING QUEUE HELPERS (SIT_ADM_UI_317)
    // ==========================================

    public String getPendingValidatorTablesText() {
        StringBuilder sb = new StringBuilder();
        for (WebElement row : driver.findElements(TABLE_ROWS)) {
            sb.append(row.getText()).append("\n");
        }
        return sb.toString();
    }

    // ==========================================
    // APPROVAL & REJECTION WORKFLOWS (318, 319, 320)
    // ==========================================

    /**
     * Menemukan indeks baris (0-based) yang memuat identifier (misal notes/reason/nama karyawan)
     * dan masih memiliki tombol aksi pada kolom terakhir.
     */
    public int findActionableRowIndex(String identifier) {
        List<WebElement> rows = driver.findElements(TABLE_ROWS);
        for (int i = 0; i < rows.size(); i++) {
            WebElement row = rows.get(i);
            String rowText = row.getText();
            boolean hasButton = !row.findElements(By.xpath(".//td[last()]//button | .//button")).isEmpty();
            if (hasButton && (identifier == null || identifier.isBlank()
                    || rowText.toLowerCase().contains(identifier.toLowerCase()))) {
                return i;
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            if (!rows.get(i).findElements(By.xpath(".//td[last()]//button | .//button")).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Membuka menu aksi / klik tombol aksi pada baris ke-rowIndex dan memilih opsi Approve/Setujui
     * atau Reject/Tolak.
     */
    public boolean triggerRowAction(int rowIndex, boolean isApprove) {
        dismissAnyLingeringBackdrop();
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                List<WebElement> rows = driver.findElements(TABLE_ROWS);
                if (rowIndex < 0 || rowIndex >= rows.size()) {
                    return false;
                }
                WebElement row = rows.get(rowIndex);
                List<WebElement> btns = row.findElements(By.xpath(".//td[last()]//button"));
                if (btns.isEmpty()) {
                    btns = row.findElements(By.tagName("button"));
                }
                if (btns.isEmpty()) {
                    return false;
                }

                // Jika baris memiliki >=2 tombol langsung (Approve & Reject terpisah)
                if (btns.size() >= 2) {
                    WebElement directBtn = isApprove ? btns.get(0) : btns.get(1);
                    scrollToElement(directBtn);
                    click(directBtn);
                    sleepQuietly(500);
                    if (isAnyDialogDisplayed()) {
                        return true;
                    }
                }

                // Jika baris menggunakan 1 tombol 3-dots menu (seperti Laporan-Koreksi, Izin Off, Perjalanan Dinas)
                WebElement menuTrigger = btns.get(btns.size() - 1);
                scrollToElement(menuTrigger);
                click(menuTrigger);
                sleepQuietly(500);

                // Jika langsung membuka dialog (tanpa popover menu)
                if (isAnyDialogDisplayed()) {
                    return true;
                }

                // Pilih item dari popover menu (<ul role="menu">):
                // Catatan live chunk: baik /laporan/koreksi maupun /laporan/izin-off memakai label
                // "Approval Koreksi" (type="approve") dan "Reject Koreksi" (type="reject").
                String[] keywords = isApprove
                        ? new String[]{"approval", "approve", "setuju"}
                        : new String[]{"reject", "tolak"};
                List<WebElement> items = driver.findElements(VISIBLE_MENU_ITEMS);
                for (String kw : keywords) {
                    for (WebElement li : items) {
                        if (li.isDisplayed() && li.getText().trim().toLowerCase().contains(kw)) {
                            click(li);
                            sleepQuietly(500);
                            return true;
                        }
                    }
                }
            } catch (StaleElementReferenceException e) {
                sleepQuietly(400);
            }
        }
        return isAnyDialogDisplayed();
    }

    /**
     * Menjalankan alur Approve pada baris pengajuan (SIT_ADM_UI_318 Koreksi & SIT_ADM_UI_320 Perjalanan Dinas).
     */
    public boolean approveRowByIdentifier(String identifier) {
        int idx = findActionableRowIndex(identifier);
        if (idx < 0) {
            return false;
        }
        if (!triggerRowAction(idx, true)) {
            return false;
        }
        sleepQuietly(400);
        if (isAnyDialogDisplayed()) {
            // Jika di dalam dialog ada tombol spesifik "Setujui" / "Ya" / type="submit"
            List<WebElement> confirmBtns = driver.findElements(By.xpath(
                    "//div[contains(@class,'MuiDialog-paper') or @role='dialog']//button[" +
                    "contains(normalize-space(),'Setujui') or contains(normalize-space(),'Setuju') " +
                    "or contains(normalize-space(),'Approve') or normalize-space()='Ya' or @type='submit']"));
            for (WebElement btn : confirmBtns) {
                if (btn.isDisplayed()) {
                    click(btn);
                    break;
                }
            }
        }
        waitForDialogToCloseAndRouteComplete();
        return true;
    }

    /**
     * Menjalankan alur Reject dengan alasan pada baris pengajuan (SIT_ADM_UI_319 Izin Off / Koreksi / Dinas).
     */
    public boolean rejectRowWithReasonByIdentifier(String identifier, String rejectReason) {
        int idx = findActionableRowIndex(identifier);
        if (idx < 0) {
            return false;
        }
        if (!triggerRowAction(idx, false)) {
            return false;
        }
        sleepQuietly(400);
        if (isAnyDialogDisplayed()) {
            List<WebElement> reasonInputs = driver.findElements(DIALOG_REASON_INPUT);
            for (WebElement in : reasonInputs) {
                if (in.isDisplayed()) {
                    typeSafely(in, rejectReason);
                    break;
                }
            }
            List<WebElement> rejectBtns = driver.findElements(By.xpath(
                    "//div[contains(@class,'MuiDialog-paper') or @role='dialog']//button[" +
                    "contains(normalize-space(),'Tolak') or contains(normalize-space(),'Reject') " +
                    "or @type='submit']"));
            for (WebElement btn : rejectBtns) {
                if (btn.isDisplayed()) {
                    click(btn);
                    break;
                }
            }
        }
        waitForDialogToCloseAndRouteComplete();
        return true;
    }

    /**
     * Memastikan user memiliki Jadwal Kerja (user_schedule) melalui halaman Edit User Admin
     * (/management/user-v2/edit/{userId}) apabila user_schedule di database masih kosong.
     */
    public void assignWorkScheduleViaEditUserPage(String userId, String scheduleHint) {
        String editUrl = Constants.BASE_URL + "/management/user-v2/edit/" + userId;
        logger.info("Assigning work schedule [{}] via Admin Edit User UI: {}", scheduleHint, editUrl);
        try {
            driver.get(editUrl);
        } catch (TimeoutException e) {
            try {
                ((JavascriptExecutor) driver).executeScript("window.stop();");
            } catch (Exception ignored) {
            }
        }
        waitForNextJsRouteComplete();
        try {
            WebElement jadwalInput = new WebDriverWait(driver, Duration.ofSeconds(12))
                    .until(d -> {
                        List<WebElement> els = d.findElements(By.cssSelector("input#jadwal-kerja"));
                        return (!els.isEmpty() && els.get(0).isDisplayed()) ? els.get(0) : null;
                    });
            scrollToElement(jadwalInput);
            click(jadwalInput);
            sleepQuietly(400);
            if (scheduleHint != null && !scheduleHint.isBlank()) {
                typeSafely(jadwalInput, scheduleHint);
                sleepQuietly(700);
            } else {
                jadwalInput.sendKeys(Keys.ARROW_DOWN);
                sleepQuietly(500);
            }
            List<WebElement> opts = driver.findElements(By.cssSelector(
                    "ul[role='listbox'] li:not([aria-disabled='true']), div.MuiAutocomplete-popper li"));
            for (WebElement opt : opts) {
                String t = opt.getText().trim().toLowerCase();
                if (!t.isEmpty() && !t.contains("loading") && !t.contains("no options")) {
                    click(opt);
                    sleepQuietly(300);
                    break;
                }
            }
            List<WebElement> submitBtns = driver.findElements(By.cssSelector("button#submit, button[type='submit']"));
            if (!submitBtns.isEmpty()) {
                scrollToElement(submitBtns.get(0));
                click(submitBtns.get(0));
                sleepQuietly(1500);
                waitForNextJsRouteComplete();
            }
        } catch (Exception e) {
            logger.warn("assignWorkScheduleViaEditUserPage warning: {}", e.getMessage());
        }
    }

    public boolean isAnyDialogDisplayed() {
        for (WebElement el : driver.findElements(DIALOG_PAPER)) {
            try {
                if (el.isDisplayed()) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public void waitForDialogToCloseAndRouteComplete() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> !isAnyDialogDisplayed());
        } catch (Exception ignored) {
        }
        waitForNextJsRouteComplete();
    }

    public String getSnackbarOrAlertText() {
        for (WebElement el : driver.findElements(SNACKBAR_OR_ALERT)) {
            try {
                String t = el.getText().trim();
                if (!t.isEmpty()) {
                    return t;
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    public void dismissAnyLingeringBackdrop() {
        try {
            List<WebElement> backdrops = driver.findElements(
                    By.cssSelector("div.MuiBackdrop-root, div.MuiPopover-root:not([aria-hidden='true'])"));
            for (WebElement bd : backdrops) {
                if (bd.isDisplayed()) {
                    driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
                    sleepQuietly(300);
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }

    protected void typeSafely(WebElement element, String text) {
        try {
            scrollToElement(element);
            element.click();
            element.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            if (text != null && !text.isEmpty()) {
                element.sendKeys(text);
            }
        } catch (Exception e) {
            String val = text == null ? "" : text;
            ((JavascriptExecutor) driver).executeScript(
                    "var s = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
                    "if (s && s.set) { s.set.call(arguments[0], arguments[1]); } else { arguments[0].value = arguments[1]; }" +
                    "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                    "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                    element, val);
        }
    }

    protected void waitForTableChange(String previousDisplayedRows) {
        sleepQuietly(400);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> {
                        if (!d.findElements(By.cssSelector("#nprogress")).isEmpty()) {
                            return false;
                        }
                        String now = getDisplayedRowsText();
                        return !now.isEmpty() && !now.equals(previousDisplayedRows);
                    });
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
    }

    protected void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
