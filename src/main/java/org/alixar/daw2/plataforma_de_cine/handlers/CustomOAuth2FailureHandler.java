package org.alixar.daw2.plataforma_de_cine.handlers;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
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
public class CustomOAuth2FailureHandler implements AuthenticationFailureHandler {

    public static final String OAUTH2_ERROR_MESSAGE = "OAUTH2_ERROR_MESSAGE";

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
            return "Tu cuenta de usuario está deshabilitada. Contacta con el administrador.";
        }

        if (exception instanceof OAuth2AuthenticationException oauth2Ex) {
            OAuth2Error error = oauth2Ex.getError();
            String errorCode = error != null ? error.getErrorCode() : "";

            return switch (errorCode) {
                case "access_denied" ->
                        "Has cancelado el inicio de sesión con el proveedor externo.";
                case "invalid_client", "unauthorized_client" ->
                        "Credenciales OAuth2 incorrectas o cliente no autorizado. Revisa la configuración del proveedor.";
                case "user_disabled" ->
                        "Tu cuenta de usuario está deshabilitada.";
                default ->
                        "No se pudo completar el inicio de sesión con el proveedor externo"
                                + (error != null && error.getDescription() != null
                                ? ": " + error.getDescription()
                                : ".");
            };
        }

        return "Error al autenticar con el proveedor externo. Inténtalo de nuevo.";
    }
}