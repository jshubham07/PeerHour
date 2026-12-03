package com.peerhour.gateway.web;

import com.peerhour.gateway.config.GatewaySecurityConfiguration;
import com.peerhour.gateway.security.GatewayCsrfAccessDeniedHandler;
import com.peerhour.gateway.security.GatewayJwtRolesConverter;
import com.peerhour.gateway.web.AuthenticationPageController;
import com.peerhour.gateway.web.DashboardPageController;
import com.peerhour.gateway.web.CsrfController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.Cookie;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.mockito.Mockito.when;

@WebMvcTest({HomePageController.class, AuthenticationPageController.class, DashboardPageController.class, CsrfController.class, UnavailablePublicResourceController.class})
@Import({GatewaySecurityConfiguration.class, GatewayJwtRolesConverter.class, GatewayCsrfAccessDeniedHandler.class})
class HomePageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void landingPageIsPublicAndRendersThePeerHourPromise() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/home"))
                .andExpect(content().string(containsString("Good things")))
                .andExpect(content().string(containsString("Learn What You Love")))
                .andExpect(content().string(containsString("class=\"mobile-menu\"")));
    }

    @Test
    void allImplementedPublicPagesRenderWithoutAuthentication() throws Exception {
        for (String path : List.of("/", "/how-it-works", "/skills", "/about", "/contact", "/login", "/register")) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void googleButtonsStayHiddenWhenCredentialsAreNotConfigured() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/oauth2/authorization/google"))));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/oauth2/authorization/google"))));
    }

    @Test
    void publicPagesRemainAvailableToAdministratorsAndShowDashboardNavigation() throws Exception {
        for (String path : List.of("/", "/how-it-works", "/skills", "/about", "/contact")) {
            mockMvc.perform(get(path).with(jwt()
                            .jwt(token -> token.claim("roles", List.of("ADMIN")))
                            .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Dashboard")));
        }
    }

    @Test
    void missingPublicListingsAndProfilesReturnNotFoundInsteadOfAuthorizationErrors() throws Exception {
        mockMvc.perform(get("/skills/unused-listing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("errors/not-found"));
        mockMvc.perform(get("/members/unused-profile"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("errors/not-found"));
        mockMvc.perform(get("/members/unused-profile").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/skills/unavailable/detail"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingPublicStaticAssetsReturnNotFoundWithoutChangingApiProtection() throws Exception {
        mockMvc.perform(get("/images/unavailable.svg"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/marketplace/v1/listings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void faviconIsServedToAnonymousBrowsers() throws Exception {
        mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    org.junit.jupiter.api.Assertions.assertTrue(result.getResponse().getContentType().startsWith("image/"));
                    org.junit.jupiter.api.Assertions.assertTrue(result.getResponse().getContentAsByteArray().length > 0);
                });
    }

    @Test
    void landingPageShowsCreateAccountAndNeverReintroducesJoinCommunity() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/register\"")))
                .andExpect(content().string(containsString("Create account")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Join Community"))));
    }

    @Test
    void registrationPageRendersTheRegistrationAndVerificationForms() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/register"))
                .andExpect(content().string(containsString("id=\"register-form\"")))
                .andExpect(content().string(containsString("name=\"displayName\"")))
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("name=\"confirmPassword\"")))
                .andExpect(content().string(containsString("name=\"termsAccepted\"")))
                .andExpect(content().string(containsString("id=\"verification-form\"")))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(containsString("/js/register.js")));
    }

    @Test
    void registrationNavigationIsAvailableInTheMobileMenuAndLoginPage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"mobile-menu\"")))
                .andExpect(content().string(containsString("href=\"/register\">Create account</a>")));
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/register\"")))
                .andExpect(content().string(containsString("New to PeerHour?")));
    }

    @Test
    void registrationScriptIsPublicAndUsesExistingCsrfProtectedAuthEndpoints() throws Exception {
        mockMvc.perform(get("/js/register.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/auth/v1/register")))
                .andExpect(content().string(containsString("/api/auth/v1/verify-email")))
                .andExpect(content().string(containsString("/api/auth/v1/verification/resend")))
                .andExpect(content().string(containsString("/api/csrf")))
                .andExpect(content().string(containsString("Passwords do not match.")))
                .andExpect(content().string(containsString("setCustomValidity")))
                .andExpect(content().string(containsString("registrationSubmitting")));
    }

    @Test
    void loginPageIsPublicAndLoadsTheAuthenticationScript() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/login"))
                .andExpect(content().string(containsString("id=\"login-form\"")))
                .andExpect(content().string(containsString("/js/login.js")));
    }

    @Test
    void loginScriptIsPublicAndPostsToTheAuthApi() throws Exception {
        mockMvc.perform(get("/js/login.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/auth/v1/login")))
                .andExpect(content().string(containsString("/api/csrf")));
    }

    @Test
    void browserSessionScriptKeepsRefreshAndLogoutCsrfProtected() throws Exception {
        mockMvc.perform(get("/js/browser-session.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/auth/v1/refresh")))
                .andExpect(content().string(containsString("/api/auth/v1/logout")))
                .andExpect(content().string(containsString("/api/csrf")))
                .andExpect(content().string(containsString("/login?signedOut=true")));
    }

    @Test
    void csrfEndpointIsPublicAndIssuesCookieBackedToken() throws Exception {
        mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("X-XSRF-TOKEN")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string(HttpHeaders.SET_COOKIE, containsString("XSRF-TOKEN")));
    }

    @Test
    void onlyAdminCanEnterAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/reports").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/admin/reports").with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyUserCanEnterUserRoutes() throws Exception {
        mockMvc.perform(get("/user/dashboard").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("USER")))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/user/dashboard").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboardsRequireTheMatchingAuthenticatedRole() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/dashboard").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("USER")))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("ADMIN")))
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"));
        mockMvc.perform(get("/user/dashboard").with(jwt()
                        .jwt(token -> token.claim("roles", List.of("USER")))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(view().name("user/dashboard"));
    }

    @Test
    void administratorAccessCookieAuthenticatesProtectedDashboard() throws Exception {
        Instant now = Instant.now();
        Jwt accessToken = Jwt.withTokenValue("access-cookie-test")
                .header("alg", "RS256")
                .issuer("peerhour")
                .subject("admin-1")
                .audience(List.of("peerhour-api"))
                .issuedAt(now.minusSeconds(5))
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("ADMIN"))
                .claim("name", "Ada Admin")
                .claim("email", "admin@example.com")
                .claim("authz_version", 2)
                .build();
        when(jwtDecoder.decode("access-cookie-test")).thenReturn(accessToken);

        mockMvc.perform(get("/admin/dashboard")
                        .cookie(new Cookie("PEERHOUR_ACCESS", "access-cookie-test")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(content().string(containsString("Ada Admin")))
                .andExpect(content().string(containsString("admin@example.com")))
                .andExpect(content().string(containsString("Return to PeerHour")));
    }

    @Test
    void googleSessionAccessCookieAuthenticatesUserDashboardAndKeepsRoleBoundary() throws Exception {
        Instant now = Instant.now();
        Jwt accessToken = Jwt.withTokenValue("google-session-access-cookie-test")
                .header("alg", "RS256")
                .issuer("peerhour")
                .subject("google-member-1")
                .audience(List.of("peerhour-api"))
                .issuedAt(now.minusSeconds(5))
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("USER"))
                .claim("name", "Google Member")
                .claim("email", "member@example.com")
                .claim("authz_version", 2)
                .build();
        when(jwtDecoder.decode("google-session-access-cookie-test")).thenReturn(accessToken);

        mockMvc.perform(get("/user/dashboard")
                        .cookie(new Cookie("PEERHOUR_ACCESS", "google-session-access-cookie-test")))
                .andExpect(status().isOk())
                .andExpect(view().name("user/dashboard"))
                .andExpect(content().string(containsString("Welcome,")))
                .andExpect(content().string(containsString("Google Member")))
                .andExpect(content().string(containsString("member@example.com")))
                .andExpect(content().string(containsString("Return to PeerHour")));
        mockMvc.perform(get("/admin/dashboard")
                        .cookie(new Cookie("PEERHOUR_ACCESS", "google-session-access-cookie-test")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/user/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticationTemplatesKeepGoogleLoginAndRemoveAccountLinkControls() throws Exception {
        String memberTemplate = templateText("templates/user/dashboard.html");
        String adminTemplate = templateText("templates/admin/dashboard.html");
        String loginTemplate = templateText("templates/public/login.html");
        String registrationTemplate = templateText("templates/public/register.html");

        for (String template : List.of(memberTemplate, adminTemplate)) {
            org.junit.jupiter.api.Assertions.assertFalse(template.contains("Link Google account"));
            org.junit.jupiter.api.Assertions.assertFalse(template.contains("?link=true"));
            org.junit.jupiter.api.Assertions.assertTrue(template.contains("${displayName}"));
            org.junit.jupiter.api.Assertions.assertTrue(template.contains("${email}"));
            org.junit.jupiter.api.Assertions.assertTrue(template.contains("Return to PeerHour"));
        }
        for (String template : List.of(loginTemplate, registrationTemplate)) {
            org.junit.jupiter.api.Assertions.assertTrue(template.contains("Continue with Google"));
            org.junit.jupiter.api.Assertions.assertTrue(template.contains("/oauth2/authorization/google"));
            org.junit.jupiter.api.Assertions.assertFalse(template.contains("?link=true"));
        }
        org.junit.jupiter.api.Assertions.assertFalse(loginTemplate.contains("link Google from your dashboard"));
    }

    private static String templateText(String path) throws Exception {
        try (var template = new ClassPathResource(path).getInputStream()) {
            return new String(template.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void stateChangingAuthenticationRequestsRequireCsrf() throws Exception {
        mockMvc.perform(post("/api/auth/v1/login"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(containsString("CSRF token is missing or invalid")));
    }

    @Test
    void registrationAndVerificationRequestsRequireCsrf() throws Exception {
        for (String path : List.of(
                "/api/auth/v1/register",
                "/api/auth/v1/verify-email",
                "/api/auth/v1/verification/resend")) {
            mockMvc.perform(post(path))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post(path).with(csrf()))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void administratorApiStillRejectsUserAndUnauthenticatedRequests() throws Exception {
        mockMvc.perform(post("/api/auth/v1/admin/accounts").with(csrf()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/v1/admin/accounts")
                        .with(jwt().jwt(token -> token.claim("roles", List.of("USER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void firstAdministratorBootstrapIsPubliclyReachableOnlyBehindCsrfProtection() throws Exception {
        mockMvc.perform(post("/api/auth/v1/admin/bootstrap"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/v1/admin/bootstrap").with(csrf()))
                .andExpect(status().isNotFound());
    }
}
