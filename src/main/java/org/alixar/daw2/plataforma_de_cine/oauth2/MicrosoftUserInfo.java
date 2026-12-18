package org.alixar.daw2.plataforma_de_cine.oauth2;

import java.util.Map;

/**
 * Implementación de {@link OAuth2UserInfo} específica para cuentas de Microsoft
 * (cuentas personales y corporativas de Entra ID).
 *
 * Extrae y normaliza los  estándar de OpenID Connect devueltos por
 * Microsoft, aplicando alternativas de respaldo cuando algún atributo opcional
 * no está presente.
 */
public class MicrosoftUserInfo extends OAuth2UserInfo {

    /**
     * Crea una nueva instancia con los atributos devueltos por Microsoft.
     *
     * @param attributes mapa de claims y atributos del usuario autenticado.
     */
    public MicrosoftUserInfo(Map<String, Object> attributes) {
        super(attributes);
    }

    /**
     * Devuelve el identificador interno del proveedor.
     *
     * @return cadena constante "microsoft".
     */
    @Override
    public String getProvider() {
        return "microsoft";
    }

    /**
     * Obtiene el identificador único del usuario en Microsoft.
     * Comprueba primero el claim sub, después oid y, si ninguno tiene valor,
     * devuelve el atributo id.
     *
     * @return identificador único del usuario o null si ninguno está presente.
     */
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

    /**
     * Obtiene el nombre de usuario visible de la cuenta de Microsoft.
     * Prioriza preferred_username; si falta o está en blanco, recurre a
     * getEmail() y, en último caso, a getName().
     *
     * @return nombre de usuario o valor de respaldo.
     */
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

    /**
     * Obtiene el correo electrónico del usuario en Microsoft.
     * Usa el claim email si tiene valor; si no, utiliza preferred_username
     * cuando contiene el carácter "@".
     *
     * @return correo electrónico del usuario o null si no se puede determinar.
     */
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

    /**
     * Indica si el correo electrónico se considera verificado.
     * Si existe email_verified, evalúa su valor booleano (o lo convierte desde
     * cadena mediante Boolean.parseBoolean); si el claim se omite, devuelve
     * true cuando getEmail() devuelve un correo no vacío.
     *
     * @return true si el correo se considera verificado, false en caso contrario.
     */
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

    /**
     * Obtiene el nombre completo para mostrar del usuario.
     * Comprueba primero el claim name; si falta o está en blanco y existe
     * given_name o family_name, los concatena eliminando espacios sobrantes.
     * Si ninguno está presente, devuelve el resultado de getUsername().
     *
     * @return nombre para mostrar o valor de respaldo.
     */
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

    /**
     * Obtiene la URL de la imagen de perfil desde el claim picture.
     *
     * @return URL del avatar o null si no está disponible o está en blanco.
     */
    @Override
    public String getAvatarUrl() {
        String picture = getStringAttribute("picture");
        return (picture != null && !picture.isBlank()) ? picture : null;
    }
}