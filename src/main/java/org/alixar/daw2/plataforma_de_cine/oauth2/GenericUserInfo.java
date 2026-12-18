package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

/**
 * Implementación genérica de {@link OAuth2UserInfo} para proveedores OAuth2/OIDC
 * que no cuentan con una clase específica.
 *
 * Extrae los datos básicos del usuario comprobando los nombres de atributos más
 * habituales del estándar y aplicando valores de respaldo cuando faltan.
 */
public class GenericUserInfo extends OAuth2UserInfo {

    /**
     * Identificador del proveedor OAuth2 asociado a estos atributos.
     */
    private final String provider;

    /**
     * Identificador por defecto del usuario si no existen los atributos sub ni id.
     */
    private final String defaultId;

    /**
     * Crea una nueva instancia de información genérica de usuario OAuth2.
     *
     * @param provider   identificador del proveedor externo.
     * @param defaultId  identificador de respaldo del usuario.
     * @param attributes mapa de atributos devuelto por el proveedor.
     */
    public GenericUserInfo(String provider, String defaultId, Map<String, Object> attributes) {
        super(attributes);
        this.provider = provider;
        this.defaultId = defaultId;
    }

    /**
     * Devuelve el identificador del proveedor OAuth2.
     *
     * @return nombre del proveedor.
     */
    @Override
    public String getProvider() {
        return provider;
    }

    /**
     * Obtiene el identificador único del usuario en el proveedor externo.
     * Comprueba primero el atributo sub, después id y, si ambos faltan o están
     * en blanco, devuelve defaultId.
     *
     * @return identificador único del usuario.
     */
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

    /**
     * Obtiene el nombre de usuario visible del proveedor externo.
     * Busca en orden los atributos preferred_username, username, login, email y name;
     * si ninguno tiene valor, devuelve el resultado de getId().
     *
     * @return nombre de usuario o identificador de respaldo.
     */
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

    /**
     * Obtiene el correo electrónico del usuario desde el atributo email.
     *
     * @return correo electrónico o null si no está presente.
     */
    @Override
    public String getEmail() {
        return getStringAttribute("email");
    }

    /**
     * Indica si el correo electrónico está verificado por el proveedor.
     * Comprueba los atributos email_verified y verified cuando son de tipo Boolean;
     * en caso contrario devuelve false.
     *
     * @return true si el correo figura como verificado, false en caso contrario.
     */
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

    /**
     * Obtiene el nombre para mostrar del usuario.
     * Devuelve el atributo name si no está vacío; en caso contrario recurre a getUsername().
     *
     * @return nombre del usuario o su nombre de usuario como respaldo.
     */
    @Override
    public String getName() {
        String name = getStringAttribute("name");
        return (name != null && !name.isBlank()) ? name : getUsername();
    }

    /**
     * Obtiene la URL del avatar del usuario.
     * Busca en orden los atributos picture, avatar_url y avatar.
     *
     * @return URL de la imagen de perfil o null si no está disponible.
     */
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