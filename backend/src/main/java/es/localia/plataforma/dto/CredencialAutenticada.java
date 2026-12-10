package es.localia.plataforma.dto;

import java.util.Set;

// Identidad de una automatización autenticada con su lista cerrada de ámbitos.
public record CredencialAutenticada(Long id, String nombre, Set<String> ambitos) {}
