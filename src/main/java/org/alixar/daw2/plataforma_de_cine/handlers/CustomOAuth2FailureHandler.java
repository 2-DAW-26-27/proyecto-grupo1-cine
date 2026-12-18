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

/**
 * Manejador personalizado para fallos en el proceso de autenticación OAuth2.
 *
 * Ante un error de inicio de sesión con un proveedor externo, resuelve un mensaje
 * internacionalizado acorde a la causa, registra la incidencia en el log, limpia el
 * contexto de seguridad, reinicia la sesión HTTP para evitar residuos y redirige
 * al usuario a {@code /login} mostrando el aviso correspondiente.
 *
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CustomOAuth2FailureHandler implements AuthenticationFailureHandler {

    /**
     * Nombre del atributo de sesión en el que se almacena el mensaje de error
     * para mostrarlo tras la redirección a {@code /login}.
     */
    public static final String OAUTH2_ERROR_MESSAGE = "OAUTH2_ERROR_MESSAGE";

    /**
     * Fuente de mensajes utilizada para resolver los textos de error según el idioma activo.
     */
    private final MessageSource messageSource;

    /**
     * Gestiona una autenticación OAuth2 fallida.
     *
     * Resuelve el mensaje traducido antes de invalidar la sesión actual, registra el fallo
     * como advertencia, limpia {@link SecurityContextHolder}, crea una sesión nueva con
     * el atributo {@link #OAUTH2_ERROR_MESSAGE} y redirige a {@code /login}.
     *
     *
     * @param request   petición HTTP que originó el intento de autenticación.
     * @param response  respuesta HTTP utilizada para efectuar la redirección.
     * @param exception excepción de autenticación lanzada por Spring Security.
     * @throws IOException      si ocurre un error de entrada/salida al redirigir la respuesta.
     * @throws ServletException si ocurre un error general del servlet durante el manejo del fallo.
     */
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

    /**
     * Traduce la excepción de autenticación recibida a un mensaje legible e internacionalizado
     * para el usuario final.
     *
     * Contempla cuentas deshabilitadas ({@link DisabledException} o código {@code user_disabled}),
     * cancelación por parte del usuario ({@code access_denied}), credenciales o cliente no válidos
     * ({@code invalid_client}, {@code unauthorized_client}), errores OAuth2 genéricos (con o sin
     * descripción) y cualquier otro fallo de autenticación.
     *
     *
     * @param exception excepción de autenticación capturada.
     * @return mensaje de error localizado listo para mostrarse en la interfaz.
     */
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

    /**
     * Obtiene un mensaje traducido desde {@link #messageSource} usando el idioma activo
     * en {@link LocaleContextHolder}.
     *
     * @param code clave del mensaje en los ficheros de propiedades.
     * @param args argumentos opcionales para sustituir los marcadores del mensaje.
     * @return texto traducido correspondiente a la clave y al idioma actual.
     */
    private String getMessage(String code, Object... args) {
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}