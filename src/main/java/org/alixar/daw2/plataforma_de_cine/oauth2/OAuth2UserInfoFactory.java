package org.alixar.daw2.plataforma_de_cine.oauth2;

import org.springframework.security.oauth2.core.user.OAuth2User;

/**
 * Factoría encargada de crear la implementación adecuada de {@link OAuth2UserInfo}
 * según el identificador del proveedor OAuth2/OIDC utilizado en la autenticación.
 */
public class OAuth2UserInfoFactory {

    /**
     * Constructor privado para evitar la instanciación de esta clase.
     */
    private OAuth2UserInfoFactory() {
    }

    /**
     * Crea y devuelve una instancia de {@link OAuth2UserInfo} adaptada al proveedor indicado.
     * Convierte registrationId a minúsculas: para "microsoft" devuelve una instancia de
     * {@link MicrosoftUserInfo} y, para cualquier otro proveedor, recurre a {@link GenericUserInfo}
     * usando oAuth2User.getName() como identificador de respaldo.
     *
     * @param registrationId identificador del registro del proveedor configurado en Spring Security.
     * @param oAuth2User     usuario autenticado devuelto por el proveedor externo.
     * @return instancia de {@link OAuth2UserInfo} correspondiente al proveedor.
     */
    public static OAuth2UserInfo from(String registrationId, OAuth2User oAuth2User) {
        return switch (registrationId.toLowerCase()) {
            case "microsoft" -> new MicrosoftUserInfo(oAuth2User.getAttributes());
            default -> new GenericUserInfo(registrationId, oAuth2User.getName(), oAuth2User.getAttributes());
        };
    }
}