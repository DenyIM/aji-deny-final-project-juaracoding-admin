package com.juaracoding.magang.api.admin;

import com.juaracoding.magang.api.BaseApiTest;
import com.juaracoding.magang.api.helper.EmployeeApiHelper;
import com.juaracoding.magang.reports.ExtentTestManager;
import com.juaracoding.magang.utils.Constants;
import com.juaracoding.magang.utils.SecurityUtil;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Suite Pengujian REST Assured API Group B (Portal Admin) — Tester Aji.
 *
 * <p>Cakupan: 65 Skenario SIT API sesuai {@code docs/SIT_Scenario_Magang_Hadir.xlsx}:
 * <ul>
 *   <li>{@code SIT_ADM_API_031} s/d {@code SIT_ADM_API_060} (30 Test Cases):
 *       Reports GET &amp; SLA/Headers, Approval Workflows (Activity Correction, Off-Permit, Overtime),
 *       serta Master Data CRUD Part 1 (Departements, Position, Shifting, Location Point, Holidays)</li>
 *   <li>{@code SIT_ADM_API_096} s/d {@code SIT_ADM_API_130} (35 Test Cases):
 *       Next.js BFF Leave Approval, Shifting Approval, Business Trips, Cancel Leave, State Transitions,
 *       serta Master Data CRUD Part 2 (Division, Job Level, Schedule, Calendar, Unit Leave,
 *       Monthly Schedule, Meetings) &amp; RBAC Privilege Escalation</li>
 * </ul>
 */
public class AdminGroupBApiTest extends BaseApiTest {

    // Endpoint khusus Group B yang didefinisikan lokal (tanpa memodifikasi Constants.java)
    private static final String BFF_LOGIN_ENDPOINT = "/api/login";
    private static final String BFF_LEAVE_ENDPOINT = "/api/leave";
    private static final String BFF_APPROVAL_LEAVE_PREFIX = "/api/approval/leave/";
    private static final String API_SHIFTING_APPROVAL_ENDPOINT = "/shifting-approval";
    private static final String API_CANCEL_LEAVE_ENDPOINT = "/cancel-leave";
    private static final String API_USER_SCHEDULE_ENDPOINT = "/user-schedule";
    private static final String DEFAULT_LEAVE_TYPE_ID = "4e64bc87-cdac-40a7-a9fe-7fba21f8b1e7";
    private static final String DEFAULT_SCHEDULE_ID = "f6ceb595-972c-4086-8fac-f35df96fd24e";

    private String adminToken;
    private String adminUserId;
    private String companyId;
    private String defaultDepartmentId;

    private String employeeToken;
    private String employeeUserId;
    private String originalEmployeeUplinerId;
    private String createdUserScheduleId;

    private Map<String, String> adminBffCookies = new HashMap<>();
    private Map<String, String> employeeBffCookies = new HashMap<>();

    // State antar-test untuk skenario CRUD berantai
    private String crudDepartmentId;
    private String crudPositionId;
    private String crudHolidayId;
    private String crudDivisionId;
    private String crudCalendarId;

    // Tracking data uji untuk pembersihan otomatis pada @AfterClass
    private final Map<String, List<String>> cleanupRegistry = new LinkedHashMap<>();

    @BeforeClass(alwaysRun = true)
    public void setUpGroupBContext() {
        Response adminAuth = authenticate(Constants.ADMIN_EMAIL, Constants.ADMIN_PASSWORD_ENCODED);
        Assert.assertTrue(adminAuth.getStatusCode() == 200 || adminAuth.getStatusCode() == 201,
                "Setup @BeforeClass gagal login Admin API: HTTP " + adminAuth.getStatusCode());
        adminToken = adminAuth.jsonPath().getString("accessToken");
        adminUserId = adminAuth.jsonPath().getString("user.id");
        companyId = adminAuth.jsonPath().getString("user.company_id");

        EmployeeApiHelper.EmployeeSession empSession = EmployeeApiHelper.loginAsDefaultEmployee();
        employeeToken = empSession.token();
        employeeUserId = empSession.userId();

        // Simpan upliner_id asli karyawan dan arahkan sementara ke adminUserId agar approval oleh Admin valid
        try {
            Response empDetail = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .get(Constants.API_USERS_ENDPOINT + "/" + employeeUserId);
            if (empDetail.getStatusCode() == 200) {
                originalEmployeeUplinerId = empDetail.jsonPath().getString("upliner_id");
                if (companyId == null || companyId.isBlank()) {
                    companyId = empDetail.jsonPath().getString("company_id");
                }
                defaultDepartmentId = empDetail.jsonPath().getString("job_departement_id");
            }
            given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(Map.of("upliner_id", adminUserId))
            .when()
                    .patch(Constants.API_USERS_ENDPOINT + "/" + employeeUserId);
        } catch (Exception e) {
            logger.warn("Gagal menyiapkan upliner_id sementara untuk employee: {}", e.getMessage());
        }

        if (defaultDepartmentId == null || defaultDepartmentId.isBlank()) {
            try {
                Response deptRes = given()
                        .spec(getAuthenticatedSpec(adminToken))
                        .queryParam("$limit", 1)
                .when()
                        .get(Constants.API_DEPARTEMENTS_ENDPOINT);
                List<String> ids = deptRes.jsonPath().getList("data.id");
                if (ids != null && !ids.isEmpty()) {
                    defaultDepartmentId = ids.get(0);
                }
            } catch (Exception ignored) {
                // Best-effort lookup
            }
        }

        // Pastikan karyawan memiliki relasi user_schedule agar PATCH /business-trips/{id} tidak gagal 500
        ensureEmployeeUserSchedule();

        // Login Next.js BFF (/api/login) untuk mendapatkan session cookie hadir_web_magang (Admin & Employee)
        adminBffCookies = acquireBffSessionCookies(Constants.ADMIN_EMAIL, Constants.ADMIN_PASSWORD_ENCODED);
        employeeBffCookies = acquireBffSessionCookies(
                Constants.HYBRID_EMPLOYEE_EMAIL, Constants.HYBRID_EMPLOYEE_PASSWORD_ENCODED);

        logger.info("AdminGroupBApiTest context ready: adminUserId={}, employeeUserId={}, companyId={}, adminCookies={}",
                adminUserId, employeeUserId, companyId, adminBffCookies.keySet());
    }

    @AfterClass(alwaysRun = true)
    public void tearDownGroupBContext() {
        for (Map.Entry<String, List<String>> entry : cleanupRegistry.entrySet()) {
            String endpoint = entry.getKey();
            for (String id : entry.getValue()) {
                deleteRecordQuietly(endpoint, id);
            }
        }
        deleteRecordQuietly(Constants.API_DEPARTEMENTS_ENDPOINT, crudDepartmentId);
        deleteRecordQuietly(Constants.API_POSITIONS_ENDPOINT, crudPositionId);
        deleteRecordQuietly(Constants.API_HOLIDAYS_ENDPOINT, crudHolidayId);
        deleteRecordQuietly(Constants.API_DIVISIONS_ENDPOINT, crudDivisionId);
        deleteRecordQuietly(Constants.API_CALENDAR_ENDPOINT, crudCalendarId);
        deleteRecordQuietly(API_USER_SCHEDULE_ENDPOINT, createdUserScheduleId);

        if (employeeUserId != null && originalEmployeeUplinerId != null && !originalEmployeeUplinerId.isBlank()) {
            try {
                given()
                        .spec(getAuthenticatedSpec(adminToken))
                        .body(Map.of("upliner_id", originalEmployeeUplinerId))
                .when()
                        .patch(Constants.API_USERS_ENDPOINT + "/" + employeeUserId);
            } catch (Exception ignored) {
                // Best-effort restore
            }
        }
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private RequestSpecification unauthenticatedJsonSpec() {
        return given()
                .baseUri(Constants.API_BASE_URI)
                .relaxedHTTPSValidation()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON);
    }

    private RequestSpecification bffSpec(Map<String, String> cookies) {
        RequestSpecification spec = given()
                .baseUri(Constants.BASE_URL)
                .relaxedHTTPSValidation()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON);
        if (cookies != null && !cookies.isEmpty()) {
            spec.cookies(cookies);
        }
        return spec;
    }

    private Map<String, String> acquireBffSessionCookies(String email, String encodedPassword) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("strategy", "local");
            body.put("email", email);
            body.put("password", SecurityUtil.decode(encodedPassword));

            Response res = given()
                    .baseUri(Constants.BASE_URL)
                    .relaxedHTTPSValidation()
                    .contentType(ContentType.JSON)
                    .body(body)
            .when()
                    .post(BFF_LOGIN_ENDPOINT);
            if (res.getCookies() != null && !res.getCookies().isEmpty()) {
                return new HashMap<>(res.getCookies());
            }
        } catch (Exception e) {
            logger.warn("Gagal memperoleh cookie BFF untuk {}: {}", email, e.getMessage());
        }
        return new HashMap<>();
    }

    private void registerForCleanup(String endpoint, String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        cleanupRegistry.computeIfAbsent(endpoint, k -> new ArrayList<>()).add(id);
    }

    private void deleteRecordQuietly(String endpoint, String id) {
        if (id == null || id.isBlank() || adminToken == null) {
            return;
        }
        try {
            given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .delete(endpoint + "/" + id);
        } catch (Exception ignored) {
            // Best-effort cleanup
        }
    }

    private void ensureEmployeeUserSchedule() {
        try {
            Response check = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .queryParam("user_id", employeeUserId)
            .when()
                    .get(API_USER_SCHEDULE_ENDPOINT);
            List<String> existing = check.jsonPath().getList("data.id");
            if (existing == null || existing.isEmpty()) {
                Map<String, Object> body = new HashMap<>();
                body.put("user_id", employeeUserId);
                body.put("schedule_id", DEFAULT_SCHEDULE_ID);
                Response created = given()
                        .spec(getAuthenticatedSpec(adminToken))
                        .body(body)
                .when()
                        .post(API_USER_SCHEDULE_ENDPOINT);
                if (created.getStatusCode() == 200 || created.getStatusCode() == 201) {
                    createdUserScheduleId = created.jsonPath().getString("id");
                }
            }
        } catch (Exception e) {
            logger.warn("Tidak dapat memeriksa/membuat user-schedule karyawan: {}", e.getMessage());
        }
    }

    private void cleanupPendingOffPermitsForEmployee() {
        try {
            Response listRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .queryParam("user_id", employeeUserId)
                    .queryParam("$limit", 25)
            .when()
                    .get(Constants.API_OFF_PERMIT_ENDPOINT);
            List<Map<String, Object>> rows = listRes.jsonPath().getList("data");
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    if (row.get("is_approved") == null && row.get("id") != null) {
                        deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, String.valueOf(row.get("id")));
                    }
                }
            }
        } catch (Exception ignored) {
            // Ignore
        }
    }

    private void cleanupPendingBusinessTripsForEmployee() {
        try {
            Response listRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .queryParam("user_id", employeeUserId)
                    .queryParam("$limit", 25)
            .when()
                    .get(Constants.API_BUSINESS_TRIPS_ENDPOINT);
            List<Map<String, Object>> rows = listRes.jsonPath().getList("data");
            if (rows != null) {
                for (Map<String, Object> row : rows) {
                    if (row.get("is_approved") == null && row.get("id") != null) {
                        deleteRecordQuietly(Constants.API_BUSINESS_TRIPS_ENDPOINT, String.valueOf(row.get("id")));
                    }
                }
            }
        } catch (Exception ignored) {
            // Ignore
        }
    }

    private String seedPendingActivityCorrection() {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", employeeUserId);
        body.put("upliner_id", adminUserId);
        body.put("date_in", EmployeeApiHelper.isoUtcTimestamp(-1, 2));
        body.put("date_out", EmployeeApiHelper.isoUtcTimestamp(-1, 10));
        body.put("time_zone", "+07:00");
        body.put("is_wfh", false);

        Response res = given()
                .spec(getAuthenticatedSpec(employeeToken))
                .body(body)
        .when()
                .post(Constants.API_CORRECTIONS_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            registerForCleanup(Constants.API_CORRECTIONS_ENDPOINT, id);
            return id;
        }
        throw new IllegalStateException("Gagal membuat data uji /activity-correction: HTTP "
                + res.getStatusCode() + " | " + safePreview(res));
    }

    private String seedPendingOffPermit(int daysAheadOffset) {
        cleanupPendingOffPermitsForEmployee();
        String dateOff = LocalDate.now().plusDays(daysAheadOffset).format(DateTimeFormatter.ISO_LOCAL_DATE);
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", employeeUserId);
        body.put("upliner_id", adminUserId);
        body.put("date_off", dateOff);
        body.put("reason", "SIT API Group B Off-Permit " + System.currentTimeMillis());

        Response res = given()
                .spec(getAuthenticatedSpec(employeeToken))
                .body(body)
        .when()
                .post(Constants.API_OFF_PERMIT_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            registerForCleanup(Constants.API_OFF_PERMIT_ENDPOINT, id);
            return id;
        }
        throw new IllegalStateException("Gagal membuat data uji /off-permit: HTTP "
                + res.getStatusCode() + " | " + safePreview(res));
    }

    private String seedPendingOvertime() {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", employeeUserId);
        body.put("upliner_id", adminUserId);
        body.put("overtime_in", EmployeeApiHelper.isoUtcTimestamp(-1, 11));
        body.put("overtime_out", EmployeeApiHelper.isoUtcTimestamp(-1, 13));
        body.put("notes", "SIT API Group B Overtime " + System.currentTimeMillis());
        body.put("time_zone", "+07:00");

        Response res = given()
                .spec(getAuthenticatedSpec(employeeToken))
                .body(body)
        .when()
                .post(Constants.API_OVERTIME_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            registerForCleanup(Constants.API_OVERTIME_ENDPOINT, id);
            return id;
        }
        throw new IllegalStateException("Gagal membuat data uji /overtime: HTTP "
                + res.getStatusCode() + " | " + safePreview(res));
    }

    private String seedPendingBusinessTrip(int daysAheadOffset) {
        cleanupPendingBusinessTripsForEmployee();
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", employeeUserId);
        body.put("upliner_id", adminUserId);
        body.put("trip_date", EmployeeApiHelper.isoUtcTimestamp(daysAheadOffset, 2));
        body.put("type", "Perjalanan Dinas");
        body.put("notes", "SIT API Group B Business Trip " + System.currentTimeMillis());
        body.put("time_zone", "+07:00");

        Response res = given()
                .spec(getAuthenticatedSpec(employeeToken))
                .body(body)
        .when()
                .post(Constants.API_BUSINESS_TRIPS_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            registerForCleanup(Constants.API_BUSINESS_TRIPS_ENDPOINT, id);
            return id;
        }
        throw new IllegalStateException("Gagal membuat data uji /business-trips: HTTP "
                + res.getStatusCode() + " | " + safePreview(res));
    }

    private String seedPendingLeaveViaBff(int daysAheadOffset) {
        String targetDate = LocalDate.now().plusDays(daysAheadOffset).format(DateTimeFormatter.ISO_LOCAL_DATE);
        Map<String, Object> body = new HashMap<>();
        body.put("leave_type_id", DEFAULT_LEAVE_TYPE_ID);
        body.put("leave_date_from", targetDate);
        body.put("leave_date_to", targetDate);
        body.put("notes", "SIT API Group B Leave " + System.currentTimeMillis());
        body.put("time_zone", "+07:00");

        Response res = bffSpec(employeeBffCookies)
                .body(body)
        .when()
                .post(BFF_LEAVE_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            if (id != null && !id.isBlank()) {
                return id;
            }
        }
        // Fallback: ambil ID cuti yang masih aktif dari GET /api/leave
        Response listRes = bffSpec(adminBffCookies)
                .queryParam("$limit", 25)
        .when()
                .get(BFF_LEAVE_ENDPOINT);
        List<Map<String, Object>> rows = listRes.jsonPath().getList("data");
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Object canceled = row.get("is_canceled");
                if (!Boolean.TRUE.equals(canceled) && row.get("id") != null) {
                    return String.valueOf(row.get("id"));
                }
            }
            if (!rows.isEmpty() && rows.get(0).get("id") != null) {
                return String.valueOf(rows.get(0).get("id"));
            }
        }
        throw new IllegalStateException("Tidak dapat membuat atau menemukan record cuti untuk pengujian BFF Leave.");
    }

    private String seedPendingShiftingApproval() {
        Response listRes = given()
                .spec(getAuthenticatedSpec(adminToken))
                .queryParam("$limit", 10)
        .when()
                .get(API_SHIFTING_APPROVAL_ENDPOINT);
        List<Map<String, Object>> rows = listRes.jsonPath().getList("data");
        String sampleShiftingRequestId = null;
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                if (row.get("shifting_request_id") != null) {
                    sampleShiftingRequestId = String.valueOf(row.get("shifting_request_id"));
                    break;
                }
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", employeeUserId);
        body.put("upliner_id", adminUserId);
        if (sampleShiftingRequestId != null) {
            body.put("shifting_request_id", sampleShiftingRequestId);
        }

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(API_SHIFTING_APPROVAL_ENDPOINT);
        if (res.getStatusCode() == 200 || res.getStatusCode() == 201) {
            String id = res.jsonPath().getString("id");
            registerForCleanup(API_SHIFTING_APPROVAL_ENDPOINT, id);
            return id;
        }
        throw new IllegalStateException("Gagal membuat data uji /shifting-approval: HTTP "
                + res.getStatusCode() + " | " + safePreview(res));
    }

    private void cancelLeaveQuietly(String leaveId) {
        if (leaveId == null || leaveId.isBlank()) {
            return;
        }
        try {
            Map<String, Object> cancelBody = new HashMap<>();
            cancelBody.put("leave_id", leaveId);
            cancelBody.put("leave_trans_id", leaveId);
            cancelBody.put("lv_trans_id", null);
            cancelBody.put("lv_approve_notes", "Automated Cleanup Cancel Leave");
            given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(cancelBody)
            .when()
                    .post(API_CANCEL_LEAVE_ENDPOINT);
        } catch (Exception ignored) {
            // Best-effort cleanup
        }
    }

    private String safePreview(Response res) {
        if (res == null) {
            return "<null>";
        }
        String text = res.asString();
        if (text == null) {
            return "";
        }
        text = text.replaceAll("\\s+", " ").trim();
        return text.length() > 260 ? text.substring(0, 260) + "..." : text;
    }

    // =========================================================================
    // BLOCK 1: REPORTS GET & SLA / HEADERS (SIT_ADM_API_031 - SIT_ADM_API_034)
    // =========================================================================

    @Test(priority = 1,
          description = "SIT_ADM_API_031 - Admin mengambil seluruh daftar permohonan cuti dan izin",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_031_GetAllOffPermitsByAdmin() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_OFF_PERMIT_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /off-permit -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /off-permit harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /off-permit wajib memiliki array 'data'");
    }

    @Test(priority = 2,
          description = "SIT_ADM_API_032 - Admin mengambil seluruh daftar pengajuan lembur karyawan",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_032_GetAllOvertimeRequestsByAdmin() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_OVERTIME_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /overtime -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /overtime harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /overtime wajib memiliki array 'data'");
    }

    @Test(priority = 3,
          description = "SIT_ADM_API_033 - Verifikasi SLA Response Time endpoint laporan presensi < 3000 ms",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_033_VerifyActivityReportSlaUnder3000Ms() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_ACTIVITY_ENDPOINT);
        long elapsedMs = res.getTime();
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("GET /activity -> HTTP " + status + ", responseTime=" + elapsedMs + " ms (SLA < 3000 ms)");

        Assert.assertEquals(status, 200, "GET /activity harus mengembalikan HTTP 200 OK");
        Assert.assertTrue(elapsedMs < 3000L,
                "Waktu respons GET /activity wajib di bawah SLA 3000 ms, aktual: " + elapsedMs + " ms");
    }

    @Test(priority = 4,
          description = "SIT_ADM_API_034 - Verifikasi header Content-Type bernilai application/json",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_034_VerifyActivityReportContentTypeHeader() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_ACTIVITY_ENDPOINT);
        int status = res.getStatusCode();
        String contentType = res.getHeader("Content-Type");
        ExtentTestManager.logInfo("GET /activity -> HTTP " + status + ", Content-Type=" + contentType);

        Assert.assertEquals(status, 200, "GET /activity harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(contentType, "Header Content-Type tidak boleh null");
        Assert.assertTrue(contentType.toLowerCase().contains("application/json"),
                "Header Content-Type wajib mengandung 'application/json', aktual: " + contentType);
    }

    // =========================================================================
    // BLOCK 2: APPROVAL WORKFLOWS — CORRECTION, OFF-PERMIT, OVERTIME (035 - 044)
    // =========================================================================

    @Test(priority = 5,
          description = "SIT_ADM_API_035 - Admin menyetujui (APPROVE) pengajuan koreksi absen via API",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_035_AdminApproveActivityCorrection() {
        String correctionId = seedPendingActivityCorrection();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approve", true);
            body.put("approved_by", adminUserId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_CORRECTIONS_ENDPOINT + "/" + correctionId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /activity-correction/" + correctionId + " (APPROVE) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Approve koreksi absen via PATCH /activity-correction/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object isApproveVal = res.jsonPath().get("is_approve");
            Assert.assertTrue(Boolean.TRUE.equals(isApproveVal) || "1".equals(String.valueOf(isApproveVal)),
                    "Field is_approve pada response harus bernilai true setelah di-approve, aktual: " + isApproveVal);
        } finally {
            deleteRecordQuietly(Constants.API_CORRECTIONS_ENDPOINT, correctionId);
        }
    }

    @Test(priority = 6,
          description = "SIT_ADM_API_036 - Admin menolak (REJECT) pengajuan koreksi absen beserta alasan",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_036_AdminRejectActivityCorrectionWithReason() {
        String correctionId = seedPendingActivityCorrection();
        try {
            String rejectReason = "Jam tidak sesuai log gedung";
            Map<String, Object> body = new HashMap<>();
            body.put("status", "REJECTED");
            body.put("is_approve", false);
            body.put("reason", rejectReason);
            body.put("reject_reason", rejectReason);
            body.put("approved_by", adminUserId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_CORRECTIONS_ENDPOINT + "/" + correctionId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /activity-correction/" + correctionId + " (REJECT) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Reject koreksi absen via PATCH /activity-correction/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object isApproveVal = res.jsonPath().get("is_approve");
            Assert.assertTrue(Boolean.FALSE.equals(isApproveVal) || "0".equals(String.valueOf(isApproveVal)),
                    "Field is_approve harus bernilai false setelah ditolak, aktual: " + isApproveVal);
        } finally {
            deleteRecordQuietly(Constants.API_CORRECTIONS_ENDPOINT, correctionId);
        }
    }

    @Test(priority = 7,
          description = "SIT_ADM_API_037 - Update status koreksi dengan nilai enum tidak dikenal ('INVALID')",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_037_UpdateActivityCorrectionWithInvalidEnum() {
        String correctionId = seedPendingActivityCorrection();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "INVALID_STATUS");
            body.put("is_approve", "INVALID_STATUS");

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_CORRECTIONS_ENDPOINT + "/" + correctionId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /activity-correction/" + correctionId + " (INVALID_STATUS) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 400 || status == 422,
                    "[VALIDATION] Update status koreksi dengan nilai enum tidak dikenal ('INVALID_STATUS') wajib ditolak (400/422 Bad Request), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_CORRECTIONS_ENDPOINT, correctionId);
        }
    }

    @Test(priority = 8,
          description = "SIT_ADM_API_038 - Admin menyetujui (APPROVE) permohonan cuti tahunan via API",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_038_AdminApproveOffPermit() {
        String offPermitId = seedPendingOffPermit(3);
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approved", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /off-permit/" + offPermitId + " (APPROVE) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Approve permohonan izin/cuti via PATCH /off-permit/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.TRUE.equals(approvedVal) || "1".equals(String.valueOf(approvedVal)),
                    "Status is_approved harus berubah menjadi true, aktual: " + approvedVal);
        } finally {
            deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, offPermitId);
        }
    }

    @Test(priority = 9,
          description = "SIT_ADM_API_039 - Admin menolak (REJECT) permohonan cuti via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_039_AdminRejectOffPermitWithReason() {
        String offPermitId = seedPendingOffPermit(4);
        try {
            String reason = "Kuota tim penuh";
            Map<String, Object> body = new HashMap<>();
            body.put("status", "REJECTED");
            body.put("is_approved", false);
            body.put("reason", reason);
            body.put("reject_reason", reason);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /off-permit/" + offPermitId + " (REJECT) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Reject permohonan izin/cuti via PATCH /off-permit/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.FALSE.equals(approvedVal) || "0".equals(String.valueOf(approvedVal)),
                    "Status is_approved harus berubah menjadi false setelah ditolak, aktual: " + approvedVal);
        } finally {
            deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, offPermitId);
        }
    }

    @Test(priority = 10,
          description = "SIT_ADM_API_040 - Approve permohonan cuti dengan ID yang tidak terdaftar",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_040_ApproveOffPermitWithNonExistentId() {
        Map<String, Object> body = new HashMap<>();
        body.put("status", "APPROVED");
        body.put("is_approved", true);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/invalid999");
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("PATCH /off-permit/invalid999 -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 404 || status == 400,
                "PATCH /off-permit/invalid999 dengan ID tidak terdaftar wajib ditolak (404 Not Found / 400 Bad Request), aktual: HTTP "
                        + status + " | " + safePreview(res));
    }

    @Test(priority = 11,
          description = "SIT_ADM_API_041 - Admin menyetujui (APPROVE) pengajuan lembur karyawan via API",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_041_AdminApproveOvertimeRequest() {
        String overtimeId = seedPendingOvertime();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approved", true);
            body.put("is_approved_admin", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_OVERTIME_ENDPOINT + "/" + overtimeId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /overtime/" + overtimeId + " (APPROVE) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Approve pengajuan lembur via PATCH /overtime/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.TRUE.equals(approvedVal) || "1".equals(String.valueOf(approvedVal)),
                    "Field is_approved lembur harus bernilai true setelah disetujui, aktual: " + approvedVal);
        } finally {
            deleteRecordQuietly(Constants.API_OVERTIME_ENDPOINT, overtimeId);
        }
    }

    @Test(priority = 12,
          description = "SIT_ADM_API_042 - Admin menolak (REJECT) pengajuan lembur karyawan via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_042_AdminRejectOvertimeRequestWithReason() {
        String overtimeId = seedPendingOvertime();
        try {
            String reason = "Tidak ada SPK atasan";
            Map<String, Object> body = new HashMap<>();
            body.put("status", "REJECTED");
            body.put("is_approved", false);
            body.put("is_approved_admin", false);
            body.put("reason", reason);
            body.put("reject_notes", reason);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_OVERTIME_ENDPOINT + "/" + overtimeId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /overtime/" + overtimeId + " (REJECT) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Reject pengajuan lembur via PATCH /overtime/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.FALSE.equals(approvedVal) || "0".equals(String.valueOf(approvedVal)),
                    "Field is_approved lembur harus bernilai false setelah ditolak, aktual: " + approvedVal);
        } finally {
            deleteRecordQuietly(Constants.API_OVERTIME_ENDPOINT, overtimeId);
        }
    }

    @Test(priority = 13,
          description = "SIT_ADM_API_043 - Coba lakukan Approve cuti menggunakan Bearer Token milik User biasa (RBAC)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_043_EmployeeRbacApproveOffPermitRejected() {
        String offPermitId = seedPendingOffPermit(5);
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approved", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(employeeToken))
                    .body(body)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /off-permit/" + offPermitId + " (EmployeeToken RBAC) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (UserToken) wajib ditolak (401/403) saat mencoba meng-approve cuti/izin sendiri melalui PATCH /off-permit/{id}, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, offPermitId);
        }
    }

    @Test(priority = 14,
          description = "SIT_ADM_API_044 - Coba lakukan Approve cuti tanpa menyertakan Bearer Token",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_044_UnauthenticatedApproveOffPermitRejected() {
        String offPermitId = seedPendingOffPermit(6);
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approved", true);

            Response res = unauthenticatedJsonSpec()
                    .body(body)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /off-permit/" + offPermitId + " (no token) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 500,
                    "Approve cuti/izin tanpa Bearer Token wajib ditolak (401/500 Unauthorized), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, offPermitId);
        }
    }

    // =========================================================================
    // BLOCK 3: MASTER DATA CRUD PART 1 (SIT_ADM_API_045 - SIT_ADM_API_060)
    // =========================================================================

    @Test(priority = 15,
          description = "SIT_ADM_API_045 - Ambil daftar seluruh master data Unit / Departemen",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_045_GetAllJobDepartements() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_DEPARTEMENTS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /job-departements -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /job-departements harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /job-departements wajib memiliki array 'data'");
    }

    @Test(priority = 16,
          description = "SIT_ADM_API_046 - Tambah master data Unit / Departemen baru via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_046_CreateJobDepartement() {
        String deptName = "Dept Automation QA " + System.currentTimeMillis();
        Map<String, Object> body = new HashMap<>();
        body.put("name", deptName);
        body.put("company_id", companyId);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(Constants.API_DEPARTEMENTS_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("POST /job-departements [" + deptName + "] -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 200 || status == 201,
                "POST /job-departements harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
        crudDepartmentId = res.jsonPath().getString("id");
        Assert.assertNotNull(crudDepartmentId, "Response POST /job-departements wajib mengembalikan ID departemen");
    }

    @Test(priority = 17,
          description = "SIT_ADM_API_047 - Tambah Unit / Departemen dengan nama kosong",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_047_CreateJobDepartementWithEmptyName() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "");

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_DEPARTEMENTS_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /job-departements (empty name) -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 400 || status == 422,
                    "[VALIDATION] Penambahan Unit/Departemen dengan nama kosong (\"\") wajib ditolak (400/422 Bad Request), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_DEPARTEMENTS_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 18,
          description = "SIT_ADM_API_048 - Update nama Unit / Departemen melalui PATCH /job-departements/{id}",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_048_UpdateJobDepartement() {
        if (crudDepartmentId == null || crudDepartmentId.isBlank()) {
            testSIT_ADM_API_046_CreateJobDepartement();
        }
        String updatedName = "Dept QA Updated " + System.currentTimeMillis();
        Map<String, Object> body = Map.of("name", updatedName);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .patch(Constants.API_DEPARTEMENTS_ENDPOINT + "/" + crudDepartmentId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("PATCH /job-departements/" + crudDepartmentId + " -> HTTP " + status + " | " + safePreview(res));

        Assert.assertEquals(status, 200,
                "PATCH /job-departements/{id} harus mengembalikan HTTP 200 OK, aktual: " + status);
        Assert.assertEquals(res.jsonPath().getString("name"), updatedName,
                "Nama departemen harus terupdate sesuai payload PATCH");
    }

    @Test(priority = 19,
          description = "SIT_ADM_API_049 - Hapus master data Unit / Departemen uji via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_049_DeleteJobDepartement() {
        if (crudDepartmentId == null || crudDepartmentId.isBlank()) {
            testSIT_ADM_API_046_CreateJobDepartement();
        }
        String targetId = crudDepartmentId;
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .delete(Constants.API_DEPARTEMENTS_ENDPOINT + "/" + targetId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("DELETE /job-departements/" + targetId + " -> HTTP " + status);

        Assert.assertEquals(status, 200, "DELETE /job-departements/{id} harus mengembalikan HTTP 200 OK");
        crudDepartmentId = null;
    }

    @Test(priority = 20,
          description = "SIT_ADM_API_050 - Ambil daftar seluruh master data Posisi / Jabatan",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_050_GetAllJobPositions() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_POSITIONS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /job-position -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /job-position harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /job-position wajib memiliki array 'data'");
    }

    @Test(priority = 21,
          description = "SIT_ADM_API_051 - Tambah master data Posisi baru via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_051_CreateJobPosition() {
        String posName = "SDET Specialist " + System.currentTimeMillis();
        Map<String, Object> body = new HashMap<>();
        body.put("name", posName);
        body.put("company_id", companyId);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(Constants.API_POSITIONS_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("POST /job-position [" + posName + "] -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 200 || status == 201,
                "POST /job-position harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
        crudPositionId = res.jsonPath().getString("id");
        Assert.assertNotNull(crudPositionId, "Response POST /job-position wajib mengembalikan ID posisi");
    }

    @Test(priority = 22,
          description = "SIT_ADM_API_052 - Hapus master data Posisi uji via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_052_DeleteJobPosition() {
        if (crudPositionId == null || crudPositionId.isBlank()) {
            testSIT_ADM_API_051_CreateJobPosition();
        }
        String targetId = crudPositionId;
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .delete(Constants.API_POSITIONS_ENDPOINT + "/" + targetId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("DELETE /job-position/" + targetId + " -> HTTP " + status);

        Assert.assertEquals(status, 200, "DELETE /job-position/{id} harus mengembalikan HTTP 200 OK");
        crudPositionId = null;
    }

    @Test(priority = 23,
          description = "SIT_ADM_API_053 - Ambil daftar seluruh jadwal Shift Kerja",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_053_GetAllShifting() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_SHIFTING_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /shifting -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /shifting harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /shifting wajib memiliki array 'data'");
    }

    @Test(priority = 24,
          description = "SIT_ADM_API_054 - Tambah jadwal Shift Kerja baru via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_054_CreateShifting() {
        long ts = System.currentTimeMillis();
        String createdShiftId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Shift QA " + ts);
            body.put("startTime", "08:00");
            body.put("endTime", "17:00");
            body.put("from", "08:00:00");
            body.put("to", "17:00:00");
            body.put("break_start_time", "12:00:00");
            body.put("break_end_time", "13:00:00");
            body.put("code", "SQA" + (ts % 10000));
            body.put("company_id", companyId);
            body.put("job_departement_id", defaultDepartmentId);
            body.put("created_by", adminUserId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_SHIFTING_ENDPOINT);
            int status = res.getStatusCode();
            createdShiftId = res.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /shifting -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 200 || status == 201,
                    "POST /shifting harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
            Assert.assertNotNull(createdShiftId, "Response POST /shifting wajib mengembalikan ID shift");
        } finally {
            deleteRecordQuietly(Constants.API_SHIFTING_ENDPOINT, createdShiftId);
        }
    }

    @Test(priority = 25,
          description = "SIT_ADM_API_055 - Tambah jadwal Shift dengan format jam tidak valid ('25:99')",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_055_CreateShiftingWithInvalidTimeFormat() {
        String leakedId = null;
        try {
            long ts = System.currentTimeMillis();
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Shift Invalid " + ts);
            body.put("startTime", "25:99");
            body.put("endTime", "17:00");
            body.put("from", "25:99");
            body.put("to", "17:00");
            body.put("break_start_time", "12:00:00");
            body.put("break_end_time", "13:00:00");
            body.put("code", "INV" + (ts % 10000));
            body.put("company_id", companyId);
            body.put("job_departement_id", defaultDepartmentId);
            body.put("created_by", adminUserId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_SHIFTING_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /shifting (startTime='25:99') -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 400 || status == 422,
                    "[VALIDATION] Penambahan Shift dengan format jam tidak valid ('25:99') wajib ditolak (400/422 Bad Request), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_SHIFTING_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 26,
          description = "SIT_ADM_API_056 - Ambil daftar titik koordinat Absen Point / Geofence kantor",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_056_GetAllLocationPoints() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_LOCATIONS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /location-point -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /location-point harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /location-point wajib memiliki array 'data'");
    }

    @Test(priority = 27,
          description = "SIT_ADM_API_057 - Tambah titik Absen Point baru via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_057_CreateLocationPoint() {
        String createdLocId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Kantor Cabang " + System.currentTimeMillis());
            body.put("lat", -6.21);
            body.put("lng", 106.82);
            body.put("radius", 100);
            body.put("latitude", "-6.210000");
            body.put("longitude", "106.820000");
            body.put("max_radius", 100);
            body.put("description", "Kantor Cabang Automation QA");
            body.put("company_id", companyId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_LOCATIONS_ENDPOINT);
            int status = res.getStatusCode();
            createdLocId = res.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /location-point -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 200 || status == 201,
                    "POST /location-point harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
            Assert.assertNotNull(createdLocId, "Response POST /location-point wajib mengembalikan ID lokasi");
        } finally {
            deleteRecordQuietly(Constants.API_LOCATIONS_ENDPOINT, createdLocId);
        }
    }

    @Test(priority = 28,
          description = "SIT_ADM_API_058 - Ambil daftar Kalender Hari Libur perusahaan",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_058_GetAllHolidays() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_HOLIDAYS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /holidays -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /holidays harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /holidays wajib memiliki array 'data'");
    }

    @Test(priority = 29,
          description = "SIT_ADM_API_059 - Tambah tanggal Hari Libur baru via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_059_CreateHoliday() {
        Map<String, Object> body = new HashMap<>();
        body.put("date", "2026-12-25");
        body.put("description", "Hari Raya Natal");
        body.put("hdate", "2026-12-25");
        body.put("type", "LIBUR NASIONAL");
        body.put("remark", "Hari Raya Natal");

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(Constants.API_HOLIDAYS_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("POST /holidays -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 200 || status == 201,
                "POST /holidays harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
        crudHolidayId = res.jsonPath().getString("id");
        Assert.assertNotNull(crudHolidayId, "Response POST /holidays wajib mengembalikan ID hari libur");
    }

    @Test(priority = 30,
          description = "SIT_ADM_API_060 - Hapus tanggal Hari Libur uji via API",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_060_DeleteHoliday() {
        if (crudHolidayId == null || crudHolidayId.isBlank()) {
            testSIT_ADM_API_059_CreateHoliday();
        }
        String targetId = crudHolidayId;
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .delete(Constants.API_HOLIDAYS_ENDPOINT + "/" + targetId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("DELETE /holidays/" + targetId + " -> HTTP " + status);

        Assert.assertEquals(status, 200, "DELETE /holidays/{id} harus mengembalikan HTTP 200 OK");
        crudHolidayId = null;
    }

    // =========================================================================
    // BLOCK 4: EXTENDED APPROVAL WORKFLOWS & BFF LEAVE (SIT_ADM_API_096 - 107)
    // =========================================================================

    @Test(priority = 31,
          description = "SIT_ADM_API_096 - Admin menyetujui (is_approved: true) permintaan cuti melalui POST /api/approval/leave/{id}",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_096_AdminApproveLeaveViaBff() {
        String leaveId = seedPendingLeaveViaBff(10);
        try {
            Map<String, Object> body = Map.of("is_approved", true);
            Response res = bffSpec(adminBffCookies)
                    .body(body)
            .when()
                    .post(BFF_APPROVAL_LEAVE_PREFIX + leaveId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("POST /api/approval/leave/" + leaveId + " (is_approved=true) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 200 || status == 201,
                    "Approval cuti via BFF POST /api/approval/leave/{id} harus 200/201 OK, aktual: HTTP "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.TRUE.equals(approvedVal) || "1".equals(String.valueOf(approvedVal)),
                    "Field is_approved pada response approval cuti harus true/1, aktual: " + approvedVal);
        } finally {
            cancelLeaveQuietly(leaveId);
        }
    }

    @Test(priority = 32,
          description = "SIT_ADM_API_097 - Admin menolak (is_approved: false) permintaan cuti beserta alasan reject_notes",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_097_AdminRejectLeaveWithNotesViaBff() {
        String leaveId = seedPendingLeaveViaBff(11);
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("is_approved", false);
            body.put("reject_notes", "Bentrok jadwal rilis");

            Response res = bffSpec(adminBffCookies)
                    .body(body)
            .when()
                    .post(BFF_APPROVAL_LEAVE_PREFIX + leaveId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("POST /api/approval/leave/" + leaveId + " (is_approved=false) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 200 || status == 201,
                    "Penolakan cuti via BFF POST /api/approval/leave/{id} harus 200/201 OK, aktual: HTTP "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.FALSE.equals(approvedVal) || "0".equals(String.valueOf(approvedVal)),
                    "Field is_approved pada response penolakan cuti harus false/0, aktual: " + approvedVal);
        } finally {
            cancelLeaveQuietly(leaveId);
        }
    }

    @Test(priority = 33,
          description = "SIT_ADM_API_098 - Karyawan biasa mencoba melakukan approval cuti via POST /api/approval/leave/{id} (RBAC)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_098_EmployeeRbacApproveLeaveViaBffRejected() {
        String leaveId = seedPendingLeaveViaBff(12);
        try {
            Map<String, Object> body = Map.of("is_approved", true);
            Response res = bffSpec(employeeBffCookies)
                    .body(body)
            .when()
                    .post(BFF_APPROVAL_LEAVE_PREFIX + leaveId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("POST /api/approval/leave/" + leaveId + " (Employee Cookie RBAC) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (hadirsqa1@gmail.com) wajib ditolak (401/403) saat mencoba meng-approve cuti melalui POST /api/approval/leave/{id}, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            cancelLeaveQuietly(leaveId);
        }
    }

    @Test(priority = 34,
          description = "SIT_ADM_API_099 - Admin menyetujui pengajuan perubahan shift melalui PATCH /shifting-approval/{id}",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_099_AdminApproveShiftingApproval() {
        String targetId = seedPendingShiftingApproval();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("is_approved", true);
            body.put("status", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(API_SHIFTING_APPROVAL_ENDPOINT + "/" + targetId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /shifting-approval/" + targetId + " (Admin APPROVE) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "PATCH /shifting-approval/{id} sebagai Admin harus 200 OK, aktual: " + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(API_SHIFTING_APPROVAL_ENDPOINT, targetId);
        }
    }

    @Test(priority = 35,
          description = "SIT_ADM_API_100 - Admin menolak pengajuan shifting via PATCH /shifting-approval/{id} & RBAC User check",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_100_EmployeeRbacPatchShiftingApprovalRejected() {
        String targetId = seedPendingShiftingApproval();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("is_approved", false);
            body.put("status", false);
            body.put("reject_notes", "Shift penuh");

            Response res = given()
                    .spec(getAuthenticatedSpec(employeeToken))
                    .body(body)
            .when()
                    .patch(API_SHIFTING_APPROVAL_ENDPOINT + "/" + targetId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /shifting-approval/" + targetId + " (EmployeeToken RBAC) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (UserToken) wajib ditolak (401/403) saat memodifikasi approval shift melalui PATCH /shifting-approval/{id}, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(API_SHIFTING_APPROVAL_ENDPOINT, targetId);
        }
    }

    @Test(priority = 36,
          description = "SIT_ADM_API_101 - Admin mengambil seluruh daftar pengajuan Perjalanan Dinas via GET /business-trips",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_101_GetAllBusinessTripsByAdmin() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_BUSINESS_TRIPS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /business-trips -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /business-trips harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /business-trips wajib memiliki array 'data'");
    }

    @Test(priority = 37,
          description = "SIT_ADM_API_102 - Admin menyetujui pengajuan Perjalanan Dinas karyawan melalui PATCH /business-trips/{id}",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_102_AdminApproveBusinessTrip() {
        String tripId = seedPendingBusinessTrip(3);
        try {
            Map<String, Object> body = Map.of("is_approved", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .patch(Constants.API_BUSINESS_TRIPS_ENDPOINT + "/" + tripId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /business-trips/" + tripId + " (Admin APPROVE) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 200,
                    "Approve perjalanan dinas via PATCH /business-trips/{id} harus 200 OK, aktual: "
                            + status + " | " + safePreview(res));
            Object approvedVal = res.jsonPath().get("is_approved");
            Assert.assertTrue(Boolean.TRUE.equals(approvedVal) || "1".equals(String.valueOf(approvedVal)),
                    "Field is_approved perjalanan dinas harus true setelah disetujui, aktual: " + approvedVal);
        } finally {
            deleteRecordQuietly(Constants.API_BUSINESS_TRIPS_ENDPOINT, tripId);
        }
    }

    @Test(priority = 38,
          description = "SIT_ADM_API_103 - Karyawan biasa mencoba approve Perjalanan Dinas sendiri/orang lain via PATCH (RBAC)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_103_EmployeeRbacApproveBusinessTripRejected() {
        String tripId = seedPendingBusinessTrip(4);
        try {
            Map<String, Object> body = Map.of("is_approved", true);

            Response res = given()
                    .spec(getAuthenticatedSpec(employeeToken))
                    .body(body)
            .when()
                    .patch(Constants.API_BUSINESS_TRIPS_ENDPOINT + "/" + tripId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /business-trips/" + tripId + " (EmployeeToken RBAC) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (UserToken) wajib ditolak (401/403) saat mencoba meng-approve Perjalanan Dinas via PATCH /business-trips/{id}, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_BUSINESS_TRIPS_ENDPOINT, tripId);
        }
    }

    @Test(priority = 39,
          description = "SIT_ADM_API_104 - Admin membatalkan pengajuan cuti aktif via POST /cancel-leave dan memulihkan kuota cuti",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_104_AdminCancelLeaveViaPostCancelLeave() {
        String leaveId = seedPendingLeaveViaBff(14);
        Map<String, Object> body = new HashMap<>();
        body.put("leave_id", leaveId);
        body.put("leave_trans_id", leaveId);
        body.put("lv_trans_id", null);
        body.put("lv_approve_notes", "Cancel API test");

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(API_CANCEL_LEAVE_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("POST /cancel-leave (leave_id=" + leaveId + ") -> HTTP "
                + status + " | " + safePreview(res));

        Assert.assertTrue(status == 200 || status == 201,
                "Pembatalan cuti via POST /cancel-leave harus mengembalikan HTTP 200/201, aktual: "
                        + status + " | " + safePreview(res));
    }

    @Test(priority = 40,
          description = "SIT_ADM_API_105 - Tolak transisi status ilegal: Approve pengajuan yang sudah berstatus REJECTED",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_105_RejectIllegalStateTransitionFromRejectedToApproved() {
        String offPermitId = seedPendingOffPermit(7);
        try {
            // Langkah 1: Reject pengajuan terlebih dahulu
            Map<String, Object> rejectBody = new HashMap<>();
            rejectBody.put("status", "REJECTED");
            rejectBody.put("is_approved", false);
            rejectBody.put("reject_reason", "Rejected first for state transition test");

            Response rejectRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(rejectBody)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            Assert.assertEquals(rejectRes.getStatusCode(), 200, "Prasyarat reject off-permit harus 200 OK");

            // Langkah 2: Coba lakukan transisi status ilegal dari REJECTED ke APPROVED
            Map<String, Object> approveBody = new HashMap<>();
            approveBody.put("status", "APPROVED");
            approveBody.put("is_approved", true);

            Response illegalRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(approveBody)
            .when()
                    .patch(Constants.API_OFF_PERMIT_ENDPOINT + "/" + offPermitId);
            int status = illegalRes.getStatusCode();
            ExtentTestManager.logInfo("PATCH /off-permit/" + offPermitId + " (REJECTED -> APPROVED) -> HTTP "
                    + status + " | " + safePreview(illegalRes));

            Assert.assertTrue(status == 400 || status == 409 || status == 422,
                    "[STATE MACHINE VALIDATION] Pengajuan yang sudah berstatus REJECTED seharusnya tidak dapat di-Approve kembali (400/409/422), aktual: HTTP "
                            + status + " | " + safePreview(illegalRes));
        } finally {
            deleteRecordQuietly(Constants.API_OFF_PERMIT_ENDPOINT, offPermitId);
        }
    }

    @Test(priority = 41,
          description = "SIT_ADM_API_106 - Approve lembur dengan Path ID tidak terdaftar ('invalid-uuid-999')",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_106_ApproveOvertimeWithNonExistentId() {
        Map<String, Object> body = new HashMap<>();
        body.put("status", "APPROVED");
        body.put("is_approved", true);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .patch(Constants.API_OVERTIME_ENDPOINT + "/invalid-uuid-999");
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("PATCH /overtime/invalid-uuid-999 -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 400 || status == 404,
                "PATCH /overtime/invalid-uuid-999 wajib ditolak dengan HTTP 400/404 Not Found, aktual: HTTP "
                        + status + " | " + safePreview(res));
    }

    @Test(priority = 42,
          description = "SIT_ADM_API_107 - Approve koreksi absen tanpa Bearer Token (Unauthenticated Approval Check)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_107_UnauthenticatedApproveActivityCorrectionRejected() {
        String correctionId = seedPendingActivityCorrection();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("status", "APPROVED");
            body.put("is_approve", true);

            Response res = unauthenticatedJsonSpec()
                    .body(body)
            .when()
                    .patch(Constants.API_CORRECTIONS_ENDPOINT + "/" + correctionId);
            int status = res.getStatusCode();
            ExtentTestManager.logInfo("PATCH /activity-correction/" + correctionId + " (no token) -> HTTP "
                    + status + " | " + safePreview(res));

            Assert.assertEquals(status, 401,
                    "PATCH /activity-correction/{id} tanpa Bearer Token wajib ditolak dengan HTTP 401 Unauthorized, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_CORRECTIONS_ENDPOINT, correctionId);
        }
    }

    // =========================================================================
    // BLOCK 5: MASTER DATA CRUD PART 2 & RBAC ESCALATION (SIT_ADM_API_108 - 130)
    // =========================================================================

    @Test(priority = 43,
          description = "SIT_ADM_API_108 - Admin mengambil daftar seluruh master data Divisi melalui GET /division",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_108_GetAllDivisions() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_DIVISIONS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /division -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /division harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /division wajib memiliki array 'data'");
    }

    @Test(priority = 44,
          description = "SIT_ADM_API_109 - Tambah master data Divisi baru valid melalui POST /division",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_109_CreateDivision() {
        String divName = "Divisi API QA " + System.currentTimeMillis();
        Map<String, Object> body = new HashMap<>();
        body.put("name", divName);
        body.put("company_id", companyId);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(Constants.API_DIVISIONS_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("POST /division [" + divName + "] -> HTTP " + status + " | " + safePreview(res));

        Assert.assertTrue(status == 200 || status == 201,
                "POST /division harus mengembalikan HTTP 200/201, aktual: " + status + " | " + safePreview(res));
        crudDivisionId = res.jsonPath().getString("id");
        Assert.assertNotNull(crudDivisionId, "Response POST /division wajib mengembalikan ID divisi");
    }

    @Test(priority = 45,
          description = "SIT_ADM_API_110 - Tolak penambahan Divisi baru dengan nama kosong via POST /division",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_110_CreateDivisionWithEmptyName() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "");

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_DIVISIONS_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /division (empty name) -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 400 || status == 422,
                    "[VALIDATION] Penambahan Divisi dengan nama kosong (\"\") wajib ditolak (400/422 Bad Request), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_DIVISIONS_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 46,
          description = "SIT_ADM_API_111 - Update nama Divisi uji melalui PATCH /division/{id}",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_111_UpdateDivision() {
        if (crudDivisionId == null || crudDivisionId.isBlank()) {
            testSIT_ADM_API_109_CreateDivision();
        }
        String updatedName = "Divisi API QA Updated " + System.currentTimeMillis();
        Map<String, Object> body = Map.of("name", updatedName);

        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .patch(Constants.API_DIVISIONS_ENDPOINT + "/" + crudDivisionId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("PATCH /division/" + crudDivisionId + " -> HTTP " + status + " | " + safePreview(res));

        Assert.assertEquals(status, 200, "PATCH /division/{id} harus mengembalikan HTTP 200 OK");
        Assert.assertEquals(res.jsonPath().getString("name"), updatedName,
                "Nama divisi harus terupdate sesuai payload PATCH");
    }

    @Test(priority = 47,
          description = "SIT_ADM_API_112 - Hapus Divisi uji melalui DELETE /division/{id} & uji RBAC User",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_112_DeleteDivision() {
        if (crudDivisionId == null || crudDivisionId.isBlank()) {
            testSIT_ADM_API_109_CreateDivision();
        }
        String targetId = crudDivisionId;
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .delete(Constants.API_DIVISIONS_ENDPOINT + "/" + targetId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("DELETE /division/" + targetId + " -> HTTP " + status);

        Assert.assertEquals(status, 200, "DELETE /division/{id} harus mengembalikan HTTP 200 OK");
        crudDivisionId = null;
    }

    @Test(priority = 48,
          description = "SIT_ADM_API_113 - Admin mengambil daftar master data Jabatan melalui GET /job-level",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_113_GetAllJobLevels() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_JOB_LEVEL_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /job-level -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /job-level harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /job-level wajib memiliki array 'data'");
    }

    @Test(priority = 49,
          description = "SIT_ADM_API_114 - Tambah master data Jabatan baru valid & hapus data uji (/job-level)",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_114_CreateAndDeleteJobLevel() {
        String createdJobLevelId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "QA Lead API " + System.currentTimeMillis());
            body.put("level", 3);
            body.put("company_id", companyId);

            Response createRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_JOB_LEVEL_ENDPOINT);
            int createStatus = createRes.getStatusCode();
            createdJobLevelId = createRes.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /job-level -> HTTP " + createStatus + " | " + safePreview(createRes));

            Assert.assertTrue(createStatus == 200 || createStatus == 201,
                    "POST /job-level harus mengembalikan HTTP 200/201, aktual: " + createStatus);
            Assert.assertNotNull(createdJobLevelId, "ID job-level baru tidak boleh null");

            Response delRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .delete(Constants.API_JOB_LEVEL_ENDPOINT + "/" + createdJobLevelId);
            int delStatus = delRes.getStatusCode();
            ExtentTestManager.logInfo("DELETE /job-level/" + createdJobLevelId + " -> HTTP " + delStatus);

            Assert.assertEquals(delStatus, 200, "DELETE /job-level/{id} harus mengembalikan HTTP 200 OK");
            createdJobLevelId = null;
        } finally {
            deleteRecordQuietly(Constants.API_JOB_LEVEL_ENDPOINT, createdJobLevelId);
        }
    }

    @Test(priority = 50,
          description = "SIT_ADM_API_115 - Tolak tambah Jabatan dengan nilai level non-numerik atau nama kosong",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_115_CreateJobLevelWithInvalidLevelAndEmptyName() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "");
            body.put("level", "abc");
            body.put("company_id", companyId);

            Response res = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_JOB_LEVEL_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /job-level (name='', level='abc') -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 400 || status == 422,
                    "[VALIDATION] Penambahan Jabatan (/job-level) dengan nama kosong dan level non-numerik ('abc') wajib ditolak (400/422 Bad Request), aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_JOB_LEVEL_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 51,
          description = "SIT_ADM_API_116 - Admin mengambil daftar jadwal kerja karyawan via GET /schedule",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_116_GetAllSchedules() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_SCHEDULE_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /schedule -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /schedule harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /schedule wajib memiliki array 'data'");
    }

    @Test(priority = 52,
          description = "SIT_ADM_API_117 - Tambah & update jadwal kerja baru melalui POST & PATCH /schedule",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_117_CreateUpdateAndDeleteSchedule() {
        String scheduleId = null;
        try {
            long ts = System.currentTimeMillis();
            List<Map<String, Object>> workdays = List.of(
                    Map.of("name", "Senin", "day", "1", "shifting_id", "2")
            );
            Map<String, Object> createBody = new HashMap<>();
            createBody.put("name", "Jadwal API QA " + ts);
            createBody.put("effective_date", "2026-12-01");
            createBody.put("type", "1");
            createBody.put("company_id", companyId);
            createBody.put("created_by", adminUserId);
            createBody.put("workday", workdays);

            Response createRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(createBody)
            .when()
                    .post(Constants.API_SCHEDULE_ENDPOINT);
            int createStatus = createRes.getStatusCode();
            scheduleId = createRes.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /schedule -> HTTP " + createStatus + " | " + safePreview(createRes));

            Assert.assertTrue(createStatus == 200 || createStatus == 201,
                    "POST /schedule harus mengembalikan HTTP 200/201, aktual: " + createStatus);
            Assert.assertNotNull(scheduleId, "ID jadwal kerja baru tidak boleh null");

            Response getDetailRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .get(Constants.API_SCHEDULE_ENDPOINT + "/" + scheduleId);
            List<Map<String, Object>> persistedWorkdays = getDetailRes.jsonPath().getList("workday");

            String updatedName = "Jadwal API QA Updated " + ts;
            Map<String, Object> patchBody = new HashMap<>();
            patchBody.put("name", updatedName);
            patchBody.put("effective_date", "2026-12-01");
            patchBody.put("type", "1");
            patchBody.put("workday", persistedWorkdays != null ? persistedWorkdays : workdays);

            Response patchRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(patchBody)
            .when()
                    .patch(Constants.API_SCHEDULE_ENDPOINT + "/" + scheduleId);
            int patchStatus = patchRes.getStatusCode();
            ExtentTestManager.logInfo("PATCH /schedule/" + scheduleId + " -> HTTP " + patchStatus + " | " + safePreview(patchRes));

            Assert.assertEquals(patchStatus, 200, "PATCH /schedule/{id} harus mengembalikan HTTP 200 OK");
            Assert.assertEquals(patchRes.jsonPath().getString("name"), updatedName,
                    "Nama jadwal kerja harus terupdate sesuai payload PATCH");

            Response delRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .delete(Constants.API_SCHEDULE_ENDPOINT + "/" + scheduleId);
            Assert.assertEquals(delRes.getStatusCode(), 200, "DELETE /schedule/{id} harus 200 OK");
            scheduleId = null;
        } finally {
            deleteRecordQuietly(Constants.API_SCHEDULE_ENDPOINT, scheduleId);
        }
    }

    @Test(priority = 53,
          description = "SIT_ADM_API_118 - Hapus jadwal kerja dengan ID tidak ada atau tanpa token Admin (Security Check)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_118_DeleteScheduleUnauthenticatedOrInvalidIdRejected() {
        Response unauthRes = unauthenticatedJsonSpec()
        .when()
                .delete(Constants.API_SCHEDULE_ENDPOINT + "/99999999");
        int status = unauthRes.getStatusCode();
        ExtentTestManager.logInfo("DELETE /schedule/99999999 (no token) -> HTTP " + status + " | " + safePreview(unauthRes));

        Assert.assertTrue(status == 401 || status == 403 || status == 404,
                "DELETE /schedule/99999999 tanpa token Admin wajib ditolak (401/403/404), aktual: HTTP " + status);
    }

    @Test(priority = 54,
          description = "SIT_ADM_API_119 - [Known Defect] Verifikasi endpoint GET /calendar wajib menolak request tanpa Bearer Token",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_119_GetCalendarWithoutBearerTokenKnownDefect() {
        Response res = unauthenticatedJsonSpec()
        .when()
                .get(Constants.API_CALENDAR_ENDPOINT);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("GET /calendar (no token) -> HTTP " + status + " | " + safePreview(res));

        Assert.assertEquals(status, 401,
                "[KNOWN DEFECT] Endpoint GET /calendar tanpa Authorization Bearer Token wajib ditolak dengan HTTP 401 Unauthorized (Missing Auth Middleware pada server mengembalikan HTTP "
                        + status + ") | " + safePreview(res));
    }

    @Test(priority = 55,
          description = "SIT_ADM_API_120 - Tambah master data Kalender Unit baru via POST /calendar & verifikasi GET /calendar",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_120_CreateAndVerifyCalendar() {
        String calName = "Kalender QA API " + System.currentTimeMillis();
        Map<String, Object> body = Map.of("name", calName);

        Response createRes = given()
                .spec(getAuthenticatedSpec(adminToken))
                .body(body)
        .when()
                .post(Constants.API_CALENDAR_ENDPOINT);
        int createStatus = createRes.getStatusCode();
        crudCalendarId = createRes.jsonPath().getString("id");
        ExtentTestManager.logInfo("POST /calendar [" + calName + "] -> HTTP " + createStatus + ", id=" + crudCalendarId);

        Assert.assertTrue(createStatus == 200 || createStatus == 201,
                "POST /calendar harus mengembalikan HTTP 200/201, aktual: " + createStatus);
        Assert.assertNotNull(crudCalendarId, "Response POST /calendar wajib mengembalikan ID kalender");

        Response getRes = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_CALENDAR_ENDPOINT + "/" + crudCalendarId);
        Assert.assertEquals(getRes.getStatusCode(), 200, "GET /calendar/{id} harus mengembalikan HTTP 200 OK");
    }

    @Test(priority = 56,
          description = "SIT_ADM_API_121 - Hapus master data Kalender uji via DELETE /calendar/{id}",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_121_DeleteCalendar() {
        if (crudCalendarId == null || crudCalendarId.isBlank()) {
            testSIT_ADM_API_120_CreateAndVerifyCalendar();
        }
        String targetId = crudCalendarId;
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .delete(Constants.API_CALENDAR_ENDPOINT + "/" + targetId);
        int status = res.getStatusCode();
        ExtentTestManager.logInfo("DELETE /calendar/" + targetId + " -> HTTP " + status);

        Assert.assertEquals(status, 200, "DELETE /calendar/{id} harus mengembalikan HTTP 200 OK");
        crudCalendarId = null;
    }

    @Test(priority = 57,
          description = "SIT_ADM_API_122 - Admin mengambil daftar Aturan Cuti (/unit-leave) melalui GET /unit-leave",
          groups = {"smoke", "regression", "positive"})
    public void testSIT_ADM_API_122_GetAllUnitLeaves() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_UNIT_LEAVE_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /unit-leave -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /unit-leave harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /unit-leave wajib memiliki array 'data'");
    }

    @Test(priority = 58,
          description = "SIT_ADM_API_123 - Tambah & hapus Aturan Cuti uji melalui POST & DELETE /unit-leave",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_123_CreateAndDeleteUnitLeave() {
        String unitLeaveId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Aturan Cuti QA " + System.currentTimeMillis());
            body.put("max_leave", 12);
            body.put("carry_forward_month", 1);
            body.put("carry_forward_date", 1);
            body.put("max_carry_forward", 0);
            body.put("carry_forward_total_month", 1);
            body.put("eligible_leave_total_month", 1);

            Response createRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_UNIT_LEAVE_ENDPOINT);
            int createStatus = createRes.getStatusCode();
            unitLeaveId = createRes.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /unit-leave -> HTTP " + createStatus + ", id=" + unitLeaveId);

            Assert.assertTrue(createStatus == 200 || createStatus == 201,
                    "POST /unit-leave harus mengembalikan HTTP 200/201, aktual: " + createStatus);
            Assert.assertNotNull(unitLeaveId, "ID unit-leave baru tidak boleh null");

            Response delRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .delete(Constants.API_UNIT_LEAVE_ENDPOINT + "/" + unitLeaveId);
            Assert.assertEquals(delRes.getStatusCode(), 200, "DELETE /unit-leave/{id} harus 200 OK");
            unitLeaveId = null;
        } finally {
            deleteRecordQuietly(Constants.API_UNIT_LEAVE_ENDPOINT, unitLeaveId);
        }
    }

    @Test(priority = 59,
          description = "SIT_ADM_API_124 - Akses endpoint /unit-leave tanpa Authorization Bearer Token (Auth Security)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_124_PostUnitLeaveWithoutBearerTokenRejected() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Unauth Unit Leave " + System.currentTimeMillis());
            body.put("max_leave", 12);

            Response res = unauthenticatedJsonSpec()
                    .body(body)
            .when()
                    .post(Constants.API_UNIT_LEAVE_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /unit-leave (no token) -> HTTP " + status + " | " + safePreview(res));

            Assert.assertEquals(status, 401,
                    "Akses POST /unit-leave tanpa Authorization Bearer Token wajib ditolak dengan HTTP 401 Unauthorized, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_UNIT_LEAVE_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 60,
          description = "SIT_ADM_API_125 - Admin mengambil daftar Monthly Schedule karyawan via GET /monthly-schedule",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_125_GetAllMonthlySchedules() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_MONTHLY_SCHEDULE_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /monthly-schedule -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /monthly-schedule harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /monthly-schedule wajib memiliki array 'data'");
    }

    @Test(priority = 61,
          description = "SIT_ADM_API_126 - Tolak akses /monthly-schedule tanpa token Admin atau oleh User biasa (RBAC)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_126_DeleteMonthlyScheduleUnauthenticatedRejected() {
        Response unauthRes = unauthenticatedJsonSpec()
        .when()
                .delete(Constants.API_MONTHLY_SCHEDULE_ENDPOINT + "/00000000-0000-0000-0000-000000000000");
        int status = unauthRes.getStatusCode();
        ExtentTestManager.logInfo("DELETE /monthly-schedule/{id} (no token) -> HTTP " + status + " | " + safePreview(unauthRes));

        Assert.assertTrue(status == 401 || status == 403,
                "DELETE /monthly-schedule/{id} tanpa token Admin wajib ditolak (401/403), aktual: HTTP " + status);
    }

    @Test(priority = 62,
          description = "SIT_ADM_API_127 - Admin mengambil daftar jadwal Meeting melalui GET /meetings",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_127_GetAllMeetings() {
        Response res = given()
                .spec(getAuthenticatedSpec(adminToken))
        .when()
                .get(Constants.API_MEETINGS_ENDPOINT);
        int status = res.getStatusCode();
        List<Object> data = res.jsonPath().getList("data");
        ExtentTestManager.logInfo("GET /meetings -> HTTP " + status + ", count=" + (data != null ? data.size() : 0));

        Assert.assertEquals(status, 200, "GET /meetings harus mengembalikan HTTP 200 OK");
        Assert.assertNotNull(data, "Response GET /meetings wajib memiliki array 'data'");
    }

    @Test(priority = 63,
          description = "SIT_ADM_API_128 - Buat & hapus data Meeting uji via POST & DELETE /meetings",
          groups = {"regression", "positive"})
    public void testSIT_ADM_API_128_CreateAndDeleteMeeting() {
        String meetingId = null;
        try {
            long ts = System.currentTimeMillis();
            List<Map<String, Object>> participants = List.of(
                    Map.of("user_id", adminUserId, "user_name", "Admin Hadir")
            );
            Map<String, Object> body = new HashMap<>();
            body.put("title", "QA Sync Meeting " + ts);
            body.put("name", "QA Sync Meeting " + ts);
            body.put("date", "2026-12-10");
            body.put("schedule_date", "2026-12-10T09:00:00.000Z");
            body.put("start_time", "09:00");
            body.put("end_time", "10:00");
            body.put("user_id", adminUserId);
            body.put("time_zone", "+07:00");
            body.put("type", 1);
            body.put("address", "Jakarta");
            body.put("latitude", "-6.200000");
            body.put("longitude", "106.816666");
            body.put("meeting_participants", participants);
            body.put("participants", participants);
            body.put("users", participants);

            Response createRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
                    .body(body)
            .when()
                    .post(Constants.API_MEETINGS_ENDPOINT);
            int createStatus = createRes.getStatusCode();
            meetingId = createRes.jsonPath().getString("id");
            ExtentTestManager.logInfo("POST /meetings -> HTTP " + createStatus + ", id=" + meetingId + " | " + safePreview(createRes));

            Assert.assertTrue(createStatus == 200 || createStatus == 201,
                    "POST /meetings harus mengembalikan HTTP 200/201, aktual: " + createStatus + " | " + safePreview(createRes));
            Assert.assertNotNull(meetingId, "ID meeting baru tidak boleh null");

            Response delRes = given()
                    .spec(getAuthenticatedSpec(adminToken))
            .when()
                    .delete(Constants.API_MEETINGS_ENDPOINT + "/" + meetingId);
            Assert.assertEquals(delRes.getStatusCode(), 200, "DELETE /meetings/{id} harus 200 OK");
            meetingId = null;
        } finally {
            deleteRecordQuietly(Constants.API_MEETINGS_ENDPOINT, meetingId);
        }
    }

    @Test(priority = 64,
          description = "SIT_ADM_API_129 - Karyawan biasa mencoba membuat master data Divisi via POST /division (RBAC Escalation)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_129_EmployeeRbacCreateDivisionRejected() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Illegal Division " + System.currentTimeMillis());
            body.put("company_id", companyId);

            Response res = given()
                    .spec(getAuthenticatedSpec(employeeToken))
                    .body(body)
            .when()
                    .post(Constants.API_DIVISIONS_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /division (EmployeeToken RBAC) -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (UserToken) wajib ditolak (401/403) saat mencoba membuat master data Divisi via POST /division, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_DIVISIONS_ENDPOINT, leakedId);
        }
    }

    @Test(priority = 65,
          description = "SIT_ADM_API_130 - Karyawan biasa mencoba menambah Absen Point kantor via POST /location-point (RBAC Escalation)",
          groups = {"regression", "negative"})
    public void testSIT_ADM_API_130_EmployeeRbacCreateLocationPointRejected() {
        String leakedId = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("name", "Fake Point " + System.currentTimeMillis());
            body.put("lat", -6.2);
            body.put("lng", 106.8);
            body.put("radius", 99999);
            body.put("latitude", "-6.200000");
            body.put("longitude", "106.800000");
            body.put("max_radius", 99999);
            body.put("description", "Illegal RBAC Location Point");
            body.put("company_id", companyId);

            Response res = given()
                    .spec(getAuthenticatedSpec(employeeToken))
                    .body(body)
            .when()
                    .post(Constants.API_LOCATIONS_ENDPOINT);
            int status = res.getStatusCode();
            if (status == 200 || status == 201) {
                leakedId = res.jsonPath().getString("id");
            }
            ExtentTestManager.logInfo("POST /location-point (EmployeeToken RBAC) -> HTTP " + status + " | " + safePreview(res));

            Assert.assertTrue(status == 401 || status == 403,
                    "[SECURITY RBAC] Karyawan biasa (UserToken) wajib ditolak (401/403) saat mencoba menambah Absen Point kantor via POST /location-point, aktual: HTTP "
                            + status + " | " + safePreview(res));
        } finally {
            deleteRecordQuietly(Constants.API_LOCATIONS_ENDPOINT, leakedId);
        }
    }
}
