package org.alixar.daw2.plataforma_de_cine.services;

import lombok.RequiredArgsConstructor;
import org.alixar.daw2.plataforma_de_cine.dto.OAuth2RegisterForm;
import org.alixar.daw2.plataforma_de_cine.dto.RegisterForm;
import org.alixar.daw2.plataforma_de_cine.entities.Role;
import org.alixar.daw2.plataforma_de_cine.entities.User;
import org.alixar.daw2.plataforma_de_cine.entities.UserIdentity;
import org.alixar.daw2.plataforma_de_cine.oauth2.PendingOAuth2Registration;
import org.alixar.daw2.plataforma_de_cine.repositories.RoleRepository;
import org.alixar.daw2.plataforma_de_cine.repositories.UserIdentityRepository;
import org.alixar.daw2.plataforma_de_cine.repositories.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserIdentityRepository userIdentityRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User registerLocal(RegisterForm form) {
        String email = form.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con el correo: " + email);
        }

        Role userRole = getDefaultUserRole();

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setEnabled(true);
        user.setFirstName(form.getFirstName().trim());
        user.setLastName(form.getLastName().trim());
        user.setRoles(Set.of(userRole));

        return userRepository.save(user);
    }

    @Transactional
    public User registerOAuth2(PendingOAuth2Registration pending, OAuth2RegisterForm form) {
        String email = (pending.isEmailVerified() && pending.getEmail() != null && !pending.getEmail().isBlank())
                ? pending.getEmail().trim().toLowerCase()
                : form.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con el correo: " + email);
        }

        Role userRole = getDefaultUserRole();

        User user = new User();
        user.setEmail(email);
        user.setPassword(null);
        user.setEnabled(true);
        user.setFirstName(form.getFirstName().trim());
        user.setLastName(form.getLastName() != null ? form.getLastName().trim() : null);
        user.setImage(truncate(pending.getAvatarUrl(), 255));
        user.setRoles(Set.of(userRole));

        User savedUser = userRepository.save(user);

        LocalDateTime now = LocalDateTime.now();
        UserIdentity identity = UserIdentity.builder()
                .provider(pending.getProvider().toLowerCase())
                .providerUserId(pending.getProviderUserId())
                .providerUsername(pending.getProviderUsername())
                .email(email)
                .avatarUrl(truncate(pending.getAvatarUrl(), 500))
                .linkedAt(now)
                .lastLoginAt(now)
                .user(savedUser)
                .build();

        userIdentityRepository.save(identity);
        savedUser.getIdentities().add(identity);

        return savedUser;
    }

    private Role getDefaultUserRole() {
        return roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("No se encontró el rol ROLE_USER en la base de datos."));
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}