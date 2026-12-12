package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

public abstract class OAuth2UserInfo {

    protected final Map<String, Object> attributes;

    protected OAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes != null ? attributes : Map.of();
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public abstract String getProvider();

    public abstract String getId();

    public abstract String getUsername();

    public abstract String getEmail();

    public abstract boolean isEmailVerified();

    public abstract String getName();

    public abstract String getAvatarUrl();

    protected String getStringAttribute(String key) {
        Object value = attributes.get(key);
        return value != null ? value.toString() : null;
    }
}