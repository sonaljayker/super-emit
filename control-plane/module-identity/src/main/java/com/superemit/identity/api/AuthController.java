package com.superemit.identity.api;

import com.superemit.common.api.ApiResponse;
import com.superemit.identity.security.AuthenticatedUser;
import com.superemit.identity.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
public class AuthController {

    private static final String REFRESH_COOKIE = "super_emit_refresh";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthPayload> register(@Valid @RequestBody RegisterRequest req, HttpServletResponse response) {
        AuthService.AuthTokens tokens = authService.register(req.email(), req.password(), req.displayName());
        setRefreshCookie(response, tokens.refreshToken(), Duration.ofDays(7));
        return ApiResponse.ok(new AuthPayload(tokens.accessToken(), tokens.user()));
    }

    @PostMapping("/api/v1/auth/login")
    public ApiResponse<AuthPayload> login(@Valid @RequestBody LoginRequest req, HttpServletResponse response) {
        AuthService.AuthTokens tokens = authService.login(req.email(), req.password());
        setRefreshCookie(response, tokens.refreshToken(), Duration.ofDays(7));
        return ApiResponse.ok(new AuthPayload(tokens.accessToken(), tokens.user()));
    }

    @PostMapping("/api/v1/auth/refresh")
    public ApiResponse<AuthPayload> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response
    ) {
        AuthService.AuthTokens tokens = authService.refresh(refreshToken);
        setRefreshCookie(response, tokens.refreshToken(), Duration.ofDays(7));
        return ApiResponse.ok(new AuthPayload(tokens.accessToken(), tokens.user()));
    }

    @PostMapping("/api/v1/auth/logout")
    public ApiResponse<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response
    ) {
        authService.logout(refreshToken);
        setRefreshCookie(response, "", Duration.ZERO);
        return ApiResponse.ok(null);
    }

    @GetMapping("/api/v1/users/me")
    public ApiResponse<AuthService.UserProfile> me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiResponse.ok(authService.getProfile(principal.userId()));
    }

    private static void setRefreshCookie(HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(min = 2, max = 100) String displayName
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record AuthPayload(String accessToken, AuthService.UserProfile user) {
    }
}
