package org.alixar.daw2.plataforma_de_cine.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entidad que representa una identidad externa (OAuth2/OIDC) vinculada a un {@link User} local.
 * <p>
 * Se almacena en la tabla {@code user_identities} y mantiene una restricción de unicidad
 * sobre el par {@code (provider, provider_user_id)} para impedir que una misma cuenta externa
 * se vincule a más de un usuario de la plataforma.
 * </p>
 * <p>
 * Se excluye {@code user} en {@code toString()} para evitar recursión infinita y cargas
 * perezosas innecesarias, y la igualdad ({@code equals}/{@code hashCode}) se basa únicamente en {@code id}.
 * </p>
 */
@Entity
@Table(name = "user_identities",
        uniqueConstraints = @UniqueConstraint(columnNames = {"provider", "provider_user_id"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "user")
@EqualsAndHashCode(of = "id")
public class UserIdentity {

    /**
     * Identificador único autogenerado de la identidad externa.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Nombre identificador del proveedor OAuth2 en minúsculas (por ejemplo, {@code microsoft}).
     * No puede ser nulo y tiene una longitud máxima de 50 caracteres.
     */
    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    /**
     * Identificador único del usuario dentro del proveedor externo (por ejemplo, el claim {@code sub} u {@code oid}).
     * No puede ser nulo y tiene una longitud máxima de 100 caracteres.
     */
    @Column(name = "provider_user_id", nullable = false, length = 100)
    private String providerUserId;

    /**
     * Nombre de usuario o identificador visible devuelto por el proveedor externo.
     * Tiene una longitud máxima de 100 caracteres.
     */
    @Column(name = "provider_username", length = 100)
    private String providerUsername;

    /**
     * Correo electrónico asociado a la cuenta en el proveedor externo.
     * Tiene una longitud máxima de 150 caracteres.
     */
    @Column(name = "email", length = 150)
    private String email;

    /**
     * URL de la imagen de perfil o avatar proporcionada por el proveedor externo.
     * Tiene una longitud máxima de 500 caracteres.
     */
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    /**
     * Fecha y hora en la que se vinculó la identidad externa con el usuario local.
     * No puede ser nula.
     */
    @Column(name = "linked_at", nullable = false)
    private LocalDateTime linkedAt;

    /**
     * Fecha y hora del último inicio de sesión realizado mediante esta identidad externa.
     */
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    /**
     * Usuario local de la plataforma al que pertenece esta identidad externa.
     * Se carga de forma perezosa ({@link FetchType#LAZY}) y la relación es obligatoria.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * Callback del ciclo de vida JPA ejecutado antes de persistir la entidad.
     * Asigna la fecha y hora actual a {@link #linkedAt} si todavía es {@code null}.
     */
    @PrePersist
    protected void onCreate() {
        if (this.linkedAt == null) {
            this.linkedAt = LocalDateTime.now();
        }
    }
}