package org.alixar.daw2.plataforma_de_cine.config;

import org.alixar.daw2.plataforma_de_cine.handlers.CustomOAuth2FailureHandler;
import org.alixar.daw2.plataforma_de_cine.handlers.CustomOAuth2SuccessHandler;
import org.alixar.daw2.plataforma_de_cine.services.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final CustomOAuth2SuccessHandler customOAuth2SuccessHandler;
    private final CustomOAuth2FailureHandler customOAuth2FailureHandler;

    public SecurityConfig(
            CustomUserDetailsService userDetailsService,
            CustomOAuth2SuccessHandler customOAuth2SuccessHandler,
            CustomOAuth2FailureHandler customOAuth2FailureHandler) {
        this.userDetailsService = userDetailsService;
        this.customOAuth2SuccessHandler = customOAuth2SuccessHandler;
        this.customOAuth2FailureHandler = customOAuth2FailureHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        // Recursos estáticos, login, registro y errores públicos
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/img/**", "/uploads/**", "/login", "/register", "/register/**", "/error", "/error/**").permitAll()
                        // Portada pública (si tampoco quieres que se vea sin login, quita "/" de aquí)
                        .requestMatchers("/").permitAll()
                        // Solo ADMIN
                        .requestMatchers("/encargados/**").hasRole("ADMIN")
                        // ADMIN y MANAGER
                        .requestMatchers("/proyectores/**").hasAnyRole("ADMIN", "MANAGER")
                        // Operaciones de escritura / gestión por recurso (sin doble '**')
                        .requestMatchers(
                                "/peliculas/new", "/peliculas/edit", "/peliculas/edit/**", "/peliculas/delete", "/peliculas/delete/**", "/peliculas/save", "/peliculas/update",
                                "/sesiones/new", "/sesiones/edit", "/sesiones/edit/**", "/sesiones/delete", "/sesiones/delete/**", "/sesiones/save", "/sesiones/update",
                                "/actores/new", "/actores/edit", "/actores/edit/**", "/actores/delete", "/actores/delete/**", "/actores/save", "/actores/update",
                                "/salas/new", "/salas/edit", "/salas/edit/**", "/salas/delete", "/salas/delete/**", "/salas/save", "/salas/update"
                        ).hasAnyRole("ADMIN", "MANAGER")
                        // Cualquier otra vista (como /sesiones, /peliculas, /actores, /salas, /accounts) exige estar autenticado
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login")
                        .successHandler(customOAuth2SuccessHandler)
                        .failureHandler(customOAuth2FailureHandler)
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/error/403")
                );

        return http.build();
    }
}