package org.alixar.daw2.plataforma_de_cine.controllers;

import jakarta.servlet.http.HttpSession;
import org.alixar.daw2.plataforma_de_cine.handlers.CustomOAuth2FailureHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
public class LoginController {

    private final ClientRegistrationRepository clients;

    public LoginController(@Autowired(required = false) ClientRegistrationRepository clients) {
        this.clients = clients;
    }

    @GetMapping("/login")
    public String login(HttpSession session, Model model) {
        Object oauth2Error = session.getAttribute(CustomOAuth2FailureHandler.OAUTH2_ERROR_MESSAGE);
        if (oauth2Error != null) {
            model.addAttribute("oauth2Error", oauth2Error.toString());
            session.removeAttribute(CustomOAuth2FailureHandler.OAUTH2_ERROR_MESSAGE);


        }

        model.addAttribute("providers", getActiveProviders());
        return "login";
    }

    private List<ClientRegistration> getActiveProviders() {
        List<ClientRegistration> providers = new ArrayList<>();
        if (clients instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item instanceof ClientRegistration registration) {
                    providers.add(registration);
                }
            }
        }
        return providers;
    }
}