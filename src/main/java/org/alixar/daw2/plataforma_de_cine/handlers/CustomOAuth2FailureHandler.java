package org.alixar.daw2.plataforma_de_cine.handlers;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomOAuth2FailureHandler implements AuthenticationFailureHandler {

    public static final String OAUTH2_ERROR_MESSAGE = "OAUTH2_ERROR_MESSAGE";

    private final MessageSource messageSource;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        String errorMessage = resolveErrorMessage(exception);
        log.warn("Fallo en la autenticación OAuth2: {} ({})", errorMessage, exception.getMessage());

        SecurityContextHolder.clearContext();

        HttpSession existingSession = request.getSession(false);
        if (existingSession != null) {
            existingSession.invalidate();
        }

        HttpSession newSession = request.getSession(true);
        newSession.setAttribute(OAUTH2_ERROR_MESSAGE, errorMessage);

        response.sendRedirect("/login");
    }

    private String resolveErrorMessage(AuthenticationException exception) {
        if (exception instanceof DisabledException || exception.getCause() instanceof DisabledException) {
            return getMessage("oauth2.error.accountDisabledContactAdmin");
        }

        if (exception instanceof OAuth2AuthenticationException oauth2Ex) {
            OAuth2Error error = oauth2Ex.getError();
            String errorCode = error != null ? error.getErrorCode() : "";

            return switch (errorCode) {
                case "access_denied" ->
                        getMessage("oauth2.error.accessDenied");
                case "invalid_client", "unauthorized_client" ->
                        getMessage("oauth2.error.invalidClient");
                case "user_disabled" ->
                        getMessage("oauth2.error.accountDisabled");
                default -> {
                    if (error != null && error.getDescription() != null) {
                        yield getMessage("oauth2.error.genericWithDescription", error.getDescription());
                    }
                    yield getMessage("oauth2.error.generic");
                }
            };
        }

        return getMessage("oauth2.error.authenticationFailed");
    }

    private String getMessage(String code, Object... args) {
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}