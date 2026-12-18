package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

/**
 * Clase base abstracta que define el contrato común para acceder a los datos
 * de un usuario autenticado mediante un proveedor OAuth2/OIDC.
 *
 * Cada proveedor concreto implementa estos métodos para normalizar sus propios
 * atributos y claims hacia una estructura uniforme utilizada por la aplicación.
 */
public abstract class OAuth2UserInfo {

    /**
     * Mapa de atributos y claims devuelto por el proveedor externo.
     */
    protected final Map<String, Object> attributes;

    /**
     * Inicializa los atributos del usuario externo.
     * Si el mapa recibido es null, se asigna un mapa vacío inmutable.
     *
     * @param attributes mapa de atributos proporcionado por el proveedor OAuth2.
     */
    protected OAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes != null ? attributes : Map.of();
    }

    /**
     * Devuelve el mapa completo de atributos del usuario externo.
     *
     * @return mapa de atributos devuelto por el proveedor.
     */
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    /**
     * Devuelve el identificador interno del proveedor OAuth2.
     *
     * @return nombre identificador del proveedor.
     */
    public abstract String getProvider();

    /**
     * Obtiene el identificador único del usuario dentro del proveedor externo.
     *
     * @return identificador único del usuario.
     */
    public abstract String getId();

    /**
     * Obtiene el nombre de usuario visible proporcionado por el proveedor.
     *
     * @return nombre de usuario del proveedor.
     */
    public abstract String getUsername();

    /**
     * Obtiene el correo electrónico asociado a la cuenta externa.
     *
     * @return correo electrónico o null si no está disponible.
     */
    public abstract String getEmail();

    /**
     * Indica si el correo electrónico del usuario se considera verificado
     * por el proveedor externo.
     *
     * @return true si el correo está verificado, false en caso contrario.
     */
    public abstract boolean isEmailVerified();

    /**
     * Obtiene el nombre completo o para mostrar del usuario.
     *
     * @return nombre del usuario.
     */
    public abstract String getName();

    /**
     * Obtiene la URL de la imagen de perfil o avatar del usuario.
     *
     * @return URL del avatar o null si no está disponible.
     */
    public abstract String getAvatarUrl();

    /**
     * Recupera el valor de un atributo como cadena de texto.
     *
     * @param key nombre de la clave del atributo a consultar.
     * @return representación en texto del valor o null si el atributo no existe o es null.
     */
    protected String getStringAttribute(String key) {
        Object value = attributes.get(key);
        return value != null ? value.toString() : null;
    }
}