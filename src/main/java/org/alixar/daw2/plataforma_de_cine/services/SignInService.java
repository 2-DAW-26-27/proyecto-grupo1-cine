package org.alixar.daw2.plataforma_de_cine.services;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

/**
 * Servicio auxiliar encargado de gestionar el inicio y el cierre de sesión local
 * en Spring Security tras la autenticación o vinculación mediante OAuth2.
 *
 * Permite cargar los detalles reales del usuario desde la base de datos, persistir
 * explícitamente el {@link SecurityContext} en la sesión HTTP y limpiar la sesión
 * cuando sea necesario revocar un acceso temporal.
 */
@Service
@RequiredArgsConstructor
public class SignInService {

    /**
     * Servicio utilizado para cargar la información y los roles del usuario local
     * a partir de su correo electrónico.
     */
    private final CustomUserDetailsService userDetailsService;

    /**
     * Repositorio encargado de almacenar el {@link SecurityContext} en la sesión HTTP
     * para que la autenticación se mantenga entre peticiones y redirecciones.
     */
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    /**
     * Carga los detalles y permisos del usuario local correspondientes al correo indicado.
     *
     * @param email correo electrónico del usuario que se desea autenticar.
     * @return objeto {@link UserDetails} con los datos y roles del usuario.
     */
    public UserDetails load(String email) {
        return userDetailsService.loadUserByUsername(email);
    }

    /**
     * Autentica al usuario en la sesión actual de Spring Security.
     *
     * Crea un {@link UsernamePasswordAuthenticationToken} con los datos y autoridades
     * del usuario, lo establece en un {@link SecurityContext} vacío dentro de
     * {@link SecurityContextHolder} y guarda explícitamente dicho contexto en la sesión HTTP.
     *
     * @param userDetails datos y permisos del usuario local a autenticar.
     * @param request     petición HTTP actual.
     * @param response    respuesta HTTP asociada.
     */
    public void signIn(UserDetails userDetails, HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(context, request, response);
    }

    /**
     * Cierra la sesión actual de Spring Security y limpia el contexto de autenticación
     * mediante {@link SecurityContextLogoutHandler}.
     *
     * @param request  petición HTTP cuya sesión se va a cerrar.
     * @param response respuesta HTTP asociada.
     */
    public void signOut(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(
                request,
                response,
                SecurityContextHolder.getContext().getAuthentication()
        );
    }
}