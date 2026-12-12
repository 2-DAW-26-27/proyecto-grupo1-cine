package org.alixar.daw2.plataforma_de_cine.oauth2;

import org.springframework.security.oauth2.core.user.OAuth2User;

public class OAuth2UserInfoFactory {

    private OAuth2UserInfoFactory() {
    }

    public static OAuth2UserInfo from(String registrationId, OAuth2User oAuth2User) {
        return switch (registrationId.toLowerCase()) {
            case "microsoft" -> new MicrosoftUserInfo(oAuth2User.getAttributes());
            default -> new GenericUserInfo(registrationId, oAuth2User.getName(), oAuth2User.getAttributes());
        };
    }
}