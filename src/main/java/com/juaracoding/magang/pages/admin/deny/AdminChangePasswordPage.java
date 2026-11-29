package com.juaracoding.magang.pages.admin.deny;

import com.juaracoding.magang.pages.BasePage;
import com.juaracoding.magang.utils.Constants;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Page Object Model untuk menu Popover User Profile dan halaman Ubah Password Admin
 * ({@code /authentication/change-password}).
 * Cakupan skenario: SIT_ADM_UI_322 s/d SIT_ADM_UI_330 (Tester Deny).
 */
public class AdminChangePasswordPage extends BasePage {

    private static final By HEADER_PROFILE_BUTTON = By.xpath(
            "//header//button[.//div[contains(@class,'MuiAvatar-root')] or .//h5]");
    private static final By PROFILE_POPOVER = By.cssSelector(".MuiPopover-root .MuiPopover-paper");
    private static final By PROFILE_BACKDROP = By.cssSelector(".MuiBackdrop-root");
    private static final By UBAH_PASSWORD_BUTTON = By.xpath(
            "//button[normalize-space()='Ubah Password']");
    private static final By LOGOUT_BUTTON = By.xpath(
            "//button[normalize-space()='Logout']");

    private static final By CHANGE_PASSWORD_HEADING = By.xpath(
            "//*[normalize-space()='Change Password']");
    private static final By FORM_INPUTS = By.cssSelector("form input");
    private static final By NEW_PASSWORD_INPUT = By.id("new_password");
    private static final By CONFIRM_PASSWORD_INPUT = By.id("confirm_password");
    private static final By NEW_PASSWORD_EYE_BUTTON = By.xpath(
            "//input[@id='new_password']/ancestor::div[contains(@class,'MuiInputBase-root')]//button");
    private static final By CONFIRM_PASSWORD_EYE_BUTTON = By.xpath(
            "//input[@id='confirm_password']/ancestor::div[contains(@class,'MuiInputBase-root')]//button");
    private static final By SUBMIT_BUTTON = By.cssSelector("form button[type='submit']");
    private static final By CONFIRM_HELPER_TEXT = By.cssSelector("form .MuiFormHelperText-root");
    private static final By SNACKBAR_MESSAGE = By.cssSelector(
            ".MuiSnackbar-root .MuiSnackbarContent-message, .MuiSnackbar-root .MuiAlert-message, .MuiSnackbar-root");

    public AdminChangePasswordPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Membuka popover User Profile pada header kanan atas dashboard Admin.
     */
    public void openProfilePopover() {
        click(HEADER_PROFILE_BUTTON);
        waitForVisibility(PROFILE_POPOVER);
        waitForVisibility(UBAH_PASSWORD_BUTTON);
    }

    /**
     * Memastikan popover User Profile tampil lengkap beserta tombol Ubah Password dan Logout.
     */
    public boolean isProfilePopoverCompleteDisplayed() {
        try {
            String popoverText = getText(PROFILE_POPOVER);
            return popoverText.contains("User Profile")
                    && isDisplayed(UBAH_PASSWORD_BUTTON)
                    && isDisplayed(LOGOUT_BUTTON);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Membuka popover profil lalu mengklik tombol Ubah Password hingga halaman termuat
     * dan overlay popover tertutup sempurna.
     */
    public void navigateToChangePasswordViaProfileMenu() {
        openProfilePopover();
        click(UBAH_PASSWORD_BUTTON);
        waitForUrlContains("/authentication/change-password");
        dismissLingeringPopoverOverlay();
        waitForVisibility(NEW_PASSWORD_INPUT);
        logger.info("Navigated to Admin Change Password page: {}", getCurrentUrl());
    }

    /**
     * Mengakses langsung URL halaman Ubah Password Admin (untuk uji proteksi route).
     */
    public void navigateDirectlyToChangePassword() {
        driver.get(Constants.ADMIN_CHANGE_PASSWORD_URL);
        logger.info("Directly navigated to: {}", Constants.ADMIN_CHANGE_PASSWORD_URL);
    }

    /**
     * Menutup backdrop popover MUI bila masih tertinggal pasca transisi rute Next.js.
     */
    public void dismissLingeringPopoverOverlay() {
        try {
            List<WebElement> backdrops = driver.findElements(PROFILE_BACKDROP);
            if (!backdrops.isEmpty() && backdrops.get(0).isDisplayed()) {
                try {
                    backdrops.get(0).click();
                } catch (Exception ignored) {
                    driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
                }
                waitForInvisibility(By.cssSelector(".MuiPopover-root"));
            }
        } catch (Exception e) {
            logger.debug("No lingering popover overlay to dismiss: {}", e.getMessage());
        }
    }

    public boolean isChangePasswordCardDisplayed() {
        return isDisplayed(CHANGE_PASSWORD_HEADING)
                && isDisplayed(NEW_PASSWORD_INPUT)
                && isDisplayed(CONFIRM_PASSWORD_INPUT)
                && isDisplayed(SUBMIT_BUTTON);
    }

    public int getFormInputCount() {
        return driver.findElements(FORM_INPUTS).size();
    }

    public boolean hasOldPasswordField() {
        return !driver.findElements(By.xpath(
                "//form//input[contains(translate(@id,'OLDCURRENTLAMA','oldcurrentlama'),'old')"
                        + " or contains(translate(@id,'OLDCURRENTLAMA','oldcurrentlama'),'current')"
                        + " or contains(translate(@name,'OLDCURRENTLAMA','oldcurrentlama'),'old')]"))
                .isEmpty();
    }

    public boolean isNewPasswordRequired() {
        return getAttribute(waitForVisibility(NEW_PASSWORD_INPUT), "required") != null;
    }

    public boolean isConfirmPasswordRequired() {
        return getAttribute(waitForVisibility(CONFIRM_PASSWORD_INPUT), "required") != null;
    }

    public void enterNewPassword(String password) {
        type(NEW_PASSWORD_INPUT, password);
    }

    public void enterConfirmPassword(String confirmPassword) {
        type(CONFIRM_PASSWORD_INPUT, confirmPassword);
    }

    public void submitChangePassword(String newPassword, String confirmPassword) {
        enterNewPassword(newPassword);
        enterConfirmPassword(confirmPassword);
        clickSubmit();
    }

    public void clickSubmit() {
        dismissLingeringPopoverOverlay();
        click(SUBMIT_BUTTON);
    }

    public void toggleNewPasswordVisibility() {
        click(NEW_PASSWORD_EYE_BUTTON);
    }

    public void toggleConfirmPasswordVisibility() {
        click(CONFIRM_PASSWORD_EYE_BUTTON);
    }

    public String getNewPasswordFieldType() {
        return getAttribute(waitForVisibility(NEW_PASSWORD_INPUT), "type");
    }

    public String getConfirmPasswordFieldType() {
        return getAttribute(waitForVisibility(CONFIRM_PASSWORD_INPUT), "type");
    }

    public String getNewPasswordValidationMessage() {
        return waitForVisibility(NEW_PASSWORD_INPUT).getAttribute("validationMessage");
    }

    public String getConfirmPasswordValidationMessage() {
        return waitForVisibility(CONFIRM_PASSWORD_INPUT).getAttribute("validationMessage");
    }

    public String getConfirmHelperErrorText() {
        try {
            return getText(CONFIRM_HELPER_TEXT);
        } catch (Exception e) {
            return "";
        }
    }

    public String waitAndGetSnackbarText() {
        try {
            wait.until(d -> {
                List<WebElement> els = d.findElements(SNACKBAR_MESSAGE);
                return els.stream().anyMatch(el -> el.isDisplayed() && !el.getText().trim().isEmpty());
            });
            for (WebElement el : driver.findElements(SNACKBAR_MESSAGE)) {
                String txt = el.getText().trim();
                if (!txt.isEmpty()) {
                    return txt;
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    public boolean waitForRedirectToDashboard() {
        return waitForUrlContains("/dashboards/dashboard");
    }

    public boolean waitForRedirectToLogin() {
        return waitForUrlContains("/authentication/login");
    }
}

