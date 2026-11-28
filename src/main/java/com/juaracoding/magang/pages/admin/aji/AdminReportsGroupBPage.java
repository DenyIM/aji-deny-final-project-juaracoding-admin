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
 * Page Object Model untuk Laporan Group B (Tester Aji):
 * 1. Laporan-Lembur (/laporan/overtime) - SIT_ADM_UI_080 s/d 088
 * 2. Laporan-Validasi Lembur (/laporan/validation-overtime) - SIT_ADM_UI_089 s/d 093
 * 3. Laporan-Shifting (/laporan/shifting) - SIT_ADM_UI_094 s/d 100
 * 4. Laporan-Meeting (/laporan/meeting) & Peserta Meeting (/laporan/meeting/meeting-participants/[id]) - SIT_ADM_UI_101 s/d 115
 */
public class AdminReportsGroupBPage extends BasePage {

    public static final String URL_LEMBUR = Constants.BASE_URL + "/laporan/overtime";
    public static final String URL_VALIDASI_LEMBUR = Constants.BASE_URL + "/laporan/validation-overtime";
    public static final String URL_SHIFTING = Constants.BASE_URL + "/laporan/shifting";
    public static final String URL_MEETING = Constants.BASE_URL + "/laporan/meeting";
    public static final String URL_MEETING_PARTICIPANTS = Constants.BASE_URL + "/laporan/meeting/meeting-participants";

    // Common search & filter locators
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

    // Lembur Specific
    protected static final By EXPORT_LEMBUR_BTN = By.xpath("//button[contains(.,'Export') or contains(.,'Ekspor')]");
    protected static final By EDIT_ATASAN_BTN = By.xpath("//table//tbody//tr//td[last()]//button | //table//tbody//tr//button[contains(.,'Edit') or .//*[local-name()='svg']]");
    protected static final By EDIT_ATASAN_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper') and (.//*[contains(text(),'Ubah atasan') or contains(text(),'Edit') or contains(text(),'Ubah Atasan')])]");
    protected static final By EDIT_ATASAN_SUBMIT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[contains(.,'Ubah Data') or (contains(.,'Ubah') and @type='submit')]");
    protected static final By EDIT_ATASAN_CANCEL_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[contains(.,'Cancel') or contains(.,'Batal')]");
    protected static final By OT_ATTACHMENT_LINKS = By.xpath("//table//tbody//tr//td[14]//a | //table//tbody//tr//a[contains(@href,'uploads')]");

    // Shifting Specific
    protected static final By SHIFTING_APPROVE_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'success') or contains(.,'Setujui') or contains(.,'Approve') or .//*[local-name()='svg' and contains(@data-testid,'Check')]]");
    protected static final By SHIFTING_REJECT_BTN = By.xpath("//table//tbody//tr//button[contains(@class,'error') or contains(.,'Tolak') or contains(.,'Reject') or .//*[local-name()='svg' and contains(@data-testid,'Close')]]");
    protected static final By SHIFTING_REJECT_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper')]");
    protected static final By SHIFTING_REJECT_REASON_INPUT = By.cssSelector("textarea#reason, input#reason, textarea[name='reason'], textarea, input[placeholder*='Alasan']");
    protected static final By SHIFTING_CONFIRM_SUBMIT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Ya') or contains(.,'Submit') or contains(.,'Tolak') or contains(.,'Setuju')]");

    // Meeting Specific
    protected static final By MEETING_ACTION_MENU_BTN = By.xpath("//table//tbody//tr//button[.//*[local-name()='svg']] | //table//tbody//tr//button[contains(.,'Action') or contains(.,'Aksi')]");
    protected static final By ACTION_EDIT_MEETING_ITEM = By.xpath("//li[contains(.,'Edit') or contains(.,'Ubah')] | //button[contains(.,'Edit')]");
    protected static final By ACTION_PESERTA_MEETING_ITEM = By.xpath("//li[contains(.,'Peserta Meeting') or contains(.,'Peserta')] | //a[contains(@href,'meeting-participants')]");
    protected static final By EDIT_MEETING_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper') and .//*[contains(text(),'Edit Meeting')]]");
    protected static final By EDIT_MEETING_SCHEDULE_INPUT = By.cssSelector("input[type='datetime-local'], input#schedule_date, input[name='schedule_date']");
    protected static final By EDIT_MEETING_SUBMIT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Simpan') or contains(.,'Ubah') or contains(.,'Edit')]");
    protected static final By MOM_UPLOAD_LINKS = By.xpath("//table//tbody//tr//td[7]//a");
    protected static final By FOTO_MEETING_LINKS = By.xpath("//table//tbody//tr//td[8]//a");

    // Peserta Meeting Specific (/laporan/meeting/meeting-participants/[id])
    protected static final By TAMBAHKAN_PESERTA_BTN = By.xpath("//button[contains(.,'Tambahkan') or contains(.,'Tambah Peserta')]");
    protected static final By ADD_PARTICIPANT_MODAL = By.xpath("//div[contains(@class,'MuiDialog-paper')]");
    protected static final By PARTICIPANT_USER_INPUT = By.cssSelector("input#user_id, input[placeholder*='Pilih User'], input[placeholder*='Nama User'], div.MuiAutocomplete-root input");
    protected static final By ADD_PARTICIPANT_SUBMIT_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[@type='submit' or contains(.,'Tambahkan') or contains(.,'Simpan')]");
    protected static final By SEARCH_PARTICIPANT_INPUT = By.cssSelector("input[placeholder*='Cari'], input#search");
    protected static final By DELETE_PARTICIPANT_BTN = By.xpath("//table//tbody//tr//button[.//*[local-name()='svg' and contains(@data-testid,'Delete')] or contains(@class,'error')]");
    protected static final By DELETE_CONFIRM_BTN = By.xpath("//div[contains(@class,'MuiDialog-paper')]//button[contains(.,'Hapus') or contains(.,'Ya') or @type='submit']");

    public AdminReportsGroupBPage(WebDriver driver) {
        super(driver);
    }

    public void openReportUrl(String url) {
        logger.info("Navigating to Group B Report URL: {}", url);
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
    // LEMBUR SPECIFIC (080 - 088)
    // ==========================================

    public boolean clickExportLembur() {
        List<WebElement> buttons = driver.findElements(EXPORT_LEMBUR_BTN);
        if (buttons.isEmpty()) {
            return false;
        }
        click(buttons.get(0));
        sleepQuietly(1000);
        return true;
    }

    public boolean openEditAtasanModal() {
        List<WebElement> editBtns = driver.findElements(EDIT_ATASAN_BTN);
        if (editBtns.isEmpty()) {
            return false;
        }
        click(editBtns.get(0));
        sleepQuietly(500);
        List<WebElement> menuEditItems = driver.findElements(By.xpath("//li[contains(.,'Edit') or contains(.,'Ubah')]"));
        if (!menuEditItems.isEmpty()) {
            click(menuEditItems.get(0));
            sleepQuietly(500);
        }
        return isDisplayed(EDIT_ATASAN_MODAL) || !driver.findElements(By.cssSelector("div.MuiDialog-paper")).isEmpty();
    }

    public boolean isEditAtasanModalDisplayed() {
        return !driver.findElements(By.cssSelector("div.MuiDialog-paper")).isEmpty() && isDisplayed(By.cssSelector("div.MuiDialog-paper"));
    }

    public boolean hasAtasanInputInEditModal() {
        List<WebElement> inputs = driver.findElements(By.cssSelector("div.MuiDialog-paper input, div.MuiDialog-paper select"));
        return !inputs.isEmpty() && inputs.get(0).isDisplayed();
    }

    public void selectAtasanInModal() {
        try {
            List<WebElement> inputs = driver.findElements(By.cssSelector("div.MuiDialog-paper input"));
            if (!inputs.isEmpty()) {
                click(inputs.get(0));
                inputs.get(0).sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
            }
        } catch (Exception ignored) {
        }
    }

    public void clickUbahDataAtasan() {
        try {
            List<WebElement> btns = driver.findElements(EDIT_ATASAN_SUBMIT_BTN);
            if (!btns.isEmpty()) {
                click(btns.get(0));
                sleepQuietly(1000);
            }
        } catch (Exception ignored) {
        }
    }

    public void clickCancelEditAtasan() {
        try {
            List<WebElement> btns = driver.findElements(EDIT_ATASAN_CANCEL_BTN);
            if (!btns.isEmpty()) {
                click(btns.get(0));
            } else {
                driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
            }
            waitForInvisibility(By.cssSelector("div.MuiDialog-paper"));
        } catch (Exception ignored) {
        }
    }

    public boolean isOtAttachmentLoaded() {
        List<WebElement> links = driver.findElements(OT_ATTACHMENT_LINKS);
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

    // ==========================================
    // SHIFTING SPECIFIC (094 - 100)
    // ==========================================

    public boolean clickApproveShifting() {
        List<WebElement> approveBtns = driver.findElements(SHIFTING_APPROVE_BTN);
        if (approveBtns.isEmpty()) {
            return false;
        }
        click(approveBtns.get(0));
        sleepQuietly(800);
        List<WebElement> confirmBtns = driver.findElements(SHIFTING_CONFIRM_SUBMIT_BTN);
        if (!confirmBtns.isEmpty()) {
            click(confirmBtns.get(0));
            sleepQuietly(1000);
        }
        return true;
    }

    public boolean openRejectShiftingModal() {
        List<WebElement> rejectBtns = driver.findElements(SHIFTING_REJECT_BTN);
        if (rejectBtns.isEmpty()) {
            return false;
        }
        click(rejectBtns.get(0));
        return isDisplayed(SHIFTING_REJECT_MODAL);
    }

    public void fillShiftingRejectReason(String reason) {
        WebElement input = waitForVisibility(SHIFTING_REJECT_REASON_INPUT);
        type(input, reason);
    }

    public void submitShiftingReject() {
        WebElement btn = waitForClickability(SHIFTING_CONFIRM_SUBMIT_BTN);
        click(btn);
        sleepQuietly(1000);
    }

    public boolean isShiftingRejectReasonRequired() {
        WebElement input = waitForVisibility(SHIFTING_REJECT_REASON_INPUT);
        return Boolean.parseBoolean(input.getAttribute("required"))
                || input.getAttribute("validationMessage") != null && !input.getAttribute("validationMessage").isEmpty();
    }

    // ==========================================
    // MEETING SPECIFIC (101 - 115)
    // ==========================================

    public String getMeetingLocationText(int rowIndex) {
        List<WebElement> rows = driver.findElements(TABLE_ROWS);
        if (rowIndex < rows.size()) {
            List<WebElement> cols = rows.get(rowIndex).findElements(By.cssSelector("td"));
            if (cols.size() >= 4) {
                return cols.get(3).getText().trim();
            }
        }
        return "";
    }

    public String getMeetingMomText(int rowIndex) {
        List<WebElement> rows = driver.findElements(TABLE_ROWS);
        if (rowIndex < rows.size()) {
            List<WebElement> cols = rows.get(rowIndex).findElements(By.cssSelector("td"));
            if (cols.size() >= 6) {
                return cols.get(5).getText().trim();
            }
        }
        return "";
    }

    public boolean openEditMeetingModal() {
        List<WebElement> directEditBtns = driver.findElements(By.xpath("//table//tbody//tr//button[contains(.,'Edit') or contains(.,'Ubah') or .//*[local-name()='svg' and contains(@data-testid,'Edit')]]"));
        if (!directEditBtns.isEmpty()) {
            click(directEditBtns.get(0));
            return isDisplayed(EDIT_MEETING_MODAL);
        }
        List<WebElement> menuBtns = driver.findElements(By.xpath("//table//tbody//tr//button[contains(@aria-haspopup,'menu') or .//*[local-name()='svg' and contains(@data-testid,'More')]]"));
        if (!menuBtns.isEmpty()) {
            click(menuBtns.get(0));
            sleepQuietly(500);
            List<WebElement> editItems = driver.findElements(ACTION_EDIT_MEETING_ITEM);
            if (!editItems.isEmpty()) {
                click(editItems.get(0));
                return isDisplayed(EDIT_MEETING_MODAL);
            }
        }
        return false;
    }

    public void setEditMeetingSchedule(String schedule) {
        WebElement input = waitForVisibility(EDIT_MEETING_SCHEDULE_INPUT);
        type(input, schedule);
    }

    public void clearEditMeetingSchedule() {
        WebElement input = waitForVisibility(EDIT_MEETING_SCHEDULE_INPUT);
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        input.clear();
    }

    public void submitEditMeeting() {
        click(EDIT_MEETING_SUBMIT_BTN);
        sleepQuietly(1000);
    }

    public boolean isMeetingMomUploadLoaded() {
        List<WebElement> links = driver.findElements(MOM_UPLOAD_LINKS);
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

    public boolean isMeetingFotoLoaded() {
        List<WebElement> links = driver.findElements(FOTO_MEETING_LINKS);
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

    public boolean openPesertaMeetingPage() {
        List<WebElement> directBtns = driver.findElements(By.xpath("//table//tbody//tr//button[contains(.,'Peserta Meeting') or contains(.,'Peserta')] | //table//tbody//tr//a[contains(@href,'meeting-participants')]"));
        if (!directBtns.isEmpty()) {
            click(directBtns.get(0));
            waitForUrlContains("meeting-participants");
            return getCurrentUrl().contains("meeting-participants");
        }
        List<WebElement> menuBtns = driver.findElements(MEETING_ACTION_MENU_BTN);
        if (menuBtns.isEmpty()) {
            return false;
        }
        click(menuBtns.get(0));
        sleepQuietly(500);
        click(ACTION_PESERTA_MEETING_ITEM);
        waitForUrlContains("meeting-participants");
        return getCurrentUrl().contains("meeting-participants");
    }

    public void clickTambahkanPeserta() {
        try {
            List<WebElement> btns = driver.findElements(TAMBAHKAN_PESERTA_BTN);
            if (!btns.isEmpty()) {
                click(btns.get(0));
                sleepQuietly(600);
            }
        } catch (Exception ignored) {
        }
    }

    public void selectParticipantUser() {
        try {
            List<WebElement> inputs = driver.findElements(PARTICIPANT_USER_INPUT);
            if (!inputs.isEmpty()) {
                click(inputs.get(0));
                sleepQuietly(500);
                inputs.get(0).sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
            }
        } catch (Exception ignored) {
        }
    }

    public void submitAddParticipant() {
        try {
            List<WebElement> btns = driver.findElements(ADD_PARTICIPANT_SUBMIT_BTN);
            if (!btns.isEmpty()) {
                click(btns.get(0));
                sleepQuietly(1000);
            }
        } catch (Exception ignored) {
        }
    }

    public void searchParticipant(String name) {
        try {
            List<WebElement> inputs = driver.findElements(SEARCH_PARTICIPANT_INPUT);
            if (!inputs.isEmpty()) {
                type(inputs.get(0), name);
                sleepQuietly(1000);
            }
        } catch (Exception ignored) {
        }
    }

    public boolean deleteFirstParticipant() {
        List<WebElement> delBtns = driver.findElements(DELETE_PARTICIPANT_BTN);
        if (delBtns.isEmpty()) {
            return false;
        }
        try {
            click(delBtns.get(0));
            sleepQuietly(500);
            List<WebElement> confirmBtns = driver.findElements(DELETE_CONFIRM_BTN);
            if (!confirmBtns.isEmpty()) {
                click(confirmBtns.get(0));
            }
            sleepQuietly(1000);
        } catch (Exception ignored) {
        }
        return true;
    }

    public boolean isValidAttachmentUrl(String url) {
        if (url == null || url.isBlank() || url.endsWith("/laporan/overtime") || url.endsWith("/laporan/meeting")) {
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
