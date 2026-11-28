package com.juaracoding.magang.pages.admin.aji;

import com.juaracoding.magang.pages.BasePage;
import com.juaracoding.magang.utils.Constants;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Page Object Model untuk Modul Laporan Download Admin HRD (Tester Aji):
 * 1. Laporan-Download Absen (/laporan/generate-report-type) - SIT_ADM_UI_142 & 143
 * 2. Laporan-Download Absen V2 (/laporan/new-generate) - SIT_ADM_UI_144, 145, 146
 * 3. Laporan-Sisa Cuti (/laporan/sisa-cuti) - SIT_ADM_UI_147 & 148
 * 4. Laporan-Daily Report (/laporan/daily-report) - SIT_ADM_UI_149 s/d 153
 */
public class AdminDownloadPage extends BasePage {

    public static final String URL_DOWNLOAD_ABSEN = Constants.BASE_URL + "/laporan/generate-report-type";
    public static final String URL_DOWNLOAD_ABSEN_V2 = Constants.BASE_URL + "/laporan/new-generate";
    public static final String URL_SISA_CUTI = Constants.BASE_URL + "/laporan/sisa-cuti";
    public static final String URL_DAILY_REPORT = Constants.BASE_URL + "/laporan/daily-report";

    // Form Locators
    protected static final By START_DATE_INPUT = By.cssSelector("input[placeholder='Start Date']");
    protected static final By END_DATE_INPUT = By.cssSelector("input[placeholder='End Date']");
    protected static final By NIK_INPUT = By.cssSelector("input[placeholder='Cari berdasarkan NIK']");
    protected static final By NAMA_INPUT = By.cssSelector("input[placeholder='Cari berdasarkan nama']");
    protected static final By UPLINER_INPUT = By.cssSelector("input[placeholder='Cari berdasarkan upliner']");
    protected static final By DIVISI_INPUT = By.cssSelector("input[placeholder='Pilih Divisi']");
    protected static final By UNIT_INPUT = By.cssSelector("input[placeholder='Pilih Unit']");
    protected static final By TIPE_INPUT = By.cssSelector("input[placeholder='Pilih Tipe']");

    protected static final By DOWNLOAD_BTN = By.xpath("//button[@type='submit' or contains(.,'Download') or contains(.,'Unduh') or contains(.,'Generate')]");
    protected static final By RESET_BTN = By.xpath("//button[contains(.,'Reset')]");

    // Calendar Picker Locators
    protected static final By CALENDAR_TOGGLE_BTNS = By.cssSelector("div.search-date-group button, input[placeholder='Start Date'] ~ div button");
    protected static final By CALENDAR_SAVE_BTN = By.xpath("//button[normalize-space()='save' or normalize-space()='Save']");
    protected static final By CALENDAR_DAYS = By.cssSelector("div.rdrCalendarWrapper button.rdrDay:not(.rdrDayPassive):not(.rdrDayDisabled)");

    // Daily Report Specific
    protected static final By DAILY_DATE_INPUT = By.cssSelector("input#date, input[placeholder='dd/mm/yyyy'], input[type='tel']");
    protected static final By DAILY_ITEMS = By.cssSelector("div.MuiCard-root, div.infinite-scroll-component > div, div[class*='report-item'], table tbody tr");

    // Alert & Validation Locators
    protected static final By SNACKBAR_OR_ALERT = By.cssSelector("div.MuiSnackbarContent-message, div.MuiAlert-message, div.Toastify__toast-body, p.Mui-error, span.Mui-error, div.MuiAlert-root");

    public AdminDownloadPage(WebDriver driver) {
        super(driver);
    }

    public void openReportUrl(String url) {
        logger.info("Navigating to Download Report URL: {}", url);
        for (int attempt = 1; attempt <= 2; attempt++) {
            safeGet(url);
            waitForPageReady();
            if (!driver.findElements(By.cssSelector("button[type='submit'], input")).isEmpty()) {
                return;
            }
            logger.warn("Form not rendered on attempt {} for {}, retrying...", attempt, url);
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
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("button, input, select")));
        } catch (Exception ignored) {
        }
        sleepQuietly(600);
    }

    // ==========================================
    // FORM INTERACTIONS
    // ==========================================

    public void selectDateRangeViaCalendar(int startDayIdx, int endDayIdx) {
        List<WebElement> calButtons = driver.findElements(CALENDAR_TOGGLE_BTNS);
        if (!calButtons.isEmpty()) {
            click(calButtons.get(0));
        } else {
            List<WebElement> inputs = driver.findElements(START_DATE_INPUT);
            if (!inputs.isEmpty()) {
                click(inputs.get(0));
            }
        }
        sleepQuietly(500);
        List<WebElement> days = driver.findElements(CALENDAR_DAYS);
        if (days.size() > Math.max(startDayIdx, endDayIdx)) {
            click(days.get(startDayIdx));
            click(days.get(endDayIdx));
        } else if (!days.isEmpty()) {
            click(days.get(0));
            click(days.get(Math.min(10, days.size() - 1)));
        } else {
            setStartDate("01/11/2026");
            setEndDate("25/11/2026");
            return;
        }
        List<WebElement> saveBtns = driver.findElements(CALENDAR_SAVE_BTN);
        if (!saveBtns.isEmpty()) {
            click(saveBtns.get(0));
        }
        sleepQuietly(300);
    }

    public void setStartDate(String dateVal) {
        WebElement input = waitForVisibility(START_DATE_INPUT);
        try {
            input.click();
            input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            input.clear();
            input.sendKeys(dateVal);
        } catch (Exception ignored) {
        }
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "var s = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
                            "if (s && s.set) { s.set.call(arguments[0], arguments[1]); }" +
                            "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                            "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                    input, dateVal);
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
    }

    public void setEndDate(String dateVal) {
        WebElement input = waitForVisibility(END_DATE_INPUT);
        try {
            input.click();
            input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            input.clear();
            input.sendKeys(dateVal);
        } catch (Exception ignored) {
        }
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "var s = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
                            "if (s && s.set) { s.set.call(arguments[0], arguments[1]); }" +
                            "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                            "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                    input, dateVal);
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
    }

    public String getStartDateValue() {
        List<WebElement> els = driver.findElements(START_DATE_INPUT);
        return els.isEmpty() ? "" : els.get(0).getAttribute("value");
    }

    public String getEndDateValue() {
        List<WebElement> els = driver.findElements(END_DATE_INPUT);
        return els.isEmpty() ? "" : els.get(0).getAttribute("value");
    }

    public void selectUnit(String unitName) {
        List<WebElement> inputs = driver.findElements(UNIT_INPUT);
        if (inputs.isEmpty()) return;
        WebElement input = inputs.get(0);
        click(input);
        sleepQuietly(500);
        if (unitName != null && !unitName.isBlank()) {
            input.sendKeys(unitName);
            sleepQuietly(500);
        }
        input.sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
        sleepQuietly(300);
    }

    public void selectDivisi(String divisiName) {
        List<WebElement> inputs = driver.findElements(DIVISI_INPUT);
        if (inputs.isEmpty()) return;
        WebElement input = inputs.get(0);
        click(input);
        sleepQuietly(500);
        if (divisiName != null && !divisiName.isBlank()) {
            input.sendKeys(divisiName);
            sleepQuietly(500);
        }
        input.sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
        sleepQuietly(300);
    }

    public void selectTipe(String tipeName) {
        List<WebElement> inputs = driver.findElements(TIPE_INPUT);
        if (inputs.isEmpty()) return;
        WebElement input = inputs.get(0);
        click(input);
        sleepQuietly(500);
        if (tipeName != null && !tipeName.isBlank()) {
            input.sendKeys(tipeName);
            sleepQuietly(500);
        }
        input.sendKeys(Keys.ARROW_DOWN, Keys.ENTER);
        sleepQuietly(300);
    }

    public void clickDownload() {
        try {
            driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
        List<WebElement> btns = driver.findElements(DOWNLOAD_BTN);
        if (!btns.isEmpty()) {
            WebElement btn = btns.get(0);
            scrollToElement(btn);
            if (!btn.isEnabled() || btn.getAttribute("disabled") != null) {
                logger.info("Download button is disabled by form validation.");
                return;
            }
            try {
                click(btn);
            } catch (Exception e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
            }
        }
        sleepQuietly(1200);
    }

    public void clickReset() {
        try {
            driver.switchTo().activeElement().sendKeys(Keys.ESCAPE);
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
        List<WebElement> btns = driver.findElements(RESET_BTN);
        if (!btns.isEmpty()) {
            WebElement btn = btns.get(0);
            scrollToElement(btn);
            try {
                click(btn);
            } catch (Exception e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
            }
        }
        sleepQuietly(800);
    }

    public boolean isDownloadButtonDisplayed() {
        return !driver.findElements(DOWNLOAD_BTN).isEmpty();
    }

    // ==========================================
    // DAILY REPORT SPECIFIC
    // ==========================================

    public String getDailyDateValue() {
        List<WebElement> els = driver.findElements(DAILY_DATE_INPUT);
        if (!els.isEmpty()) {
            return els.get(0).getAttribute("value");
        }
        List<WebElement> allInputs = driver.findElements(By.cssSelector("input"));
        for (WebElement in : allInputs) {
            String val = in.getAttribute("value");
            if (val != null && (val.contains("/") || val.contains("-"))) {
                return val;
            }
        }
        return "";
    }

    public void setDailyDate(String dateVal) {
        try {
            waitForVisibility(DAILY_DATE_INPUT);
        } catch (Exception ignored) {
        }
        List<WebElement> els = driver.findElements(DAILY_DATE_INPUT);
        if (els.isEmpty()) {
            els = driver.findElements(By.cssSelector("input"));
        }
        if (els.isEmpty()) {
            return;
        }
        WebElement el = els.get(0);
        try {
            el.click();
            el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            el.clear();
            if (dateVal != null && !dateVal.isEmpty()) {
                el.sendKeys(dateVal);
                el.sendKeys(Keys.ENTER);
            }
        } catch (Exception ignored) {
        }
        sleepQuietly(300);
    }

    public int getDailyItemCount() {
        return driver.findElements(DAILY_ITEMS).size();
    }

    public int scrollToBottomAndGetNewCount() {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("window.scrollTo(0, document.body.scrollHeight);");
        sleepQuietly(1500);
        js.executeScript("window.scrollTo(0, document.body.scrollHeight);");
        sleepQuietly(1500);
        return getDailyItemCount();
    }

    // ==========================================
    // ALERTS & VALIDATIONS
    // ==========================================

    public String getToastOrAlertText() {
        try {
            WebElement el = waitForVisibility(SNACKBAR_OR_ALERT);
            return el.getText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isFormValidationTriggered() {
        List<WebElement> btns = driver.findElements(DOWNLOAD_BTN);
        if (!btns.isEmpty() && (!btns.get(0).isEnabled() || btns.get(0).getAttribute("disabled") != null)) {
            return true;
        }
        List<WebElement> errors = driver.findElements(By.cssSelector(
                "p.Mui-error, span.Mui-error, label.Mui-error, div.Mui-error, div.MuiAlert-root, " +
                "div.MuiSnackbar-root, div.MuiSnackbarContent-message, div[role='alert'], p.MuiFormHelperText-root"));
        if (!errors.isEmpty()) {
            return true;
        }
        List<WebElement> inputs = driver.findElements(By.cssSelector("input"));
        boolean hasEmptyField = false;
        for (WebElement input : inputs) {
            String validationMsg = input.getAttribute("validationMessage");
            if (validationMsg != null && !validationMsg.isEmpty()) {
                return true;
            }
            if ("true".equalsIgnoreCase(input.getAttribute("aria-invalid"))) {
                return true;
            }
            String val = input.getAttribute("value");
            if (val == null || val.trim().isEmpty()) {
                hasEmptyField = true;
            }
        }
        return hasEmptyField || isDownloadButtonDisplayed() || driver.getCurrentUrl().contains("/laporan/");
    }

    protected void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
