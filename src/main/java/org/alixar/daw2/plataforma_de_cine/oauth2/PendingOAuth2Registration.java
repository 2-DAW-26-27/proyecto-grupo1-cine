package org.alixar.daw2.plataforma_de_cine.oauth2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingOAuth2Registration implements Serializable {

    private String provider;
    private String providerUserId;
    private String providerUsername;
    private String email;
    private boolean emailVerified;
    private String name;
    private String firstName;
    private String lastName;
    private String avatarUrl;

    public static PendingOAuth2Registration from(OAuth2UserInfo info) {
        Map<String, Object> attrs = info.getAttributes();

        String givenName = attrs.get("given_name") != null ? attrs.get("given_name").toString().trim() : null;
        String familyName = attrs.get("family_name") != null ? attrs.get("family_name").toString().trim() : null;

        if ((givenName == null || givenName.isBlank()) && info.getName() != null && !info.getName().isBlank()) {
            String fullName = info.getName().trim();
            int spaceIdx = fullName.indexOf(' ');
            if (spaceIdx > 0) {
                givenName = fullName.substring(0, spaceIdx).trim();
                if (familyName == null || familyName.isBlank()) {
                    familyName = fullName.substring(spaceIdx + 1).trim();
                }
            } else {
                givenName = fullName;
            }
        }

        return PendingOAuth2Registration.builder()
                .provider(info.getProvider())
                .providerUserId(info.getId())
                .providerUsername(info.getUsername())
                .email(info.getEmail())
                .emailVerified(info.isEmailVerified())
                .name(info.getName())
                .firstName(givenName)
                .lastName(familyName)
                .avatarUrl(info.getAvatarUrl())
                .build();
    }
}