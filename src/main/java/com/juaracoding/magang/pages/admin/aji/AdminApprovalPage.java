package com.juaracoding.magang.pages.admin.aji;

import com.juaracoding.magang.pages.BasePage;
import com.juaracoding.magang.utils.Constants;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Page Object Model untuk Approval & Laporan Dinas/Koreksi/Izin Off (Tester Aji):
 * 1. Laporan-Perjalanan Dinas (/laporan/perjalanan-dinas) - SIT_ADM_UI_116 s/d 124
 * 2. Laporan-Koreksi (/laporan/koreksi) - SIT_ADM_UI_125 s/d 133
 * 3. Laporan-Izin Off (/laporan/izin-off) - SIT_ADM_UI_134 s/d 141
 */
public class AdminApprovalPage extends BasePage {

    public static final String URL_PERJALANAN_DINAS = Constants.BASE_URL + "/laporan/perjalanan-dinas";
    public static final String URL_KOREKSI = Constants.BASE_URL + "/laporan/koreksi";
    public static final String URL_IZIN_OFF = Constants.BASE_URL + "/laporan/izin-off";

    // Common Search & Filters
    protected static final By SEARCH_INPUT = By.cssSelector("input#search, input[placeholder='Cari berdasarkan nama'], input[placeholder*='Cari']");
    protected static final By START_DATE_INPUT = By.cssSelector("input[placeholder='Start Date']");
    protected static final By END_DATE_INPUT = By.cssSelector("input[placeholder='End Date']");
    protected static final By CALENDAR_TOGGLE_BTNS = By.cssSelector("div.search-date-group button, input[placeholder='Start Date'] ~ div button");
    protected static final By CALENDAR_SAVE_BTN = By.xpath("//button[normalize-space()='save' or normalize-space()='Save']");
    protected static final By CALENDAR_DAYS = By.cssSelector("div.rdrCalendarWrapper button.rdrDay:not(.rdrDayPassive):not(.rdrDayDisabled)");
    protected static final By SEARCH_SUBMIT_BTN = By.xpath("//button[@type='submit' and (contains(.,'Search') or contains(.,'Cari'))]");
    protected static final By RESET_BTN = By.xpath("//button[normalize-space()='Reset']");
    protected static final By FILTER_ICON_BTN = By.xpath("//button[contains(@class,'MuiButton-containedSecondary') and .//*[local-name()='svg']] | //*[local-name()='svg' and contains(@class,'feather-filter')]/ancestor::button");
    protected static final By FILTER_MODAL_TITLE = By.xpath("//h4[contains(text(),'Filter By')] | //div[contains(@class,'MuiDialog-paper')]//*[contains(text(),'Filter By')]");
    protected static final By FILTER_UNIT_INPUT = By.cssSelector("input#job_departement, input[placeholder='Cari Departemen']");
    protected static final By FILTER_APPLY_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' and (contains(.,'Terapkan') or contains(.,'Menerapkan'))]");
    protected static final By FILTER_CANCEL_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[normalize-space()='Batal']");

    // Table & Pagination
    protected static final By TABLE_HEADERS = By.cssSelector("table thead th");
    protected static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    protected static final By PAGINATION_ROOT = By.cssSelector("div.MuiTablePagination-root");
    protected static final By ROWS_PER_PAGE_SELECT = By.cssSelector("div.MuiTablePagination-select, div.MuiTablePagination-root [aria-haspopup='listbox']");
    protected static final By DISPLAYED_ROWS_LABEL = By.cssSelector("p.MuiTablePagination-displayedRows");
    protected static final By FIRST_PAGE_BTN = By.cssSelector("button[aria-label='Go to first page']");
    protected static final By PREV_PAGE_BTN = By.cssSelector("button[aria-label='Go to previous page']");
    protected static final By NEXT_PAGE_BTN = By.cssSelector("button[aria-label='Go to next page']");
    protected static final By LAST_PAGE_BTN = By.cssSelector("button[aria-label='Go to last page']");
    protected static final By SNACKBAR_OR_ALERT = By.cssSelector("div.MuiSnackbarContent-message, div.MuiAlert-message, div.Toastify__toast-body");

    // 1. Perjalanan Dinas Locators
    protected static final By PERJALANAN_DOKUMEN_LINKS = By.xpath("//table//tbody//tr//td[5]//a | //table//tbody//tr//td[5]//button");
    protected static final By PERJALANAN_APPROVE_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'success') or contains(.,'Approve') or contains(.,'Setujui') or .//*[local-name()='svg' and contains(@data-testid,'Check')]]");
    protected static final By PERJALANAN_REJECT_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'error') or contains(.,'Reject') or contains(.,'Tolak') or .//*[local-name()='svg' and contains(@data-testid,'Close')]]");
    protected static final By PERJALANAN_REJECT_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper')]");
    protected static final By PERJALANAN_REJECT_REASON_INPUT = By.cssSelector("textarea#reason, input#reason, textarea[name='reason'], textarea, input[placeholder*='Alasan']");
    protected static final By PERJALANAN_CONFIRM_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Ya') or contains(.,'Submit') or contains(.,'Tolak') or contains(.,'Setuju')]");

    // 2. Koreksi Locators
    protected static final By KOREKSI_APPROVE_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'success') or contains(.,'Approval') or contains(.,'Setujui') or .//*[local-name()='svg' and contains(@data-testid,'Check')]]");
    protected static final By KOREKSI_REJECT_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'error') or contains(.,'Reject') or contains(.,'Tolak') or .//*[local-name()='svg' and contains(@data-testid,'Close')]]");
    protected static final By KOREKSI_REJECT_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper') and (.//*[contains(text(),'Reject Koreksi') or contains(text(),'Tolak Koreksi') or contains(text(),'Dengan Alasan') or contains(.,'Alasan') or .//textarea])]");
    protected static final By KOREKSI_REJECT_REASON_INPUT = By.cssSelector("textarea#reason, textarea[name='reason'], input#reason, textarea, div.MuiDialog-paper textarea");
    protected static final By KOREKSI_CONFIRM_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Submit') or contains(.,'Tolak') or contains(.,'Ya')]");
    protected static final By EXPORT_ACTIVITIES_BTN = By.xpath("//button[contains(.,'Export Activities') or contains(.,'Export') or contains(.,'Ekspor')]");
    protected static final By EXPORT_ACTIVITIES_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper') and .//*[contains(text(),'Export')]]");
    protected static final By EXPORT_ACTIVITIES_SUBMIT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Export') or contains(.,'Download') or contains(.,'Unduh')]");

    // 3. Izin Off Locators
    protected static final By IZIN_OFF_ACTION_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'success') or contains(@class,'error') or contains(.,'Approval') or contains(.,'Aksi') or .//*[local-name()='svg']]");
    protected static final By IZIN_OFF_APPROVAL_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper') and (.//*[contains(text(),'Approval Modal Izin Off') or contains(text(),'Izin Off') or .//button[contains(.,'Setuju') or contains(.,'Tolak')]])]");
    protected static final By IZIN_OFF_MODAL_APPROVE_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[contains(@class,'success') or contains(.,'Setujui') or contains(.,'Setuju') or contains(.,'Approve')]");
    protected static final By IZIN_OFF_MODAL_REJECT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[contains(@class,'error') or contains(.,'Tolak') or contains(.,'Reject')]");
    protected static final By IZIN_OFF_REJECT_REASON_INPUT = By.cssSelector("div.MuiDialog-paper textarea, div.MuiDialog-paper input[name='reason'], div.MuiDialog-paper textarea#reason");

    public AdminApprovalPage(WebDriver driver) {
        super(driver);
    }

    public void openReportUrl(String url) {
        logger.info("Navigating to Admin Approval URL: {}", url);
        for (int attempt = 1; attempt <= 2; attempt++) {
            safeGet(url);
            waitForPageReady();
            if (!driver.findElements(TABLE_HEADERS).isEmpty() || !driver.findElements(By.cssSelector("table")).isEmpty()) {
                return;
            }
            logger.warn("Table not rendered on attempt {} for {}, retrying...", attempt, url);
        }
    }

    public void safeGet(String url) {
        try {
            driver.get(url);
        } catch (TimeoutException e) {
            logger.warn("Page load timeout caught for [{}], stopping: {}", url, e.getMessage());
            try {
                ((JavascriptExecutor) driver).executeScript("window.stop();");
            } catch (Exception ignored) {
            }
        }
    }

    public void waitForPageReady() {
        try {
            waitForVisibility(SEARCH_INPUT);
        } catch (Exception ignored) {
        }
        try {
            wait.until(d -> !d.findElements(PAGINATION_ROOT).isEmpty()
                    || !d.findElements(TABLE_HEADERS).isEmpty()
                    || !d.findElements(By.cssSelector("table")).isEmpty());
        } catch (Exception ignored) {
        }
        sleepQuietly(500);
    }

    public List<String> getTableHeadersText() {
        waitForVisibility(TABLE_HEADERS);
        return driver.findElements(TABLE_HEADERS).stream()
                .map(el -> el.getText().trim().toUpperCase())
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean hasTableHeaderContaining(String keyword) {
        String target = keyword.toUpperCase();
        return getTableHeadersText().stream().anyMatch(h -> h.contains(target));
    }

    public int getTableRowCount() {
        sleepQuietly(300);
        List<WebElement> rows = driver.findElements(TABLE_ROWS);
        if (rows.size() == 1 && rows.get(0).getText().trim().isEmpty()) {
            return 0;
        }
        return rows.size();
    }

    public void ensureTableHasRowsIfEmpty() {
        if (getTableRowCount() == 0) {
            logger.info("Default date filter has 0 rows; applying date range filter.");
            applyDateRangeFilter(true);
        }
    }

    public String getTableBodyText() {
        List<WebElement> rows = driver.findElements(TABLE_ROWS);
        if (rows.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (WebElement row : rows) {
            sb.append(row.getText()).append("\n");
        }
        return sb.toString();
    }

    public void searchByKeyword(String keyword) {
        String beforeRows = getDisplayedRowsText();
        type(SEARCH_INPUT, keyword);
        click(SEARCH_SUBMIT_BTN);
        waitForTableChange(beforeRows);
    }

    public void applyDateRangeFilter(boolean clickSearchAfter) {
        String beforeRows = getDisplayedRowsText();
        try {
            List<WebElement> calButtons = driver.findElements(CALENDAR_TOGGLE_BTNS);
            if (!calButtons.isEmpty()) {
                click(calButtons.get(0));
            } else {
                click(START_DATE_INPUT);
            }
            waitForVisibility(CALENDAR_DAYS);
            List<WebElement> days = driver.findElements(CALENDAR_DAYS);
            if (days.size() >= 2) {
                click(days.get(0));
                click(days.get(Math.min(14, days.size() - 1)));
            } else if (!days.isEmpty()) {
                click(days.get(0));
                click(days.get(0));
            }
            List<WebElement> saveBtns = driver.findElements(CALENDAR_SAVE_BTN);
            if (!saveBtns.isEmpty()) {
                click(saveBtns.get(0));
            }
        } catch (Exception e) {
            logger.warn("Calendar popup fallback triggered: {}", e.getMessage());
            try {
                WebElement startEl = driver.findElement(START_DATE_INPUT);
                ((JavascriptExecutor) driver).executeScript(
                        "var s = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
                                "if (s && s.set) { s.set.call(arguments[0], '01/11/2026'); }" +
                                "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));", startEl);
            } catch (Exception ignored) {
            }
        }
        sleepQuietly(300);
        if (clickSearchAfter) {
            List<WebElement> searchBtns = driver.findElements(SEARCH_SUBMIT_BTN);
            if (!searchBtns.isEmpty()) {
                click(searchBtns.get(0));
                waitForTableChange(beforeRows);
            }
        }
    }

    public String getStartDateValue() {
        List<WebElement> els = driver.findElements(START_DATE_INPUT);
        return els.isEmpty() ? "" : els.get(0).getAttribute("value");
    }

    public String getEndDateValue() {
        List<WebElement> els = driver.findElements(END_DATE_INPUT);
        return els.isEmpty() ? "" : els.get(0).getAttribute("value");
    }

    public void openFilterModal() {
        click(FILTER_ICON_BTN);
        waitForVisibility(FILTER_MODAL_TITLE);
    }

    public boolean isFilterModalDisplayed() {
        return isDisplayed(FILTER_MODAL_TITLE);
    }

    public void clickFilterModalCancel() {
        click(FILTER_CANCEL_BTN);
        waitForInvisibility(FILTER_MODAL_TITLE);
    }

    public String applyFirstUnitFilter() {
        List<WebElement> filterBtns = driver.findElements(FILTER_ICON_BTN);
        if (filterBtns.isEmpty()) {
            logger.info("Filter icon button not present on this page, skipping unit filter.");
            return "";
        }
        String beforeRows = getDisplayedRowsText();
        try {
            openFilterModal();
            WebElement unitInput = waitForVisibility(FILTER_UNIT_INPUT);
            click(unitInput);
            sleepQuietly(700);
            List<WebElement> options = driver.findElements(By.cssSelector("ul[role='listbox'] li, div.MuiAutocomplete-popper li"));
            String selectedUnit = "";
            if (!options.isEmpty()) {
                selectedUnit = options.get(0).getText().trim();
                click(options.get(0));
            } else {
                unitInput.sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
                selectedUnit = unitInput.getAttribute("value");
            }
            click(FILTER_APPLY_BTN);
            waitForInvisibility(FILTER_MODAL_TITLE);
            waitForTableChange(beforeRows);
            return selectedUnit == null ? "" : selectedUnit;
        } catch (Exception e) {
            logger.warn("Unit filter modal interaction skipped: {}", e.getMessage());
            try {
                driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
            } catch (Exception ignored) {
            }
            return "";
        }
    }

    public void clickResetFilter() {
        String beforeRows = getDisplayedRowsText();
        click(RESET_BTN);
        waitForTableChange(beforeRows);
    }

    public String getSearchInputValue() {
        return getAttribute(waitForVisibility(SEARCH_INPUT), "value");
    }

    // Pagination Methods
    public void selectRowsPerPage(int size) {
        String beforeRows = getDisplayedRowsText();
        WebElement select = waitForVisibility(ROWS_PER_PAGE_SELECT);
        scrollToElement(select);
        click(select);
        By optionLocator = By.xpath("//ul[@role='listbox']//li[@data-value='" + size + "' or normalize-space()='" + size + "']");
        click(waitForVisibility(optionLocator));
        waitForTableChange(beforeRows);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(8))
                    .until(d -> d.findElements(TABLE_ROWS).size() <= size);
        } catch (Exception ignored) {
        }
    }

    public int getSelectedRowsPerPage() {
        String text = getText(ROWS_PER_PAGE_SELECT).replaceAll("[^0-9]", "");
        return text.isEmpty() ? 10 : Integer.parseInt(text);
    }

    public String getDisplayedRowsText() {
        try {
            List<WebElement> els = driver.findElements(DISPLAYED_ROWS_LABEL);
            return els.isEmpty() ? "" : els.get(0).getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    public int getTotalRecordsFromPagination() {
        String label = getDisplayedRowsText();
        int ofIdx = label.lastIndexOf("of ");
        if (ofIdx < 0) {
            return getTableRowCount();
        }
        String afterOf = label.substring(ofIdx + 3).replaceAll("[^0-9]", "");
        return afterOf.isEmpty() ? getTableRowCount() : Integer.parseInt(afterOf);
    }

    public void clickNextPage() {
        String beforeRows = getDisplayedRowsText();
        WebElement btn = waitForClickability(NEXT_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(beforeRows);
    }

    public void clickPreviousPage() {
        String beforeRows = getDisplayedRowsText();
        WebElement btn = waitForClickability(PREV_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(beforeRows);
    }

    public void clickLastPage() {
        String beforeRows = getDisplayedRowsText();
        WebElement btn = waitForClickability(LAST_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(beforeRows);
    }

    public void clickFirstPage() {
        String beforeRows = getDisplayedRowsText();
        WebElement btn = waitForClickability(FIRST_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(beforeRows);
    }

    public boolean isFirstPageButtonDisabled() {
        return !waitForVisibility(FIRST_PAGE_BTN).isEnabled();
    }

    public boolean isPreviousPageButtonDisabled() {
        return !waitForVisibility(PREV_PAGE_BTN).isEnabled();
    }

    public boolean isNextPageButtonDisabled() {
        return !waitForVisibility(NEXT_PAGE_BTN).isEnabled();
    }

    public boolean isLastPageButtonDisabled() {
        return !waitForVisibility(LAST_PAGE_BTN).isEnabled();
    }

    // ==========================================
    // 1. PERJALANAN DINAS SPECIFIC (116 - 124)
    // ==========================================

    public boolean isDokumenLoaded() {
        List<WebElement> links = driver.findElements(PERJALANAN_DOKUMEN_LINKS);
        if (links.isEmpty()) {
            return false;
        }
        String rawHref = links.get(0).getDomAttribute("href");
        String href = links.get(0).getAttribute("href");
        if (rawHref == null || rawHref.isBlank() || rawHref.equals("#")
                || rawHref.contains("undefined") || rawHref.contains("null")) {
            return false;
        }
        return isValidAttachmentUrl(href);
    }

    public boolean clickApprovePerjalananDinas() {
        List<WebElement> approveBtns = driver.findElements(PERJALANAN_APPROVE_BTN);
        if (approveBtns.isEmpty()) {
            return false;
        }
        click(approveBtns.get(0));
        sleepQuietly(800);
        List<WebElement> confirmBtns = driver.findElements(PERJALANAN_CONFIRM_BTN);
        if (!confirmBtns.isEmpty()) {
            click(confirmBtns.get(0));
            sleepQuietly(1000);
        }
        return true;
    }

    public boolean openRejectPerjalananDinasModal() {
        List<WebElement> rejectBtns = driver.findElements(PERJALANAN_REJECT_BTN);
        if (rejectBtns.isEmpty()) {
            return false;
        }
        click(rejectBtns.get(0));
        return isDisplayed(PERJALANAN_REJECT_MODAL);
    }

    public void fillPerjalananDinasRejectReason(String reason) {
        WebElement input = waitForVisibility(PERJALANAN_REJECT_REASON_INPUT);
        type(input, reason);
    }

    public void submitPerjalananDinasReject() {
        WebElement btn = waitForClickability(PERJALANAN_CONFIRM_BTN);
        click(btn);
        sleepQuietly(1000);
    }

    public boolean isPerjalananDinasRejectReasonRequired() {
        WebElement input = waitForVisibility(PERJALANAN_REJECT_REASON_INPUT);
        return Boolean.parseBoolean(input.getAttribute("required"))
                || (input.getAttribute("validationMessage") != null && !input.getAttribute("validationMessage").isEmpty());
    }

    // ==========================================
    // 2. KOREKSI SPECIFIC (125 - 133)
    // ==========================================

    public boolean clickApproveKoreksi() {
        List<WebElement> approveBtns = driver.findElements(KOREKSI_APPROVE_BTN);
        if (approveBtns.isEmpty()) {
            return false;
        }
        click(approveBtns.get(0));
        sleepQuietly(800);
        List<WebElement> confirmBtns = driver.findElements(KOREKSI_CONFIRM_BTN);
        if (!confirmBtns.isEmpty()) {
            click(confirmBtns.get(0));
            sleepQuietly(1000);
        }
        return true;
    }

    public boolean openRejectKoreksiModal() {
        List<WebElement> rejectBtns = driver.findElements(KOREKSI_REJECT_BTN);
        if (rejectBtns.isEmpty()) {
            return false;
        }
        click(rejectBtns.get(0));
        return isDisplayed(KOREKSI_REJECT_MODAL);
    }

    public void fillKoreksiRejectReason(String reason) {
        WebElement input = waitForVisibility(KOREKSI_REJECT_REASON_INPUT);
        type(input, reason);
    }

    public void submitKoreksiReject() {
        WebElement btn = waitForClickability(KOREKSI_CONFIRM_BTN);
        click(btn);
        sleepQuietly(1000);
    }

    public boolean isKoreksiRejectReasonRequired() {
        WebElement input = waitForVisibility(KOREKSI_REJECT_REASON_INPUT);
        return Boolean.parseBoolean(input.getAttribute("required"))
                || (input.getAttribute("validationMessage") != null && !input.getAttribute("validationMessage").isEmpty());
    }

    public boolean openExportActivitiesModal() {
        List<WebElement> btns = driver.findElements(EXPORT_ACTIVITIES_BTN);
        if (btns.isEmpty()) {
            return false;
        }
        click(btns.get(0));
        return isDisplayed(EXPORT_ACTIVITIES_MODAL);
    }

    public void submitExportActivities() {
        click(waitForClickability(EXPORT_ACTIVITIES_SUBMIT_BTN));
        sleepQuietly(1000);
    }

    // ==========================================
    // 3. IZIN OFF SPECIFIC (134 - 141)
    // ==========================================

    public boolean openApprovalModalIzinOff() {
        List<WebElement> actionBtns = driver.findElements(IZIN_OFF_ACTION_BTN);
        if (actionBtns.isEmpty()) {
            return false;
        }
        click(actionBtns.get(0));
        return isDisplayed(IZIN_OFF_APPROVAL_MODAL);
    }

    public boolean isApprovalModalIzinOffDisplayed() {
        return isDisplayed(IZIN_OFF_APPROVAL_MODAL);
    }

    public void clickApproveIzinOff() {
        click(waitForClickability(IZIN_OFF_MODAL_APPROVE_BTN));
        sleepQuietly(1000);
    }

    public void fillIzinOffRejectReason(String reason) {
        WebElement input = waitForVisibility(IZIN_OFF_REJECT_REASON_INPUT);
        type(input, reason);
    }

    public void clickRejectIzinOff() {
        click(waitForClickability(IZIN_OFF_MODAL_REJECT_BTN));
        sleepQuietly(1000);
    }

    public boolean isIzinOffRejectReasonRequired() {
        WebElement input = waitForVisibility(IZIN_OFF_REJECT_REASON_INPUT);
        return Boolean.parseBoolean(input.getAttribute("required"))
                || (input.getAttribute("validationMessage") != null && !input.getAttribute("validationMessage").isEmpty());
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    public boolean isValidAttachmentUrl(String url) {
        if (url == null || url.isBlank() || url.endsWith("/laporan/perjalanan-dinas")) {
            return false;
        }
        try {
            Response res = RestAssured.given()
                    .relaxedHTTPSValidation()
                    .when()
                    .get(url)
                    .then()
                    .extract()
                    .response();
            String contentType = res.getContentType();
            return res.getStatusCode() == 200
                    && contentType != null
                    && !contentType.toLowerCase().contains("text/html");
        } catch (Exception e) {
            return false;
        }
    }

    public String getToastOrAlertText() {
        try {
            WebElement el = waitForVisibility(SNACKBAR_OR_ALERT);
            return el.getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    protected void waitForTableChange(String previousDisplayedRows) {
        sleepQuietly(400);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(2))
                    .until(d -> !getDisplayedRowsText().equals(previousDisplayedRows));
        } catch (Exception ignored) {
        }
        sleepQuietly(200);
    }

    protected void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
