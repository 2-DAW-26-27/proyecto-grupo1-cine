package org.alixar.daw2.plataforma_de_cine.repositories;

import org.alixar.daw2.plataforma_de_cine.entities.Sala;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros opcionales para buscar en Sala.
 * Si un filtro no llega, devuelve cb.conjunction() (sin restricción).
 */
public class SalaSpecifications {

    public static Specification<Sala> hasNumero(Integer numero) {
        if (numero == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("numeroSala"), numero);
    }

    // Salas con una capacidad igual o mayor a la indicada
    public static Specification<Sala> hasCapacidadMin(Integer capacidadMin) {
        if (capacidadMin == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("capacidad"), capacidadMin);
    }

    public static Specification<Sala> hasTiene3D(Boolean tiene3D) {
        if (tiene3D == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("tiene3D"), tiene3D);
    }
}