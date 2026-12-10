package es.localia.plataforma.dto;

import org.springframework.data.domain.Page;
import java.util.List;
import java.util.function.Function;

// Página estable para listados administrativos, sin exponer la estructura interna de Spring Data.
public record Pagina<T>(List<T> elementos, int pagina, int tamano, long total, int totalPaginas) {
    // Convierte una página de entidades en una página de DTOs.
    public static <E, T> Pagina<T> de(Page<E> pagina, Function<E, T> conversion) {
        return new Pagina<>(pagina.getContent().stream().map(conversion).toList(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }
}
