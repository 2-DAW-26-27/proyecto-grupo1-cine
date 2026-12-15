package org.alixar.daw2.plataforma_de_cine.controllers;

import jakarta.servlet.http.HttpSession;
import org.alixar.daw2.plataforma_de_cine.entities.User;
import org.alixar.daw2.plataforma_de_cine.entities.UserIdentity;
import org.alixar.daw2.plataforma_de_cine.handlers.CustomOAuth2SuccessHandler;
import org.alixar.daw2.plataforma_de_cine.repositories.UserRepository;
import org.alixar.daw2.plataforma_de_cine.services.OAuth2AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/accounts")
public class AccountController {

    private final OAuth2AccountService accountService;
    private final UserRepository userRepository;
    private final ClientRegistrationRepository clients;
    private final MessageSource messageSource;

    public AccountController(
            OAuth2AccountService accountService,
            UserRepository userRepository,
            @Autowired(required = false) ClientRegistrationRepository clients,
            MessageSource messageSource) {
        this.accountService = accountService;
        this.userRepository = userRepository;
        this.clients = clients;
        this.messageSource = messageSource;
    }

    @GetMapping
    public String showAccounts(Authentication authentication, HttpSession session, Model model) {
        User user = getCurrentUser(authentication);
        List<UserIdentity> identities = accountService.findByUserId(user.getId());

        Set<String> linkedProviders = identities.stream()
                .map(UserIdentity::getProvider)
                .collect(Collectors.toSet());

        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        boolean canUnlink = hasPassword || identities.size() > 1;

        Object linkingSuccess = session.getAttribute(CustomOAuth2SuccessHandler.LINKING_SUCCESS_MESSAGE);
        if (linkingSuccess != null) {
            model.addAttribute("successMessage", linkingSuccess.toString());
            session.removeAttribute(CustomOAuth2SuccessHandler.LINKING_SUCCESS_MESSAGE);
        }

        Object linkingError = session.getAttribute(CustomOAuth2SuccessHandler.LINKING_ERROR_MESSAGE);
        if (linkingError != null) {
            model.addAttribute("errorMessage", linkingError.toString());
            session.removeAttribute(CustomOAuth2SuccessHandler.LINKING_ERROR_MESSAGE);
        }

        model.addAttribute("user", user);
        model.addAttribute("identities", identities);
        model.addAttribute("linkedProviders", linkedProviders);
        model.addAttribute("activeProviders", getActiveProviders());
        model.addAttribute("hasPassword", hasPassword);
        model.addAttribute("canUnlink", canUnlink);

        return "accounts";
    }

    @GetMapping("/link/{provider}")
    public String startLinking(
            @PathVariable String provider,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String normalizedProvider = provider.toLowerCase();
        if (!getActiveProviders().contains(normalizedProvider)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    getMessage("accounts.error.providerUnavailable", provider)
            );
            return "redirect:/accounts";
        }

        User user = getCurrentUser(authentication);
        session.setAttribute(CustomOAuth2SuccessHandler.LINKING_USER_ID, user.getId());

        return "redirect:/oauth2/authorization/" + normalizedProvider;
    }

    @PostMapping("/unlink/{id}")
    public String unlinkAccount(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = getCurrentUser(authentication);
        try {
            accountService.unlink(user.getId(), id);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    getMessage("accounts.success.unlinked")
            );
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/accounts";
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado: " + authentication.getName()));
    }

    private List<String> getActiveProviders() {
        List<String> providers = new ArrayList<>();
        if (clients instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item instanceof ClientRegistration registration) {
                    providers.add(registration.getRegistrationId());
                }
            }
        }
        return providers;
    }

    private String getMessage(String code, Object... args) {
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}