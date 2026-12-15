package org.alixar.daw2.plataforma_de_cine.services;

import lombok.RequiredArgsConstructor;
import org.alixar.daw2.plataforma_de_cine.entities.User;
import org.alixar.daw2.plataforma_de_cine.entities.UserIdentity;
import org.alixar.daw2.plataforma_de_cine.oauth2.OAuth2UserInfo;
import org.alixar.daw2.plataforma_de_cine.repositories.UserIdentityRepository;
import org.alixar.daw2.plataforma_de_cine.repositories.UserRepository;
import org.hibernate.Hibernate;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OAuth2AccountService {

    private final UserIdentityRepository userIdentityRepository;
    private final UserRepository userRepository;
    private final MessageSource messageSource;

    @Transactional(readOnly = true)
    public User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con id: " + userId));
    }

    @Transactional(readOnly = true)
    public List<UserIdentity> findByUserId(Long userId) {
        return userIdentityRepository.findByUserIdOrderByProviderAsc(userId);
    }

    @Transactional
    public Optional<User> resolveUser(OAuth2UserInfo info) {
        String provider = info.getProvider().toLowerCase();
        String providerUserId = info.getId();

        // 1. Buscar por (provider, provider_user_id)
        Optional<UserIdentity> existingIdentity =
                userIdentityRepository.findByProviderAndProviderUserId(provider, providerUserId);

        if (existingIdentity.isPresent()) {
            UserIdentity identity = existingIdentity.get();
            updateIdentityMetadata(identity, info);
            userIdentityRepository.save(identity);
            User user = identity.getUser();
            Hibernate.initialize(user);
            return Optional.of(user);
        }

        // 2. Buscar usuario local por email si el proveedor garantiza que está verificado
        String email = info.getEmail();
        if (email != null && !email.isBlank() && info.isEmailVerified()) {
            Optional<User> existingUser = userRepository.findByEmail(email.trim());
            if (existingUser.isPresent()) {
                User user = existingUser.get();
                if (!userIdentityRepository.existsByUserIdAndProvider(user.getId(), provider)) {
                    UserIdentity newIdentity = buildIdentity(user, info);
                    userIdentityRepository.save(newIdentity);
                }
                return Optional.of(user);
            }
        }

        // 3. No existe coincidencia -> devolver vacío
        return Optional.empty();
    }

    @Transactional
    public User link(Long userId, OAuth2UserInfo info) {
        User user = findUserById(userId);
        String provider = info.getProvider().toLowerCase();
        String providerUserId = info.getId();

        // Regla 1: una cuenta externa no puede pertenecer a dos usuarios
        Optional<UserIdentity> existingExternal =
                userIdentityRepository.findByProviderAndProviderUserId(provider, providerUserId);

        if (existingExternal.isPresent()) {
            UserIdentity identity = existingExternal.get();
            if (!identity.getUser().getId().equals(userId)) {
                throw new IllegalStateException(
                        getMessage("oauth2.error.accountAlreadyLinkedToOther", provider)
                );
            }
            updateIdentityMetadata(identity, info);
            userIdentityRepository.save(identity);
            return user;
        }

        // Regla 2: un usuario solo puede tener una cuenta de cada proveedor
        if (userIdentityRepository.existsByUserIdAndProvider(userId, provider)) {
            throw new IllegalStateException(
                    getMessage("oauth2.error.providerAlreadyLinked", provider)
            );
        }

        UserIdentity newIdentity = buildIdentity(user, info);
        userIdentityRepository.save(newIdentity);
        return user;
    }

    @Transactional
    public void unlink(Long userId, Long identityId) {
        User user = findUserById(userId);
        UserIdentity identity = userIdentityRepository.findById(identityId)
                .orElseThrow(() -> new IllegalArgumentException(
                        getMessage("oauth2.error.identityNotFound")
                ));

        if (!identity.getUser().getId().equals(userId)) {
            throw new IllegalStateException(
                    getMessage("oauth2.error.unlinkUnauthorized")
            );
        }

        // Regla 3: no se puede desvincular el último método de acceso de un usuario sin contraseña
        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        long linkedCount = userIdentityRepository.countByUserId(userId);

        if (!hasPassword && linkedCount <= 1) {
            throw new IllegalStateException(
                    getMessage("oauth2.error.cannotUnlinkOnlyAuthMethod")
            );
        }

        userIdentityRepository.delete(identity);
    }

    private UserIdentity buildIdentity(User user, OAuth2UserInfo info) {
        LocalDateTime now = LocalDateTime.now();
        return UserIdentity.builder()
                .provider(info.getProvider().toLowerCase())
                .providerUserId(info.getId())
                .providerUsername(info.getUsername())
                .email(info.getEmail())
                .avatarUrl(truncate(info.getAvatarUrl(), 500))
                .linkedAt(now)
                .lastLoginAt(now)
                .user(user)
                .build();
    }

    private void updateIdentityMetadata(UserIdentity identity, OAuth2UserInfo info) {
        identity.setLastLoginAt(LocalDateTime.now());
        if (info.getUsername() != null && !info.getUsername().isBlank()) {
            identity.setProviderUsername(info.getUsername());
        }
        if (info.getEmail() != null && !info.getEmail().isBlank()) {
            identity.setEmail(info.getEmail());
        }
        if (info.getAvatarUrl() != null && !info.getAvatarUrl().isBlank()) {
            identity.setAvatarUrl(truncate(info.getAvatarUrl(), 500));
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private String getMessage(String code, Object... args) {
        return messageSource.getMessage(code, args, LocaleContextHolder.getLocale());
    }
}