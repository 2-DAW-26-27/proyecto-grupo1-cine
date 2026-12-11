package org.alixar.daw2.plataforma_de_cine.repositories;

import org.alixar.daw2.plataforma_de_cine.entities.Actor;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros opcionales para buscar en Actor.
 * Si un filtro no llega, devuelve cb.conjunction() (sin restricción).
 */
public class ActorSpecifications {

    // Busca el texto en el nombre o en cualquiera de los dos apellidos
    public static Specification<Actor> hasNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String patron = "%" + nombre.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("nombre")), patron),
                cb.like(cb.lower(root.get("primerApellido")), patron),
                cb.like(cb.lower(root.get("segundoApellido")), patron));
    }

    public static Specification<Actor> hasNacionalidad(String nacionalidad) {
        if (nacionalidad == null || nacionalidad.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("nacionalidad"), nacionalidad);
    }
}