package com.suvadhari.adminapi.controller;

import com.suvadhari.adminapi.auth.RefreshTokenCookies;
import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.dto.request.ChangeRegistrationEmailRequest;
import com.suvadhari.adminapi.dto.request.ForgotPasswordRequest;
import com.suvadhari.adminapi.dto.request.LoginRequest;
import com.suvadhari.adminapi.dto.request.RegisterRequest;
import com.suvadhari.adminapi.dto.request.ResetPasswordRequest;
import com.suvadhari.adminapi.dto.request.VerifyCodeRequest;
import com.suvadhari.adminapi.dto.response.AuthResponse;
import com.suvadhari.adminapi.dto.response.CurrentUserResponse;
import com.suvadhari.adminapi.dto.response.ErrorResponse;
import com.suvadhari.adminapi.dto.response.MessageResponse;
import com.suvadhari.adminapi.dto.response.RegistrationStartedResponse;
import com.suvadhari.adminapi.dto.response.UserResponse;
import com.suvadhari.adminapi.model.Session;
import com.suvadhari.adminapi.security.CurrentUser;
import com.suvadhari.adminapi.service.AuthService;
import com.suvadhari.adminapi.service.PasswordResetService;
import com.suvadhari.adminapi.service.RegistrationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Cookie;
import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication API. Every role uses the same login.
 *
 * <pre>
 * POST /api/auth/login                 {identifier, password, rememberMe} -> access token + refresh cookie
 * POST /api/auth/refresh               (refresh cookie)                   -> new access token + rotated cookie
 * POST /api/auth/logout                (refresh cookie)                   -> 204, cookie cleared
 * GET  /api/auth/me                    (Bearer)                           -> current user
 * POST /api/auth/register              sign-up form                       -> 202, code e-mailed
 * POST /api/auth/register/verify       {email, code}                      -> 201, account created
 * POST /api/auth/register/change-email {registrationId, newEmail}         -> new code e-mailed, old one void
 * POST /api/auth/password/forgot       {email}
 * POST /api/auth/password/verify-code  {email, code}
 * POST /api/auth/password/reset        {email, code, newPassword}
 * </pre>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;
    private final PasswordResetService passwordResetService;
    private final RefreshTokenCookies cookies;

    public AuthController(AuthService authService, RegistrationService registrationService,
                          PasswordResetService passwordResetService, RefreshTokenCookies cookies) {
        this.authService = authService;
        this.registrationService = registrationService;
        this.passwordResetService = passwordResetService;
        this.cookies = cookies;
    }

    // --- sessions ----------------------------------------------------------------

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        Session session = authService.login(request.identifier(), request.password(), request.rememberMe());
        return sessionResponse(session);
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(HttpServletRequest request) {
        try {
            return sessionResponse(authService.refresh(readRefreshCookie(request)));
        } catch (ApiException e) {
            // Drop the dead cookie so the browser stops sending it.
            return ResponseEntity.status(e.getStatus())
                    .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                    .body(ErrorResponse.of(e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        authService.logout(readRefreshCookie(request));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .build();
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return new CurrentUserResponse(UserResponse.from(authService.currentAccount(CurrentUser.id(jwt))));
    }

    // --- registration --------------------------------------------------------------

    @PostMapping("/register")
    public ResponseEntity<RegistrationStartedResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegistrationService.StartedRegistration started = registrationService.register(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new RegistrationStartedResponse("Verification code sent to your email",
                        started.email(), started.registrationId()));
    }

    @PostMapping("/register/change-email")
    public RegistrationStartedResponse changeRegistrationEmail(
            @Valid @RequestBody ChangeRegistrationEmailRequest request) {
        RegistrationService.StartedRegistration started =
                registrationService.changeEmail(request.registrationId(), request.newEmail());
        return new RegistrationStartedResponse("Verification code sent to your new email",
                started.email(), started.registrationId());
    }

    @PostMapping("/register/verify")
    public ResponseEntity<MessageResponse> verifyRegistration(@Valid @RequestBody VerifyCodeRequest request) {
        registrationService.verify(request.email(), request.code());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Account created successfully. You can now log in."));
    }

    // --- password reset --------------------------------------------------------------

    @PostMapping("/password/forgot")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.email());
        return new MessageResponse("If an account exists for this email, a password reset code has been sent.");
    }

    @PostMapping("/password/verify-code")
    public MessageResponse verifyResetCode(@Valid @RequestBody VerifyCodeRequest request) {
        passwordResetService.verifyCode(request.email(), request.code());
        return new MessageResponse("Code verified successfully");
    }

    @PostMapping("/password/reset")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.email(), request.code(), request.newPassword());
        return new MessageResponse("Password reset successful. You can now log in.");
    }

    // --- helpers ---------------------------------------------------------------------

    private ResponseEntity<AuthResponse> sessionResponse(Session session) {
        AuthResponse body = new AuthResponse(
                session.accessToken().value(),
                "Bearer",
                session.accessToken().expiresInSeconds(),
                session.accessToken().expiresAt(),
                UserResponse.from(session.account(), session.firstLogin()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE,
                        cookies.issue(session.refreshToken(), session.refreshTokenExpiresAt(), session.rememberMe()).toString())
                .body(body);
    }

    private String readRefreshCookie(HttpServletRequest request) {
        Cookie[] all = request.getCookies();
        if (all == null) {
            return null;
        }
        for (Cookie cookie : all) {
            if (cookies.name().equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
