package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

public class GenericUserInfo extends OAuth2UserInfo {

    private final String provider;
    private final String defaultId;

    public GenericUserInfo(String provider, String defaultId, Map<String, Object> attributes) {
        super(attributes);
        this.provider = provider;
        this.defaultId = defaultId;
    }

    @Override
    public String getProvider() {
        return provider;
    }

    @Override
    public String getId() {
        String sub = getStringAttribute("sub");
        if (sub != null && !sub.isBlank()) {
            return sub;
        }
        String id = getStringAttribute("id");
        if (id != null && !id.isBlank()) {
            return id;
        }
        return defaultId;
    }

    @Override
    public String getUsername() {
        for (String key : new String[]{"preferred_username", "username", "login", "email", "name"}) {
            String val = getStringAttribute(key);
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        return getId();
    }

    @Override
    public String getEmail() {
        return getStringAttribute("email");
    }

    @Override
    public boolean isEmailVerified() {
        Object verified = attributes.get("email_verified");
        if (verified instanceof Boolean b) {
            return b;
        }
        Object verifiedAlt = attributes.get("verified");
        if (verifiedAlt instanceof Boolean b) {
            return b;
        }
        return false;
    }

    @Override
    public String getName() {
        String name = getStringAttribute("name");
        return (name != null && !name.isBlank()) ? name : getUsername();
    }

    @Override
    public String getAvatarUrl() {
        for (String key : new String[]{"picture", "avatar_url", "avatar"}) {
            String val = getStringAttribute(key);
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        return null;
    }
}