package com.juaracoding.magang.tests.admin.deny;

import com.juaracoding.magang.BaseTest;
import com.juaracoding.magang.api.helper.EmployeeApiHelper;
import com.juaracoding.magang.pages.admin.deny.AdminChangePasswordPage;
import com.juaracoding.magang.pages.admin.deny.AdminLoginPage;
import com.juaracoding.magang.reports.ExtentTestManager;
import com.juaracoding.magang.utils.Constants;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Automated Web UI Test Cases untuk Menu Profil & Ubah Password Admin HRD.
 * Cakupan Tester Deny: SIT_ADM_UI_322 s/d SIT_ADM_UI_330 (9 TCs).
 */
public class AdminChangePasswordTest extends BaseTest {

    private AdminLoginPage loginAsDefaultAdmin() {
        AdminLoginPage loginPage = new AdminLoginPage(getDriver());
        loginPage.navigateToLoginPage();
        loginPage.loginWithDefaultAdmin();
        Assert.assertTrue(loginPage.waitForRedirectToPending(),
                "Prasyarat login Admin harus berhasil masuk ke /dashboards/pending.");
        return loginPage;
    }

    private AdminChangePasswordPage openChangePasswordAsDefaultAdmin() {
        loginAsDefaultAdmin();
        AdminChangePasswordPage changePasswordPage = new AdminChangePasswordPage(getDriver());
        changePasswordPage.navigateToChangePasswordViaProfileMenu();
        return changePasswordPage;
    }

    private AdminChangePasswordPage openChangePasswordAsDisposableAdmin(
            EmployeeApiHelper.DisposableAdminAccount account
    ) {
        AdminLoginPage loginPage = new AdminLoginPage(getDriver());
        loginPage.navigateToLoginPage();
        loginPage.login(account.email(), account.initialPassword());
        Assert.assertTrue(loginPage.waitForRedirectToPending(),
                "Prasyarat login akun Admin disposable harus berhasil masuk ke /dashboards/pending.");

        AdminChangePasswordPage changePasswordPage = new AdminChangePasswordPage(getDriver());
        changePasswordPage.navigateToChangePasswordViaProfileMenu();
        return changePasswordPage;
    }

    @Test(priority = 322,
          description = "SIT_ADM_UI_322: Buka Popover User Profile di header kanan atas & navigasi 'Ubah Password' ke /authentication/change-password",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_322_OpenProfilePopoverAndNavigateToChangePassword() {
        loginAsDefaultAdmin();
        AdminChangePasswordPage page = new AdminChangePasswordPage(getDriver());

        page.openProfilePopover();
        Assert.assertTrue(page.isProfilePopoverCompleteDisplayed(),
                "Popover User Profile harus menampilkan info Admin serta tombol Ubah Password dan Logout.");

        page.navigateToChangePasswordViaProfileMenu();
        String currentUrl = page.getCurrentUrl();
        ExtentTestManager.logInfo("SIT_ADM_UI_322 - URL setelah klik Ubah Password: " + currentUrl);

        Assert.assertTrue(currentUrl.contains("/authentication/change-password"),
                "Klik tombol 'Ubah Password' harus mengarahkan ke /authentication/change-password. Aktual: " + currentUrl);
    }

    @Test(priority = 323,
          description = "SIT_ADM_UI_323: Verifikasi komponen form Change Password (2 field wajib tanpa Password Lama & tombol Submit)",
          groups = {"regression", "positive"})
    public void testSIT_ADM_UI_323_VerifyChangePasswordFormComponents() {
        AdminChangePasswordPage page = openChangePasswordAsDefaultAdmin();

        Assert.assertTrue(page.isChangePasswordCardDisplayed(),
                "Card Change Password, field #new_password, #confirm_password, dan tombol Submit harus tampil.");
        Assert.assertEquals(page.getFormInputCount(), 2,
                "Form Change Password Admin harus memiliki tepat 2 input (Password & Confirm Password).");
        Assert.assertFalse(page.hasOldPasswordField(),
                "Form Change Password Admin tidak menyediakan field Password Lama.");
        Assert.assertTrue(page.isNewPasswordRequired() && page.isConfirmPasswordRequired(),
                "Kedua field Password dan Confirm Password wajib bertanda required.");
    }

    @Test(priority = 324,
          description = "SIT_ADM_UI_324: Verifikasi fungsi kedua tombol ikon mata (Show/Hide Password) pada field Password & Confirm Password",
          groups = {"regression", "positive"})
    public void testSIT_ADM_UI_324_ShowHideBothPasswordFieldsToggle() {
        AdminChangePasswordPage page = openChangePasswordAsDefaultAdmin();
        page.enterNewPassword("TestEye123!");
        page.enterConfirmPassword("TestEye123!");

        Assert.assertEquals(page.getNewPasswordFieldType(), "password",
                "Field Password awalnya harus bertipe 'password'.");
        Assert.assertEquals(page.getConfirmPasswordFieldType(), "password",
                "Field Confirm Password awalnya harus bertipe 'password'.");

        page.toggleNewPasswordVisibility();
        page.toggleConfirmPasswordVisibility();
        Assert.assertEquals(page.getNewPasswordFieldType(), "text",
                "Setelah klik ikon mata ke-1, field Password harus berubah menjadi 'text'.");
        Assert.assertEquals(page.getConfirmPasswordFieldType(), "text",
                "Setelah klik ikon mata ke-1, field Confirm Password harus berubah menjadi 'text'.");

        page.toggleNewPasswordVisibility();
        page.toggleConfirmPasswordVisibility();
        Assert.assertEquals(page.getNewPasswordFieldType(), "password",
                "Setelah klik ikon mata ke-2, field Password harus kembali menjadi 'password'.");
        Assert.assertEquals(page.getConfirmPasswordFieldType(), "password",
                "Setelah klik ikon mata ke-2, field Confirm Password harus kembali menjadi 'password'.");
    }

    @Test(priority = 325,
          description = "SIT_ADM_UI_325: Submit form Ubah Password dengan seluruh field dikosongkan",
          groups = {"regression", "negative"})
    public void testSIT_ADM_UI_325_SubmitWithBothFieldsEmpty() {
        AdminChangePasswordPage page = openChangePasswordAsDefaultAdmin();
        page.clickSubmit();

        String newPwdValMsg = page.getNewPasswordValidationMessage();
        String confirmValMsg = page.getConfirmPasswordValidationMessage();
        ExtentTestManager.logInfo("ValidationMessage -> new_password=[" + newPwdValMsg
                + "], confirm_password=[" + confirmValMsg + "]");

        Assert.assertFalse((newPwdValMsg == null || newPwdValMsg.isEmpty())
                        && (confirmValMsg == null || confirmValMsg.isEmpty()),
                "Validasi HTML5 required harus menahan submit saat seluruh field kosong.");
        Assert.assertTrue(page.getCurrentUrl().contains("/authentication/change-password"),
                "URL harus tetap bertahan di /authentication/change-password.");
    }

    @Test(priority = 326,
          description = "SIT_ADM_UI_326: Submit form Ubah Password dengan hanya field Password terisi dan Confirm Password kosong",
          groups = {"regression", "negative"})
    public void testSIT_ADM_UI_326_SubmitWithEmptyConfirmPassword() {
        AdminChangePasswordPage page = openChangePasswordAsDefaultAdmin();
        page.enterNewPassword("ValidPass123!");
        page.clickSubmit();

        String confirmValMsg = page.getConfirmPasswordValidationMessage();
        ExtentTestManager.logInfo("ValidationMessage confirm_password=[" + confirmValMsg + "]");

        Assert.assertFalse(confirmValMsg == null || confirmValMsg.isEmpty(),
                "Validasi HTML5 required pada field Confirm Password harus menahan submit.");
        Assert.assertTrue(page.getCurrentUrl().contains("/authentication/change-password"),
                "URL harus tetap bertahan di /authentication/change-password.");
    }

    @Test(priority = 327,
          description = "SIT_ADM_UI_327: Submit form Ubah Password dengan Confirm Password tidak sama dengan Password baru",
          groups = {"regression", "negative"})
    public void testSIT_ADM_UI_327_SubmitWithMismatchedConfirmPassword() {
        AdminChangePasswordPage page = openChangePasswordAsDefaultAdmin();
        page.submitChangePassword("ValidPass123!", "Mismatch999!");

        String helperText = page.getConfirmHelperErrorText();
        ExtentTestManager.logInfo("Confirm Password helper error: [" + helperText + "]");

        Assert.assertTrue(helperText.contains("Maaf konfirmasi password tidak sama dengan password baru"),
                "Harus tampil pesan error mismatch yang sesuai. Aktual: [" + helperText + "]");
        Assert.assertTrue(page.getCurrentUrl().contains("/authentication/change-password"),
                "Saat password tidak cocok, halaman harus tetap di /authentication/change-password.");
    }

    @Test(priority = 328,
          description = "SIT_ADM_UI_328: Akses langsung URL /authentication/change-password tanpa sesi login Admin",
          groups = {"regression", "negative"})
    public void testSIT_ADM_UI_328_UnauthenticatedDirectAccessRedirectsToLogin() {
        AdminChangePasswordPage page = new AdminChangePasswordPage(getDriver());
        page.navigateDirectlyToChangePassword();

        boolean redirectedToLogin = page.waitForRedirectToLogin();
        String currentUrl = page.getCurrentUrl();
        ExtentTestManager.logInfo("URL akses langsung tanpa login: " + currentUrl);

        Assert.assertTrue(redirectedToLogin || currentUrl.contains("/authentication/login"),
                "Akses /authentication/change-password tanpa sesi login wajib diarahkan ke /authentication/login. Aktual: "
                        + currentUrl);
    }

    @Test(priority = 329,
          description = "SIT_ADM_UI_329: [E2E] Ubah password akun Admin sementara via UI /authentication/change-password & login ulang dengan password baru",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_UI_329_ChangePasswordSuccessAndReloginWithDisposableAdmin() {
        EmployeeApiHelper.DisposableAdminAccount tempAdmin =
                EmployeeApiHelper.createDisposableAdminAccount("ui.chgpass.ok");
        try {
            AdminChangePasswordPage page = openChangePasswordAsDisposableAdmin(tempAdmin);
            String newValidPassword = "ValidNew#" + System.currentTimeMillis();

            page.submitChangePassword(newValidPassword, newValidPassword);
            String snack = page.waitAndGetSnackbarText();
            boolean redirectedDashboard = page.waitForRedirectToDashboard();
            ExtentTestManager.logInfo("Snackbar=[" + snack + "], redirectedToDashboard=" + redirectedDashboard);

            Assert.assertTrue(snack.contains("Berhasil merubah Password"),
                    "Snackbar sukses 'Berhasil merubah Password' harus tampil. Aktual: [" + snack + "]");
            Assert.assertTrue(redirectedDashboard,
                    "Setelah berhasil ubah password harus diarahkan ke /dashboards/dashboard. URL aktual: "
                            + page.getCurrentUrl());

            // Logout dan login ulang menggunakan password baru
            AdminLoginPage loginPage = new AdminLoginPage(getDriver());
            loginPage.performLogout();
            Assert.assertTrue(loginPage.waitForRedirectToLogin(),
                    "Logout setelah ganti password harus kembali ke /authentication/login.");

            loginPage.login(tempAdmin.email(), newValidPassword);
            Assert.assertTrue(loginPage.waitForRedirectToPending(),
                    "Login ulang menggunakan password baru harus berhasil masuk ke /dashboards/pending.");
        } finally {
            EmployeeApiHelper.cleanupAdminRecordQuietly(Constants.API_USERS_ENDPOINT, tempAdmin.userId());
        }
    }

    @Test(priority = 330,
          description = "SIT_ADM_UI_330: [Known Defect] Submit Ubah Password dengan panjang karakter terlalu pendek ('123') yang cocok pada kedua field",
          groups = {"regression", "negative"})
    public void testSIT_ADM_UI_330_ShortPasswordRejectedKnownDefect() {
        EmployeeApiHelper.DisposableAdminAccount tempAdmin =
                EmployeeApiHelper.createDisposableAdminAccount("ui.chgpass.short");
        try {
            AdminChangePasswordPage page = openChangePasswordAsDisposableAdmin(tempAdmin);
            page.submitChangePassword("123", "123");

            String snack = page.waitAndGetSnackbarText();
            boolean redirectedDashboard = page.waitForRedirectToDashboard();
            ExtentTestManager.logInfo("Short password ('123') -> snack=[" + snack
                    + "], redirectedToDashboard=" + redirectedDashboard);

            Assert.assertFalse(snack.contains("Berhasil merubah Password") || redirectedDashboard,
                    "[KNOWN DEFECT] Form /authentication/change-password seharusnya menolak password 3 karakter ('123'); "
                            + "aktualnya frontend tidak memvalidasi minLength dan server menerima dengan Snackbar: ["
                            + snack + "]");
        } finally {
            EmployeeApiHelper.cleanupAdminRecordQuietly(Constants.API_USERS_ENDPOINT, tempAdmin.userId());
        }
    }
}

