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

/**
 * Servicio encargado de gestionar las identidades externas (OAuth2/OIDC)
 * asociadas a los usuarios locales de la plataforma.
 *
 * Centraliza la resolución de usuarios durante el inicio de sesión externo,
 * la vinculación y desvinculación manual de cuentas y la aplicación de las
 * reglas de negocio e internacionalización de los mensajes de error.
 */
@Service
@RequiredArgsConstructor
public class OAuth2AccountService {

    /**
     * Repositorio JPA para consultar, persistir y eliminar identidades externas.
     */
    private final UserIdentityRepository userIdentityRepository;

    /**
     * Repositorio JPA para localizar usuarios locales por identificador o correo electrónico.
     */
    private final UserRepository userRepository;

    /**
     * Fuente de mensajes utilizada para resolver los textos de error según el idioma activo.
     */
    private final MessageSource messageSource;

    /**
     * Busca un usuario local a partir de su identificador único.
     *
     * @param userId identificador del usuario a consultar.
     * @return el {@link User} encontrado.
     * @throws IllegalArgumentException si no existe ningún usuario con el identificador indicado.
     */
    @Transactional(readOnly = true)
    public User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con id: " + userId));
    }

    /**
     * Obtiene la lista de identidades externas vinculadas a un usuario local,
     * ordenadas alfabéticamente por el nombre del proveedor.
     *
     * @param userId identificador del usuario local.
     * @return lista de {@link UserIdentity} asociadas al usuario.
     */
    @Transactional(readOnly = true)
    public List<UserIdentity> findByUserId(Long userId) {
        return userIdentityRepository.findByUserIdOrderByProviderAsc(userId);
    }

    /**
     * Resuelve el usuario local correspondiente a una autenticación externa OAuth2.
     *
     * Primero busca una identidad existente por proveedor e identificador externo,
     * actualizando sus metadatos e inicializando el usuario asociado si la encuentra.
     * Si no existe, busca un usuario local por correo electrónico verificado y crea
     * la vinculación automáticamente en caso de que el usuario aún no tenga ese proveedor.
     * Si no hay ninguna coincidencia, devuelve un {@link Optional} vacío.
     *
     * @param info datos normalizados del usuario devueltos por el proveedor externo.
     * @return un {@link Optional} con el {@link User} local resuelto, o vacío si no existe cuenta asociada.
     */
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

    /**
     * Vincula manualmente una cuenta externa al usuario local indicado.
     *
     * Impide que una misma identidad externa pertenezca a dos usuarios distintos
     * (Regla 1) y que un usuario vincule más de una cuenta del mismo proveedor
     * (Regla 2). Si la identidad ya pertenecía al propio usuario, actualiza sus
     * metadatos y la conserva sin duplicar registros.
     *
     * @param userId identificador del usuario local que realiza la vinculación.
     * @param info   datos normalizados de la cuenta externa a vincular.
     * @return el {@link User} local actualizado con la vinculación.
     * @throws IllegalArgumentException si el usuario indicado no existe.
     * @throws IllegalStateException    si la cuenta externa ya pertenece a otro usuario o el usuario ya tiene ese proveedor vinculado.
     */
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

    /**
     * Desvincula una identidad externa perteneciente al usuario local indicado.
     *
     * Comprueba que la identidad exista, pertenezca al usuario autenticado y que
     * no sea su único método de acceso si no dispone de contraseña local (Regla 3).
     *
     * @param userId     identificador del usuario local propietario de la identidad.
     * @param identityId identificador de la identidad externa que se desea desvincular.
     * @throws IllegalArgumentException si el usuario o la identidad externa no existen.
     * @throws IllegalStateException    si la identidad no pertenece al usuario o es su único método de acceso.
     */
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

    /**
     * Construye una nueva instancia de {@link UserIdentity} a partir de los datos
     * del usuario local y la información del proveedor externo, inicializando
     * las fechas de vinculación y último acceso al instante actual.
     *
     * @param user usuario local al que se asociará la identidad.
     * @param info datos normalizados del proveedor externo.
     * @return nueva entidad {@link UserIdentity} lista para persistirse.
     */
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

    /**
     * Actualiza la fecha de último inicio de sesión y los metadatos no vacíos
     * (nombre de usuario, correo electrónico y URL del avatar) de una identidad existente.
     *
     * @param identity identidad externa existente que se va a actualizar.
     * @param info     datos actualizados recibidos desde el proveedor externo.
     */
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

    /**
     * Recorta una cadena de texto si supera la longitud máxima permitida.
     *
     * @param value     cadena original, puede ser null.
     * @param maxLength longitud máxima permitida.
     * @return la cadena original si es null o no supera el límite, o la subcadena recortada.
     */
    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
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