package es.localia.plataforma.dto;

// Identidad del administrador resuelta por el filtro de autorización para cada petición.
public record AdministradorAutenticado(Long id, String usuario, String nombreVisible, boolean debeCambiarContrasena, String hashSesion) {}
