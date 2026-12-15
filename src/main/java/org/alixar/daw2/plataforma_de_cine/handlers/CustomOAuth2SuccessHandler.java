package org.alixar.daw2.plataforma_de_cine.handlers;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.alixar.daw2.plataforma_de_cine.entities.User;
import org.alixar.daw2.plataforma_de_cine.oauth2.OAuth2UserInfo;
import org.alixar.daw2.plataforma_de_cine.oauth2.OAuth2UserInfoFactory;
import org.alixar.daw2.plataforma_de_cine.services.OAuth2AccountService;
import org.alixar.daw2.plataforma_de_cine.services.SignInService;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CustomOAuth2SuccessHandler implements AuthenticationSuccessHandler {

    public static final String LINKING_USER_ID = "OAUTH2_LINKING_USER_ID";
    public static final String LINKING_ERROR_MESSAGE = "OAUTH2_LINKING_ERROR";
    public static final String LINKING_SUCCESS_MESSAGE = "OAUTH2_LINKING_SUCCESS";

    private final OAuth2AccountService accountService;
    private final SignInService signInService;
    private final MessageSource messageSource;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
        String provider = token.getAuthorizedClientRegistrationId();
        OAuth2UserInfo info = OAuth2UserInfoFactory.from(provider, token.getPrincipal());

        HttpSession session = request.getSession();

        // Caso A: el usuario ya tenía sesión y está vinculando una cuenta
        Long linkingUserId = (Long) session.getAttribute(LINKING_USER_ID);
        if (linkingUserId != null) {
            session.removeAttribute(LINKING_USER_ID);
            try {
                User linkedUser = accountService.link(linkingUserId, info);
                UserDetails userDetails = signInService.load(linkedUser.getEmail());
                signInService.signIn(userDetails, request, response);
                request.getSession().setAttribute(
                        LINKING_SUCCESS_MESSAGE,
                        getMessage("oauth2.success.linked")
                );
            } catch (IllegalArgumentException | IllegalStateException ex) {
                User currentUser = accountService.findUserById(linkingUserId);
                UserDetails userDetails = signInService.load(currentUser.getEmail());
                signInService.signIn(userDetails, request, response);
                request.getSession().setAttribute(LINKING_ERROR_MESSAGE, ex.getMessage());
            }
            response.sendRedirect("/accounts");
            return;
        }

        Optional<User> user = accountService.resolveUser(info);

        // Caso C: cuenta no registrada -> cerrar sesión temporal y devolver al login con error
        if (user.isEmpty()) {
            signInService.signOut(request, response);
            HttpSession newSession = request.getSession(true);
            newSession.setAttribute(
                    CustomOAuth2FailureHandler.OAUTH2_ERROR_MESSAGE,
                    getMessage("oauth2.error.accountNotFound")
            );
            response.sendRedirect("/login");
            return;
        }

        // Caso B: login normal como el usuario local, con sus roles
        UserDetails userDetails = signInService.load(user.get().getEmail());
        signInService.signIn(userDetails, request, response);
        response.sendRedirect("/");
    }

    private String getMessage(String code, Object... args) {
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}