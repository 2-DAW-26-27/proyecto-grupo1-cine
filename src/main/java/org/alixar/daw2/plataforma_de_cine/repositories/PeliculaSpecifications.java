package org.alixar.daw2.plataforma_de_cine.repositories;

import org.alixar.daw2.plataforma_de_cine.entities.Pelicula;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * Filtros opcionales para buscar en Pelicula.
 * Si un filtro no llega, devuelve cb.conjunction() (sin restricción).
 */
public class PeliculaSpecifications {

    public static Specification<Pelicula> hasTitulo(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("titulo")), "%" + titulo.toLowerCase() + "%");
    }

    // Películas estrenadas en la fecha indicada o después
    public static Specification<Pelicula> hasFechaDesde(LocalDate fechaDesde) {
        if (fechaDesde == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaEstreno"), fechaDesde);
    }

    public static Specification<Pelicula> hasMayorEdad(Boolean mayorEdad) {
        if (mayorEdad == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("mayorEdad"), mayorEdad);
    }
}