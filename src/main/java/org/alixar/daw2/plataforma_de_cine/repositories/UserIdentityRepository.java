package org.alixar.daw2.plataforma_de_cine.repositories;

import org.alixar.daw2.plataforma_de_cine.entities.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la gestión de entidades {@link UserIdentity}.
 *
 * Extiende de {@link JpaRepository} y define consultas derivadas para buscar,
 * listar, comprobar la existencia y contar identidades externas asociadas a
 * usuarios locales de la plataforma.
 */
@Repository
public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {

    /**
     * Busca una identidad externa a partir del proveedor y su identificador
     * único dentro de ese proveedor.
     *
     * @param provider       nombre identificador del proveedor OAuth2.
     * @param providerUserId identificador único del usuario en el proveedor externo.
     * @return un {@link Optional} con la identidad encontrada, o vacío si no existe.
     */
    Optional<UserIdentity> findByProviderAndProviderUserId(String provider, String providerUserId);

    /**
     * Obtiene todas las identidades externas vinculadas a un usuario local,
     * ordenadas alfabéticamente de forma ascendente por el nombre del proveedor.
     *
     * @param userId identificador del usuario local.
     * @return lista de identidades externas asociadas al usuario.
     */
    List<UserIdentity> findByUserIdOrderByProviderAsc(Long userId);

    /**
     * Comprueba si un usuario local ya tiene vinculada una cuenta del proveedor indicado.
     *
     * @param userId   identificador del usuario local.
     * @param provider nombre identificador del proveedor OAuth2.
     * @return true si ya existe una identidad vinculada para ese usuario y proveedor, false en caso contrario.
     */
    boolean existsByUserIdAndProvider(Long userId, String provider);

    /**
     * Cuenta el número total de identidades externas vinculadas a un usuario local.
     *
     * @param userId identificador del usuario local.
     * @return cantidad de cuentas externas asociadas al usuario.
     */
    long countByUserId(Long userId);
}