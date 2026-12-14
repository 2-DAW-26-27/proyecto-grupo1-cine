package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

public class MicrosoftUserInfo extends OAuth2UserInfo {

    public MicrosoftUserInfo(Map<String, Object> attributes) {
        super(attributes);
    }

    @Override
    public String getProvider() {
        return "microsoft";
    }

    @Override
    public String getId() {
        String sub = getStringAttribute("sub");
        if (sub != null && !sub.isBlank()) {
            return sub;
        }
        String oid = getStringAttribute("oid");
        if (oid != null && !oid.isBlank()) {
            return oid;
        }
        return getStringAttribute("id");
    }

    @Override
    public String getUsername() {
        String preferredUsername = getStringAttribute("preferred_username");
        if (preferredUsername != null && !preferredUsername.isBlank()) {
            return preferredUsername;
        }
        String email = getEmail();
        if (email != null && !email.isBlank()) {
            return email;
        }
        return getName();
    }

    @Override
    public String getEmail() {
        String email = getStringAttribute("email");
        if (email != null && !email.isBlank()) {
            return email;
        }
        String preferredUsername = getStringAttribute("preferred_username");
        if (preferredUsername != null && preferredUsername.contains("@")) {
            return preferredUsername;
        }
        return null;
    }

    @Override
    public boolean isEmailVerified() {
        Object verified = attributes.get("email_verified");
        if (verified instanceof Boolean b) {
            return b;
        }
        if (verified != null) {
            return Boolean.parseBoolean(verified.toString());
        }
        String email = getEmail();
        return email != null && !email.isBlank();
    }

    @Override
    public String getName() {
        String name = getStringAttribute("name");
        if (name != null && !name.isBlank()) {
            return name;
        }
        String givenName = getStringAttribute("given_name");
        String familyName = getStringAttribute("family_name");
        if (givenName != null || familyName != null) {
            return ((givenName != null ? givenName : "") + " " + (familyName != null ? familyName : "")).trim();
        }
        return getUsername();
    }

    @Override
    public String getAvatarUrl() {
        String picture = getStringAttribute("picture");
        return (picture != null && !picture.isBlank()) ? picture : null;
    }
}