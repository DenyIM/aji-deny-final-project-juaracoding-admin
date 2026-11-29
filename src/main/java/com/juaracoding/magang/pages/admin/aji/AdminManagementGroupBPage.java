package com.juaracoding.magang.pages.admin.aji;

import com.juaracoding.magang.pages.BasePage;
import com.juaracoding.magang.utils.Constants;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Page Object Model terpadu untuk modul Admin Management Group B (Tester Aji):
 * 9 Sub-menu (SIT_ADM_UI_255 s/d SIT_ADM_UI_310 — 56 Test Cases):
 * 1. Management-Jabatan (/management/job-level)
 * 2. Management-Shifting (/management/shifting)
 * 3. Management-Jadwal (/management/schedule)
 * 4. Management-Kalender (/management/calendar & /management/calendar-date/[id])
 * 5. Management-Aturan Cuti (/management/unit-leave & /management/unit-leave/[id])
 * 6. Management-Day Off (/management/day-off)
 * 7. Management-Monthly Schedule (/management/monthly-schedule)
 * 8. Management-User Monitoring (/management/user-monitoring, /add, /edit/[id])
 * 9. Management-Overtime Reason (/management/ot-reason & /management/ot-reason/[id]/ot-reason-data)
 */
public class AdminManagementGroupBPage extends BasePage {

    public static final String URL_JABATAN = Constants.BASE_URL + "/management/job-level";
    public static final String URL_SHIFTING = Constants.BASE_URL + "/management/shifting";
    public static final String URL_JADWAL = Constants.BASE_URL + "/management/schedule";
    public static final String URL_KALENDER = Constants.BASE_URL + "/management/calendar";
    public static final String URL_ATURAN_CUTI = Constants.BASE_URL + "/management/unit-leave";
    public static final String URL_DAY_OFF = Constants.BASE_URL + "/management/day-off";
    public static final String URL_MONTHLY_SCHEDULE = Constants.BASE_URL + "/management/monthly-schedule";
    public static final String URL_USER_MONITORING = Constants.BASE_URL + "/management/user-monitoring";
    public static final String URL_USER_MONITORING_ADD = Constants.BASE_URL + "/management/user-monitoring/add";
    public static final String URL_OVERTIME_REASON = Constants.BASE_URL + "/management/ot-reason";

    // Common Locators
    protected static final By SEARCH_INPUT = By.cssSelector(
            "input#search, input[name='search'], input[type='search'], input[placeholder*='cari'], " +
            "input[placeholder*='Cari'], input[placeholder*='Search'], input[placeholder='Nama Karyawan']");
    protected static final By SEARCH_BTN = By.xpath("//button[@type='submit' and (contains(.,'Search') or contains(.,'Cari'))]");
    protected static final By RESET_BTN = By.xpath("//button[normalize-space()='Reset']");
    protected static final By TAMBAHKAN_BTN = By.xpath(
            "//button[contains(normalize-space(),'Tambahkan') or contains(normalize-space(),'Tambah Baru') or contains(normalize-space(),'Tambah Data')]");

    protected static final By TABLE_HEADERS = By.cssSelector("table thead th");
    protected static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    protected static final By DATA_TABLE_ROWS = By.xpath("//table//tbody//tr[not(td[@colspan])]");
    protected static final By ACTIONABLE_TABLE_ROWS = By.xpath("//table//tbody//tr[.//td[last()]//button or .//button]");

    // Pagination Locators (MUI TablePagination & MaterialTable compatible)
    protected static final By PAGINATION_ROOT = By.cssSelector("div.MuiTablePagination-root, td.MuiTablePagination-root");
    protected static final By ROWS_PER_PAGE_SELECT = By.cssSelector(
            "div.MuiTablePagination-select, div.MuiTablePagination-root [aria-haspopup='listbox'], td.MuiTablePagination-root [aria-haspopup='listbox']");
    protected static final By DISPLAYED_ROWS_LABEL = By.cssSelector(
            "p.MuiTablePagination-displayedRows, span.MuiTablePagination-displayedRows, div.MuiTablePagination-toolbar span.MuiTypography-caption");
    protected static final By FIRST_PAGE_BTN = By.xpath(
            "//button[@aria-label='Go to first page' or @aria-label='First Page' or @title='First Page'] | //span[@title='First Page']/button");
    protected static final By PREV_PAGE_BTN = By.xpath(
            "//button[@aria-label='Go to previous page' or @aria-label='Previous Page' or @title='Previous Page'] | //span[@title='Previous Page']/button");
    protected static final By NEXT_PAGE_BTN = By.xpath(
            "//button[@aria-label='Go to next page' or @aria-label='Next Page' or @title='Next Page'] | //span[@title='Next Page']/button");
    protected static final By LAST_PAGE_BTN = By.xpath(
            "//button[@aria-label='Go to last page' or @aria-label='Last Page' or @title='Last Page'] | //span[@title='Last Page']/button");

    // Dialog & Menu Locators
    protected static final By DIALOG_PAPER = By.cssSelector("div.MuiDialog-paper, div[role='dialog']");
    protected static final By DIALOG_SUBMIT_BTN = By.xpath(
            "//div[contains(@class,'MuiDialog-paper') or @role='dialog']//button[@type='submit' or normalize-space()='Tambah' or normalize-space()='Tambahkan' or normalize-space()='Simpan' or normalize-space()='Terapkan' or normalize-space()='Ya' or normalize-space()='Hapus']");
    protected static final By DIALOG_CANCEL_BTN = By.xpath(
            "//div[contains(@class,'MuiDialog-paper') or @role='dialog']//button[normalize-space()='Batal' or normalize-space()='Tidak' or normalize-space()='Tutup' or normalize-space()='Cancel' or normalize-space()='Kembali']");
    protected static final By VISIBLE_MENU_ITEMS = By.cssSelector(
            "ul[role='menu']:not([aria-hidden='true']) li[role='menuitem'], div.MuiPopover-root:not([aria-hidden='true']) li");
    protected static final By SNACKBAR_OR_ALERT = By.cssSelector(
            "div.MuiSnackbarContent-message, div.MuiAlert-message, div.Toastify__toast-body, div[role='alert']");

    public AdminManagementGroupBPage(WebDriver driver) {
        super(driver);
    }

    // ==========================================
    // NAVIGATION & COMMON TABLE HELPERS
    // ==========================================

    public void openManagementUrl(String url) {
        logger.info("Navigating to Management Group B URL: {}", url);
        for (int attempt = 1; attempt <= 2; attempt++) {
            boolean timedOut = false;
            try {
                driver.get(url);
            } catch (TimeoutException e) {
                timedOut = true;
                logger.warn("Page load timeout for [{}] (attempt {}), stopping slow loads: {}", url, attempt, e.getMessage());
                try {
                    ((JavascriptExecutor) driver).executeScript("window.stop();");
                } catch (Exception ignored) {
                }
            }
            waitForPageReady();
            if (!timedOut || !driver.findElements(TABLE_HEADERS).isEmpty()
                    || !driver.findElements(By.cssSelector("form input#fullname, div.MuiCardHeader-root")).isEmpty()) {
                return;
            }
            logger.warn("Retrying navigation to [{}] after page load timeout...", url);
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
                    || !d.findElements(TABLE_ROWS).isEmpty()
                    || !d.findElements(By.cssSelector("form input#fullname, div.MuiCardHeader-root")).isEmpty());
        } catch (Exception ignored) {
        }
        sleepQuietly(500);
    }

    public boolean hasTableHeaders() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(6)).until(d -> !d.findElements(TABLE_HEADERS).isEmpty());
        } catch (Exception ignored) {
        }
        return !driver.findElements(TABLE_HEADERS).isEmpty();
    }

    public List<String> getTableHeadersText() {
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(TABLE_HEADERS)) {
            String text = th.getText().trim();
            if (!text.isEmpty()) {
                headers.add(text.toUpperCase());
            }
        }
        return headers;
    }

    public int getTableRowCount() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(6)).until(d -> !d.findElements(TABLE_ROWS).isEmpty());
        } catch (Exception ignored) {
        }
        sleepQuietly(250);
        List<WebElement> rows = driver.findElements(DATA_TABLE_ROWS);
        if (rows.isEmpty()) {
            return 0;
        }
        if (rows.size() == 1) {
            String txt = rows.get(0).getText().trim().toLowerCase();
            if (txt.isEmpty() || txt.contains("tidak ada data") || txt.contains("no data") || txt.contains("no records")) {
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

    public void waitForNextJsRouteComplete() {
        sleepQuietly(350);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(15))
                    .until(d -> d.findElements(By.cssSelector("#nprogress")).isEmpty());
        } catch (Exception ignored) {
        }
        sleepQuietly(350);
    }

    public void searchByKeyword(String keyword) {
        if (isAnyDialogDisplayed()) {
            closeVisibleDialogIfOpen();
        }
        dismissAnyLingeringBackdrop();
        waitForNextJsRouteComplete();
        String before = getDisplayedRowsText();
        List<WebElement> inputs = driver.findElements(SEARCH_INPUT);
        WebElement targetInput = null;
        for (WebElement in : inputs) {
            try {
                if (in.isDisplayed() && in.isEnabled()) {
                    targetInput = in;
                    break;
                }
            } catch (Exception ignored) {
            }
        }
        if (targetInput == null) {
            return;
        }
        typeSafely(targetInput, keyword);
        List<WebElement> searchBtns = driver.findElements(SEARCH_BTN);
        if (!searchBtns.isEmpty() && searchBtns.get(0).isDisplayed()) {
            click(searchBtns.get(0));
        } else {
            try {
                targetInput.sendKeys(Keys.ENTER);
            } catch (Exception ignored) {
            }
        }
        waitForNextJsRouteComplete();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(12)).until(d -> {
                if (!d.findElements(By.cssSelector("#nprogress")).isEmpty()) {
                    return false;
                }
                if (keyword != null && !keyword.isBlank()
                        && getTableBodyText().toLowerCase().contains(keyword.toLowerCase())) {
                    return true;
                }
                String now = getDisplayedRowsText();
                if (!now.isEmpty() && !now.equals(before)) {
                    return true;
                }
                return getTableRowCount() == 0;
            });
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
    }

    public void clickReset() {
        if (isAnyDialogDisplayed()) {
            closeVisibleDialogIfOpen();
        }
        dismissAnyLingeringBackdrop();
        waitForNextJsRouteComplete();
        String before = getDisplayedRowsText();
        List<WebElement> btns = driver.findElements(RESET_BTN);
        if (!btns.isEmpty() && btns.get(0).isDisplayed()) {
            click(btns.get(0));
            waitForNextJsRouteComplete();
            waitForTableChange(before);
        } else {
            List<WebElement> inputs = driver.findElements(SEARCH_INPUT);
            for (WebElement in : inputs) {
                if (in.isDisplayed() && in.isEnabled()) {
                    typeSafely(in, "");
                    try {
                        in.sendKeys(Keys.ENTER);
                    } catch (Exception ignored) {
                    }
                    waitForNextJsRouteComplete();
                    waitForTableChange(before);
                    break;
                }
            }
        }
    }

    public String getSearchInputValue() {
        List<WebElement> inputs = driver.findElements(SEARCH_INPUT);
        if (inputs.isEmpty()) {
            return "";
        }
        String val = inputs.get(0).getAttribute("value");
        return val == null ? "" : val;
    }

    public void clickTambahkanButton() {
        dismissAnyLingeringBackdrop();
        List<WebElement> btns = driver.findElements(TAMBAHKAN_BTN);
        if (!btns.isEmpty()) {
            scrollToElement(btns.get(0));
            click(btns.get(0));
            sleepQuietly(500);
        }
    }

    // ==========================================
    // DIALOG & SNACKBAR HELPERS
    // ==========================================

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

    public String getVisibleDialogText() {
        for (WebElement el : driver.findElements(DIALOG_PAPER)) {
            try {
                if (el.isDisplayed()) {
                    return el.getText().trim();
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    public void submitVisibleDialog() {
        List<WebElement> btns = driver.findElements(DIALOG_SUBMIT_BTN);
        for (WebElement btn : btns) {
            if (btn.isDisplayed()) {
                click(btn);
                sleepQuietly(600);
                return;
            }
        }
    }

    public void closeVisibleDialogIfOpen() {
        List<WebElement> cancels = driver.findElements(DIALOG_CANCEL_BTN);
        for (WebElement btn : cancels) {
            try {
                if (btn.isDisplayed()) {
                    click(btn);
                    sleepQuietly(400);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        try {
            driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
            sleepQuietly(300);
        } catch (Exception ignored) {
        }
    }

    public void submitDialogEmpty() {
        clickTambahkanButton();
        if (isAnyDialogDisplayed()) {
            submitVisibleDialog();
        }
    }

    public String getSnackbarMessage() {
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

    public boolean isDialogOrValidationTriggered() {
        if (isAnyDialogDisplayed()) {
            return true;
        }
        String snack = getSnackbarMessage().toLowerCase();
        if (!snack.isEmpty() && !snack.contains("berhasil")) {
            return true;
        }
        for (WebElement input : driver.findElements(By.cssSelector("input, textarea"))) {
            try {
                String msg = input.getAttribute("validationMessage");
                if (msg != null && !msg.isEmpty()) {
                    return true;
                }
                if ("true".equalsIgnoreCase(input.getAttribute("aria-invalid"))) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return !driver.findElements(By.cssSelector("p.Mui-error, span.Mui-error, label.Mui-error")).isEmpty();
    }

    // ==========================================
    // ROW ACTION MENU HELPERS
    // ==========================================

    public List<String> openActionMenuAndGetItems(int rowIndex) {
        dismissAnyLingeringBackdrop();
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                new WebDriverWait(driver, Duration.ofSeconds(8))
                        .until(d -> d.findElements(ACTIONABLE_TABLE_ROWS).size() > rowIndex);
                List<WebElement> rows = driver.findElements(ACTIONABLE_TABLE_ROWS);
                if (rowIndex >= rows.size()) {
                    return new ArrayList<>();
                }
                WebElement row = rows.get(rowIndex);
                List<WebElement> btns = row.findElements(By.xpath(".//td[last()]//button"));
                if (btns.isEmpty()) {
                    btns = row.findElements(By.tagName("button"));
                }
                if (btns.isEmpty()) {
                    return new ArrayList<>();
                }
                WebElement trigger = btns.get(btns.size() - 1);
                scrollToElement(trigger);
                click(trigger);
                sleepQuietly(450);

                List<String> labels = new ArrayList<>();
                for (WebElement li : driver.findElements(VISIBLE_MENU_ITEMS)) {
                    if (li.isDisplayed() && !li.getText().trim().isEmpty()) {
                        labels.add(li.getText().trim());
                    }
                }
                return labels;
            } catch (StaleElementReferenceException e) {
                sleepQuietly(400);
            }
        }
        return new ArrayList<>();
    }

    public boolean openActionMenuAndClickAny(int rowIndex, String... candidates) {
        dismissAnyLingeringBackdrop();
        List<WebElement> rows = driver.findElements(ACTIONABLE_TABLE_ROWS);
        if (rowIndex >= rows.size()) {
            return false;
        }
        WebElement row = rows.get(rowIndex);

        // Check direct inline buttons/icons first (e.g. MaterialTable or inline Edit/Delete/Setting buttons)
        List<WebElement> inlineBtns = row.findElements(By.xpath(".//td[last()]//button | .//td[last()]//a"));
        for (String candidate : candidates) {
            for (WebElement b : inlineBtns) {
                String txt = (b.getText() + " " + b.getAttribute("title") + " " + b.getAttribute("aria-label") + " " + b.getAttribute("id")).toLowerCase();
                if (txt.contains(candidate.toLowerCase())) {
                    scrollToElement(b);
                    click(b);
                    sleepQuietly(500);
                    return true;
                }
            }
        }

        // Open 3-dots popover menu
        openActionMenuAndGetItems(rowIndex);
        for (String candidate : candidates) {
            for (WebElement li : driver.findElements(VISIBLE_MENU_ITEMS)) {
                if (li.isDisplayed() && li.getText().trim().toLowerCase().contains(candidate.toLowerCase())) {
                    click(li);
                    sleepQuietly(500);
                    return true;
                }
            }
        }

        // Fallback for multiple inline icon buttons (e.g. Overtime Reason row buttons: [0]=Edit, [1]=Delete, [2]=Setting/Detail)
        if (inlineBtns.size() >= 2) {
            for (String c : candidates) {
                String low = c.toLowerCase();
                if (low.contains("edit") || low.contains("ubah")) {
                    click(inlineBtns.get(0));
                    sleepQuietly(500);
                    return true;
                } else if (low.contains("delete") || low.contains("hapus")) {
                    click(inlineBtns.get(1));
                    sleepQuietly(500);
                    return true;
                } else if ((low.contains("detail") || low.contains("view") || low.contains("setting")) && inlineBtns.size() >= 3) {
                    click(inlineBtns.get(2));
                    sleepQuietly(500);
                    return true;
                }
            }
        }
        return false;
    }

    public void dismissAnyLingeringBackdrop() {
        try {
            List<WebElement> backdrops = driver.findElements(By.cssSelector("div.MuiBackdrop-root, div.MuiPopover-root:not([aria-hidden='true'])"));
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

    // ==========================================
    // PAGINATION HELPERS
    // ==========================================

    public void selectRowsPerPage(int size) {
        String before = getDisplayedRowsText();
        List<WebElement> selects = driver.findElements(ROWS_PER_PAGE_SELECT);
        if (selects.isEmpty()) {
            return;
        }
        WebElement select = selects.get(0);
        scrollToElement(select);
        click(select);
        sleepQuietly(300);
        By optLocator = By.xpath(
                "//ul[@role='listbox']//li[@data-value='" + size + "' or normalize-space()='" + size + "' or contains(normalize-space(),'" + size + "')]");
        List<WebElement> opts = driver.findElements(optLocator);
        if (!opts.isEmpty()) {
            click(opts.get(0));
        } else {
            select.sendKeys(String.valueOf(size), Keys.ENTER);
        }
        waitForNextJsRouteComplete();
        waitForTableChange(before);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(12))
                    .until(d -> d.findElements(By.cssSelector("#nprogress")).isEmpty()
                            && d.findElements(DATA_TABLE_ROWS).size() <= size);
        } catch (Exception ignored) {
        }
    }

    public int getSelectedRowsPerPage() {
        List<WebElement> selects = driver.findElements(ROWS_PER_PAGE_SELECT);
        if (selects.isEmpty()) {
            return 10;
        }
        String text = selects.get(0).getText().replaceAll("[^0-9]", "");
        return text.isEmpty() ? 10 : Integer.parseInt(text);
    }

    public String getDisplayedRowsText() {
        List<WebElement> els = driver.findElements(DISPLAYED_ROWS_LABEL);
        for (WebElement el : els) {
            String t = el.getText().trim();
            if (!t.isEmpty()) {
                return t;
            }
        }
        return "";
    }

    public int getTotalRecordsFromPagination() {
        String label = getDisplayedRowsText().toLowerCase();
        String tail = "";
        int ofIdx = label.lastIndexOf("of ");
        int dariIdx = label.lastIndexOf("dari ");
        if (ofIdx >= 0) {
            tail = label.substring(ofIdx + 3).trim();
        } else if (dariIdx >= 0) {
            tail = label.substring(dariIdx + 5).trim();
        } else {
            return getTableRowCount();
        }
        if (tail.contains("more than")) {
            return Integer.MAX_VALUE;
        }
        String digits = tail.split("\\s+")[0].replaceAll("[^0-9]", "");
        return digits.isEmpty() ? getTableRowCount() : Integer.parseInt(digits);
    }

    public void clickNextPage() {
        String before = getDisplayedRowsText();
        WebElement btn = waitForClickability(NEXT_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(before);
    }

    public void clickPreviousPage() {
        String before = getDisplayedRowsText();
        WebElement btn = waitForClickability(PREV_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(before);
    }

    public void clickLastPage() {
        String before = getDisplayedRowsText();
        WebElement btn = waitForClickability(LAST_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(before);
    }

    public void clickFirstPage() {
        String before = getDisplayedRowsText();
        WebElement btn = waitForClickability(FIRST_PAGE_BTN);
        scrollToElement(btn);
        click(btn);
        waitForTableChange(before);
    }

    public boolean isFirstPageButtonDisabled() {
        List<WebElement> btns = driver.findElements(FIRST_PAGE_BTN);
        return btns.isEmpty() || !btns.get(0).isEnabled() || btns.get(0).getAttribute("disabled") != null;
    }

    public boolean isPreviousPageButtonDisabled() {
        List<WebElement> btns = driver.findElements(PREV_PAGE_BTN);
        return btns.isEmpty() || !btns.get(0).isEnabled() || btns.get(0).getAttribute("disabled") != null;
    }

    public boolean isNextPageButtonDisabled() {
        List<WebElement> btns = driver.findElements(NEXT_PAGE_BTN);
        return btns.isEmpty() || !btns.get(0).isEnabled() || btns.get(0).getAttribute("disabled") != null;
    }

    public boolean isLastPageButtonDisabled() {
        List<WebElement> btns = driver.findElements(LAST_PAGE_BTN);
        return btns.isEmpty() || !btns.get(0).isEnabled() || btns.get(0).getAttribute("disabled") != null;
    }

    // ==========================================
    // 1. MANAGEMENT-JABATAN (/management/job-level)
    // ==========================================

    public void waitForDialogToCloseOrDismiss() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(8))
                    .until(d -> !isAnyDialogDisplayed());
        } catch (Exception ignored) {
            closeVisibleDialogIfOpen();
            dismissAnyLingeringBackdrop();
        }
        waitForNextJsRouteComplete();
    }

    public void waitForRecordInTable(String expectedText) {
        if (expectedText == null || expectedText.isBlank()) {
            return;
        }
        try {
            new WebDriverWait(driver, Duration.ofSeconds(12))
                    .until(d -> d.findElements(By.cssSelector("#nprogress")).isEmpty()
                            && getTableBodyText().toLowerCase().contains(expectedText.toLowerCase()));
        } catch (Exception ignored) {
        }
    }

    public void createJabatan(String name, String levelNum) {
        clickTambahkanButton();
        sleepQuietly(400);
        List<WebElement> dialogInputs = driver.findElements(By.cssSelector("div.MuiDialog-paper input, div[role='dialog'] input"));
        for (WebElement in : dialogInputs) {
            if (!in.isDisplayed()) continue;
            String attr = (in.getAttribute("name") + " " + in.getAttribute("id") + " " + in.getAttribute("placeholder") + " " + in.getAttribute("type")).toLowerCase();
            if (attr.contains("level") || attr.contains("number")) {
                typeSafely(in, levelNum);
            } else {
                typeSafely(in, name);
            }
        }
        submitVisibleDialog();
        waitForDialogToCloseOrDismiss();
    }

    public void editFirstJabatan(String updatedLevel) {
        editFirstJabatan("AUTO_SIT_JAB_UPD", updatedLevel);
    }

    public void editFirstJabatan(String updatedName, String updatedLevel) {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("name", updatedName);
            fillDialogInputByNameOrId("level", updatedLevel);
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
        }
    }

    public void deleteFirstRecord() {
        if (openActionMenuAndClickAny(0, "Delete", "Hapus")) {
            sleepQuietly(400);
            if (isAnyDialogDisplayed()) {
                submitVisibleDialog();
                waitForDialogToCloseOrDismiss();
            }
        }
    }

    // ==========================================
    // 2. MANAGEMENT-SHIFTING (/management/shifting)
    // ==========================================

    public void createShifting(String name, String timeIn, String timeOut, String code, String breakStart, String breakEnd, boolean waitClose) {
        clickTambahkanButton();
        sleepQuietly(400);
        if (name != null && !name.isEmpty()) {
            fillDialogInputByNameOrId("name", name);
        }
        if (name != null && !name.isEmpty()) {
            selectFirstOptionInDialogAutocomplete("job_departement", "Pilih Unit");
        }
        selectTimeInDialogClockPicker("08:00", 0, timeIn);
        selectTimeInDialogClockPicker("17:00", 0, timeOut);
        if (code != null && !code.isEmpty()) {
            fillDialogInputByNameOrId("code", code);
        }
        if (breakStart != null) {
            selectTimeInDialogClockPicker("14:00", 0, breakStart);
        }
        if (breakEnd != null) {
            selectTimeInDialogClockPicker("14:00", 1, breakEnd);
        }
        submitVisibleDialog();
        if (waitClose) {
            waitForDialogToCloseOrDismiss();
        }
    }

    private void selectTimeInDialogClockPicker(String placeholder, int index, String timeHhMm) {
        if (timeHhMm == null || !timeHhMm.contains(":")) {
            return;
        }
        String[] parts = timeHhMm.trim().split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        List<WebElement> els = driver.findElements(By.cssSelector(
                "div[role='dialog'] input[placeholder='" + placeholder + "'], div.MuiDialog-paper input[placeholder='" + placeholder + "']"));
        List<WebElement> visible = new ArrayList<>();
        for (WebElement el : els) {
            if (el.isDisplayed()) {
                visible.add(el);
            }
        }
        if (index < 0 || index >= visible.size()) {
            return;
        }
        WebElement input = visible.get(index);
        try {
            WebElement clockBtn = input.findElement(By.xpath("./ancestor::div[contains(@class,'MuiInputBase-root')]//button"));
            click(clockBtn);
            sleepQuietly(450);

            List<WebElement> hourOpts = driver.findElements(By.cssSelector("div.MuiClock-root span[aria-label='" + hour + " hours']"));
            if (!hourOpts.isEmpty()) {
                new Actions(driver).moveToElement(hourOpts.get(0)).click().perform();
                sleepQuietly(400);
            }
            List<WebElement> minOpts = driver.findElements(By.cssSelector("div.MuiClock-root span[aria-label='" + minute + " minutes']"));
            if (!minOpts.isEmpty()) {
                new Actions(driver).moveToElement(minOpts.get(0)).click().perform();
                sleepQuietly(350);
            }
            if (!driver.findElements(By.cssSelector("div.MuiClock-root")).isEmpty()) {
                driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
                sleepQuietly(250);
            }
        } catch (Exception e) {
            logger.warn("ClockPicker selection fallback for {}={}: {}", placeholder, timeHhMm, e.getMessage());
            typeSafely(input, timeHhMm);
        }
    }

    public void editFirstShifting(String updatedName) {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("name", updatedName);
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
        }
    }

    // ==========================================
    // 3. MANAGEMENT-JADWAL (/management/schedule)
    // ==========================================

    public void openAddJadwalModal() {
        clickTambahkanButton();
        sleepQuietly(400);
    }

    public boolean verifyJadwalModalFieldsPresent() {
        return !driver.findElements(By.cssSelector("#typeJadwal, input[name='typeJadwal']")).isEmpty()
                || !driver.findElements(By.cssSelector("#nameJadwal, input[name='nameJadwal']")).isEmpty()
                || !driver.findElements(By.cssSelector("#t_keterlambatan, input[name='t_keterlambatan']")).isEmpty();
    }

    public void createJadwal(String name, String effectiveDate, String toleransi) {
        clickTambahkanButton();
        sleepQuietly(400);
        // Select Tipe Jadwal
        List<WebElement> typeSelects = driver.findElements(By.cssSelector("#typeJadwal, [name='typeJadwal'], div[role='dialog'] [aria-haspopup='listbox']"));
        if (!typeSelects.isEmpty()) {
            click(typeSelects.get(0));
            sleepQuietly(300);
            clickFirstListboxOption("");
        }
        fillDialogInputByNameOrId("effective_date", effectiveDate);
        fillDialogInputByNameOrId("nameJadwal", name);
        fillDialogInputByNameOrId("t_keterlambatan", toleransi);

        // Click Hari Kerja field if present to populate work days
        List<WebElement> hariInputs = driver.findElements(By.cssSelector("div[role='dialog'] input#name, div[role='dialog'] input[name='name']"));
        if (!hariInputs.isEmpty()) {
            click(hariInputs.get(0));
            sleepQuietly(400);
            List<WebElement> terapkanBtns = driver.findElements(By.xpath("//div[@role='dialog']//button[normalize-space()='Terapkan']"));
            if (!terapkanBtns.isEmpty()) {
                click(terapkanBtns.get(0));
                sleepQuietly(400);
            }
        }
        submitVisibleDialog();
        sleepQuietly(500);
    }

    public void editFirstJadwal(String updatedName) {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("nameJadwal", updatedName);
            List<WebElement> hariInputs = driver.findElements(By.cssSelector("div[role='dialog'] input#name, div[role='dialog'] input[name='name']"));
            if (!hariInputs.isEmpty()) {
                click(hariInputs.get(0));
                sleepQuietly(400);
                List<WebElement> terapkanBtns = driver.findElements(By.xpath("//div[@role='dialog']//button[normalize-space()='Terapkan']"));
                if (!terapkanBtns.isEmpty()) {
                    click(terapkanBtns.get(0));
                    sleepQuietly(400);
                }
            }
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
        }
    }

    public boolean openFirstJadwalDetailModal() {
        if (openActionMenuAndClickAny(0, "Detail", "View")) {
            sleepQuietly(400);
            return isAnyDialogDisplayed() || getVisibleDialogText().toLowerCase().contains("detail hari kerja");
        }
        return false;
    }

    // ==========================================
    // 4. MANAGEMENT-KALENDER (/management/calendar & /management/calendar-date/[id])
    // ==========================================

    public void createKalender(String name) {
        clickTambahkanButton();
        sleepQuietly(400);
        fillDialogInputByNameOrId("name", name);
        submitVisibleDialog();
        waitForDialogToCloseOrDismiss();
        waitForRecordInTable(name);
    }

    public void editFirstKalender(String updatedName) {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("name", updatedName);
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
            waitForRecordInTable(updatedName);
        }
    }

    public boolean openFirstKalenderDetailPage() {
        if (openActionMenuAndClickAny(0, "View", "Detail")) {
            waitForUrlContains("/management/calendar-date/");
            sleepQuietly(500);
            return getCurrentUrl().contains("/management/calendar-date/");
        }
        List<WebElement> links = driver.findElements(By.xpath("//table//tbody//tr//a[contains(@href,'calendar-date')]"));
        if (!links.isEmpty()) {
            click(links.get(0));
            waitForUrlContains("/management/calendar-date/");
            return getCurrentUrl().contains("/management/calendar-date/");
        }
        return false;
    }

    public void addCalendarDateEvent(String dateStr, String description) {
        clickTambahkanButton();
        sleepQuietly(400);
        fillDialogInputByNameOrId("date", dateStr);
        List<WebElement> typeSelects = driver.findElements(By.cssSelector("div[role='dialog'] [aria-haspopup='listbox'], div[role='dialog'] input[name='type']"));
        if (!typeSelects.isEmpty()) {
            click(typeSelects.get(0));
            sleepQuietly(300);
            clickFirstListboxOption("");
        }
        fillDialogInputByNameOrId("description", description);
        submitVisibleDialog();
        sleepQuietly(500);
    }

    // ==========================================
    // 5. MANAGEMENT-ATURAN CUTI (/management/unit-leave & /management/unit-leave/[id])
    // ==========================================

    public void createAturanCuti(String name, String eligibleMonths, String maxCarryForward, String carryTotalMonth, boolean waitClose) {
        clickTambahkanButton();
        sleepQuietly(400);
        fillDialogInputByNameOrId("name", name);
        fillDialogInputByNameOrId("eligible_leave_total_month", eligibleMonths);
        fillDialogInputByNameOrId("max_carry_forward", maxCarryForward);
        fillDialogInputByNameOrId("carry_forward_total_month", carryTotalMonth);
        submitVisibleDialog();
        if (waitClose) {
            waitForDialogToCloseOrDismiss();
            waitForRecordInTable(name);
        }
    }

    public void editFirstAturanCuti(String updatedName) {
        if (openActionMenuAndClickAny(0, "Edit", "Sunting")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("name", updatedName);
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
            waitForRecordInTable(updatedName);
        }
    }

    public boolean openFirstAturanCutiDetailPage() {
        if (openActionMenuAndClickAny(0, "View", "Detail")) {
            waitForUrlContains("/management/unit-leave/");
            sleepQuietly(500);
            return getCurrentUrl().contains("/management/unit-leave/");
        }
        return false;
    }

    // ==========================================
    // 6. MANAGEMENT-DAY OFF (/management/day-off)
    // ==========================================

    public boolean isDayOffContentDisplayed() {
        String src = driver.getPageSource().toLowerCase();
        return src.contains("cuti bersama") || src.contains("liburan nasional") || hasTableHeaders();
    }

    // ==========================================
    // 7. MANAGEMENT-MONTHLY SCHEDULE (/management/monthly-schedule)
    // ==========================================

    public void clickDownloadTemplateMonthlySchedule() {
        List<WebElement> btns = driver.findElements(By.xpath("//button[contains(normalize-space(),'Download Template')]"));
        if (!btns.isEmpty()) {
            click(btns.get(0));
            sleepQuietly(600);
        }
    }

    public boolean openImportMonthlyScheduleModal() {
        List<WebElement> btns = driver.findElements(By.xpath(
                "//button[normalize-space()='Import' or contains(normalize-space(),'Import Monthly Schedule')]"));
        if (!btns.isEmpty()) {
            click(btns.get(0));
            sleepQuietly(500);
            return isDialogOrValidationTriggered()
                    || !driver.findElements(By.cssSelector("input[type='file'], input#selfie")).isEmpty();
        }
        return false;
    }

    public boolean isMonthlyScheduleImportControlsDisplayed() {
        boolean hasImportBtn = !driver.findElements(By.xpath("//button[normalize-space()='Import']")).isEmpty();
        boolean hasDownloadBtn = !driver.findElements(By.xpath("//button[contains(normalize-space(),'Download Template')]")).isEmpty();
        boolean hasFileInput = !driver.findElements(By.cssSelector("input#selfie, input[type='file']")).isEmpty();
        return hasImportBtn && hasDownloadBtn && hasFileInput;
    }

    public void submitEmptyImportMonthlySchedule() {
        List<WebElement> btns = driver.findElements(By.xpath("//button[normalize-space()='Import']"));
        if (!btns.isEmpty()) {
            click(btns.get(0));
            sleepQuietly(500);
        }
    }

    public boolean openEditMonthlyScheduleModal() {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            sleepQuietly(400);
            return isAnyDialogDisplayed();
        }
        return false;
    }

    public boolean openDeleteMonthlyScheduleModal() {
        if (openActionMenuAndClickAny(0, "Hapus", "Delete")) {
            sleepQuietly(400);
            return isAnyDialogDisplayed();
        }
        return false;
    }

    public void filterMonthlyScheduleByUnitAndName(String unitHint, String employeeName) {
        List<WebElement> unitInputs = driver.findElements(By.cssSelector("input#jobDepartement, input[name='jobDepartement'], input[placeholder='Cari Unit']"));
        if (!unitInputs.isEmpty()) {
            click(unitInputs.get(0));
            sleepQuietly(400);
            clickFirstListboxOption(unitHint);
        }
        if (employeeName != null) {
            searchByKeyword(employeeName);
        }
    }

    // ==========================================
    // 8. MANAGEMENT-USER MONITORING (/management/user-monitoring)
    // ==========================================

    public void fillAndSubmitUserMonitoringForm(String fullname, String email, String password) {
        fillInputByCss("input#fullname, input[name='fullname']", fullname);
        fillInputByCss("input#email, input[name='email']", email);
        fillInputByCss("input#password, input[name='password']", password);
        List<WebElement> unitInputs = driver.findElements(By.cssSelector("input#free-solo-with-text-demo, input[placeholder='Pilih Unit']"));
        if (!unitInputs.isEmpty()) {
            click(unitInputs.get(0));
            sleepQuietly(400);
            clickFirstListboxOption("");
        }
        List<WebElement> submitBtns = driver.findElements(By.cssSelector("button[type='submit']"));
        if (!submitBtns.isEmpty()) {
            scrollToElement(submitBtns.get(0));
            click(submitBtns.get(0));
            sleepQuietly(800);
        }
    }

    public void submitEmptyUserMonitoringForm() {
        List<WebElement> submitBtns = driver.findElements(By.cssSelector("button[type='submit']"));
        if (!submitBtns.isEmpty()) {
            scrollToElement(submitBtns.get(0));
            click(submitBtns.get(0));
            sleepQuietly(500);
        }
    }

    public boolean openFirstUserMonitoringEditPage() {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah")) {
            waitForUrlContains("/management/user-monitoring/edit/");
            return getCurrentUrl().contains("/management/user-monitoring/edit/");
        }
        List<WebElement> editLinks = driver.findElements(By.xpath("//table//tbody//tr//a[contains(@href,'/user-monitoring/edit/')]"));
        if (!editLinks.isEmpty()) {
            click(editLinks.get(0));
            waitForUrlContains("/management/user-monitoring/edit/");
            return getCurrentUrl().contains("/management/user-monitoring/edit/");
        }
        return false;
    }

    // ==========================================
    // 9. MANAGEMENT-OVERTIME REASON (/management/ot-reason)
    // ==========================================

    public void createOvertimeReason(String reasonName) {
        clickTambahkanButton();
        sleepQuietly(400);
        fillDialogInputByNameOrId("name", reasonName);
        fillDialogInputByNameOrId("reason", reasonName);
        submitVisibleDialog();
        waitForDialogToCloseOrDismiss();
    }

    public void editFirstOvertimeReason(String updatedReason) {
        if (openActionMenuAndClickAny(0, "Edit", "Ubah", "edit_ot_reason")) {
            sleepQuietly(400);
            fillDialogInputByNameOrId("name", updatedReason);
            fillDialogInputByNameOrId("reason", updatedReason);
            submitVisibleDialog();
            waitForDialogToCloseOrDismiss();
        }
    }

    public boolean openFirstOvertimeReasonDetailPage() {
        List<WebElement> settingBtns = driver.findElements(By.xpath(
                "//table//tbody//tr//button[@id='setting_ot_reason'] | //table//tbody//tr//a[contains(@href,'ot-reason-data')] | (//table//tbody//tr[1]//td[last()]//button)[last()]"));
        if (!settingBtns.isEmpty()) {
            click(settingBtns.get(settingBtns.size() - 1));
            waitForUrlContains("ot-reason-data");
            sleepQuietly(500);
            if (getCurrentUrl().contains("ot-reason-data")) {
                return true;
            }
        }
        return openActionMenuAndClickAny(0, "Detail", "Setting", "View") && getCurrentUrl().contains("ot-reason-data");
    }

    // ==========================================
    // INTERNAL FORM & AUTOCOMPLETE UTILITIES
    // ==========================================

    protected void fillInputByCss(String css, String value) {
        List<WebElement> els = driver.findElements(By.cssSelector(css));
        for (WebElement el : els) {
            if (el.isDisplayed()) {
                typeSafely(el, value);
                return;
            }
        }
    }

    protected void fillDialogInputByNameOrId(String nameOrId, String value) {
        List<WebElement> els = driver.findElements(By.cssSelector(
                "div[role='dialog'] input[name='" + nameOrId + "'], div[role='dialog'] input#" + nameOrId + ", " +
                "div[role='dialog'] textarea[name='" + nameOrId + "'], div.MuiDialog-paper input[name='" + nameOrId + "'], " +
                "div.MuiDialog-paper input#" + nameOrId));
        for (WebElement el : els) {
            if (el.isDisplayed()) {
                typeSafely(el, value);
                return;
            }
        }
    }

    protected void selectFirstOptionInDialogAutocomplete(String nameOrId, String placeholderHint) {
        List<WebElement> inputs = driver.findElements(By.cssSelector(
                "div[role='dialog'] input[name='" + nameOrId + "'], div[role='dialog'] input#" + nameOrId + ", " +
                "div[role='dialog'] input[placeholder*='" + placeholderHint + "']"));
        if (inputs.isEmpty()) {
            return;
        }
        WebElement input = inputs.get(0);
        click(input);
        sleepQuietly(400);
        if (driver.findElements(By.cssSelector("ul[role='listbox'] li, div.MuiAutocomplete-popper li")).isEmpty()) {
            input.sendKeys(Keys.ARROW_DOWN);
            sleepQuietly(300);
        }
        clickFirstListboxOption("");
    }

    protected void clickFirstListboxOption(String hint) {
        List<WebElement> opts = driver.findElements(By.cssSelector(
                "ul[role='listbox'] li:not([aria-disabled='true']), div.MuiAutocomplete-popper li"));
        List<WebElement> selectable = new ArrayList<>();
        for (WebElement opt : opts) {
            String t = opt.getText().trim().toLowerCase();
            if (!t.isEmpty() && !t.contains("loading") && !t.contains("no options")) {
                selectable.add(opt);
            }
        }
        if (selectable.isEmpty()) {
            return;
        }
        if (hint != null && !hint.isBlank()) {
            for (WebElement opt : selectable) {
                if (opt.getText().toLowerCase().contains(hint.toLowerCase())) {
                    click(opt);
                    sleepQuietly(300);
                    return;
                }
            }
        }
        click(selectable.get(0));
        sleepQuietly(300);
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
            logger.warn("typeSafely fallback to JS setter: {}", e.getMessage());
            try {
                String val = text == null ? "" : text;
                ((JavascriptExecutor) driver).executeScript(
                        "var s = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
                        "if (s && s.set) { s.set.call(arguments[0], arguments[1]); } else { arguments[0].value = arguments[1]; }" +
                        "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                        "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                        element, val);
            } catch (Exception ignored) {
            }
        }
    }

    protected void waitForTableChange(String previousDisplayedRows) {
        sleepQuietly(500);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(15))
                    .until(d -> {
                        if (!d.findElements(By.cssSelector("#nprogress")).isEmpty()) {
                            return false;
                        }
                        String now = getDisplayedRowsText();
                        return !now.isEmpty() && !now.equals(previousDisplayedRows);
                    });
        } catch (Exception ignored) {
        }
        sleepQuietly(400);
    }

    protected void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
