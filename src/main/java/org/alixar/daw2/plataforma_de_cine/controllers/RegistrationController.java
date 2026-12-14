package org.alixar.daw2.plataforma_de_cine.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.alixar.daw2.plataforma_de_cine.dto.OAuth2RegisterForm;
import org.alixar.daw2.plataforma_de_cine.dto.RegisterForm;
import org.alixar.daw2.plataforma_de_cine.entities.User;
import org.alixar.daw2.plataforma_de_cine.handlers.CustomOAuth2SuccessHandler;
import org.alixar.daw2.plataforma_de_cine.oauth2.PendingOAuth2Registration;
import org.alixar.daw2.plataforma_de_cine.services.SignInService;
import org.alixar.daw2.plataforma_de_cine.services.UserRegistrationService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class RegistrationController {

    public static final String PENDING_REGISTRATION = CustomOAuth2SuccessHandler.PENDING_REGISTRATION;

    private final UserRegistrationService registrationService;
    private final SignInService signInService;

    // --- Registro clásico ---

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String processRegister(
            @Valid @ModelAttribute("registerForm") RegisterForm form,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            registrationService.registerLocal(form);
            return "redirect:/login?registered";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "register";
        }
    }

    // --- Registro con proveedor OAuth2 (Microsoft) ---

    @GetMapping("/register/oauth2")
    public String showOAuth2RegisterForm(HttpSession session, Model model) {
        PendingOAuth2Registration pending =
                (PendingOAuth2Registration) session.getAttribute(PENDING_REGISTRATION);

        if (pending == null) {
            return "redirect:/login";
        }

        OAuth2RegisterForm form = new OAuth2RegisterForm();
        form.setEmail(pending.getEmail());
        form.setFirstName(pending.getFirstName());
        form.setLastName(pending.getLastName());

        model.addAttribute("pending", pending);
        model.addAttribute("oauth2RegisterForm", form);
        return "register-oauth2";
    }

    @PostMapping("/register/oauth2")
    public String processOAuth2Register(
            @Valid @ModelAttribute("oauth2RegisterForm") OAuth2RegisterForm form,
            BindingResult bindingResult,
            HttpSession session,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {

        PendingOAuth2Registration pending =
                (PendingOAuth2Registration) session.getAttribute(PENDING_REGISTRATION);

        if (pending == null) {
            return "redirect:/login";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("pending", pending);
            return "register-oauth2";
        }

        try {
            User newUser = registrationService.registerOAuth2(pending, form);
            session.removeAttribute(PENDING_REGISTRATION);

            UserDetails userDetails = signInService.load(newUser.getEmail());
            signInService.signIn(userDetails, request, response);
            return "redirect:/";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("pending", pending);
            model.addAttribute("errorMessage", ex.getMessage());
            return "register-oauth2";
        }
    }
}