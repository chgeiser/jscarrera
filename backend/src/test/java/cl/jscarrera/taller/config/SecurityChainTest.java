package cl.jscarrera.taller.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.jscarrera.taller.analytics.AnalyticsController;
import cl.jscarrera.taller.analytics.DashboardService;
import cl.jscarrera.taller.analytics.ReportExporter;
import cl.jscarrera.taller.analytics.ReportService;
import cl.jscarrera.taller.analytics.ReportTable;
import cl.jscarrera.taller.analytics.ReportType;
import cl.jscarrera.taller.auth.config.SecurityConfig;
import cl.jscarrera.taller.auth.controller.AuthController;
import cl.jscarrera.taller.auth.security.JwtAuthenticationFilter;
import cl.jscarrera.taller.auth.security.JwtTokenProvider;
import cl.jscarrera.taller.auth.service.AuthService;
import cl.jscarrera.taller.qr.PublicVehicleController;
import cl.jscarrera.taller.qr.PublicVehicleService;

/** Cadena de seguridad completa (JWT, permisos, límites) sin base de datos. */
@WebMvcTest(controllers = {AnalyticsController.class, AuthController.class, PublicVehicleController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenProvider.class, RateLimitFilter.class})
@TestPropertySource(properties = {
    "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=",
    "app.cors.allowed-origins=http://localhost",
    "app.rate-limit.login-per-minute=3",
    "app.rate-limit.public-per-minute=3"
})
class SecurityChainTest {
    @Autowired MockMvc mvc;
    @Autowired JwtTokenProvider jwt;
    @MockitoBean DashboardService dashboard;
    @MockitoBean ReportService reports;
    @MockitoBean ReportExporter exporter;
    @MockitoBean AuthService authService;
    @MockitoBean PublicVehicleService publicVehicles;

    private String bearer(String... permissions) {
        return "Bearer " + jwt.generateAccessToken("tester", Set.of(permissions));
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        mvc.perform(get("/api/v1/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccessToken() throws Exception {
        String refresh = "Bearer " + jwt.generateRefreshToken("tester");
        mvc.perform(get("/api/v1/dashboard").header("Authorization", refresh)).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedTokenIsRejected() throws Exception {
        mvc.perform(get("/api/v1/dashboard").header("Authorization", "Bearer abc.def.ghi"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void missingPermissionIsForbidden() throws Exception {
        mvc.perform(get("/api/v1/dashboard").header("Authorization", bearer("ORDER_READ_ALL")))
            .andExpect(status().isForbidden());
    }

    @Test
    void dashboardHidesFinanceWithoutFinancePermission() throws Exception {
        mvc.perform(get("/api/v1/dashboard").header("Authorization", bearer("DASHBOARD_READ")))
            .andExpect(status().isOk());
        verify(dashboard).build(any(), any(), eq(false));

        mvc.perform(get("/api/v1/dashboard").header("Authorization", bearer("DASHBOARD_READ", "FINANCE_READ")))
            .andExpect(status().isOk());
        verify(dashboard).build(any(), any(), eq(true));
    }

    @Test
    void financialReportsNeedFinancePermission() throws Exception {
        when(reports.build(eq(ReportType.PROFITABILITY), any(), any()))
            .thenReturn(new ReportTable("t", "s", List.of("a"), List.of(), null));

        mvc.perform(get("/api/v1/reports/PROFITABILITY").header("Authorization", bearer("REPORT_READ")))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/reports/PROFITABILITY").header("Authorization", bearer("REPORT_READ", "FINANCE_READ")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("t"));
    }

    @Test
    void unsupportedReportFormatIsBadRequest() throws Exception {
        mvc.perform(get("/api/v1/reports/ORDERS").param("format", "csv").header("Authorization", bearer("REPORT_READ")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void wrongCredentialsAreUnauthorizedAndLoginIsRateLimited() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("x"));
        String body = "{\"username\":\"u\",\"password\":\"p\"}";

        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)
                    .header("X-Real-IP", "9.9.9.9"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("X-Real-IP", "9.9.9.9"))
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("X-Real-IP", "8.8.8.8"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void publicPortalIsRateLimitedPerIp() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(get("/public/v1/vehicle/desconocido").header("X-Real-IP", "7.7.7.7"))
                .andExpect(status().isNotFound());
        }
        mvc.perform(get("/public/v1/vehicle/desconocido").header("X-Real-IP", "7.7.7.7"))
            .andExpect(status().isTooManyRequests());
    }
}
