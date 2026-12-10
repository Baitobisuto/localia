package es.localia.plataforma.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// Genera secretos aleatorios y su huella SHA-256; en base de datos solo se guarda la huella.
public final class TokenSeguro {
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final String ALFABETO_CONTRASENA = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private TokenSeguro() {}

    // Token opaco de 256 bits en base64url, apto para cabeceras y cookies.
    public static String generar() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // Contraseña aleatoria legible (sin caracteres ambiguos) para el alta inicial por CLI.
    public static String generarContrasena(int longitud) {
        StringBuilder texto = new StringBuilder(longitud);
        for (int i = 0; i < longitud; i++) texto.append(ALFABETO_CONTRASENA.charAt(ALEATORIO.nextInt(ALFABETO_CONTRASENA.length())));
        return texto.toString();
    }

    // Huella hexadecimal SHA-256 usada para buscar sesiones y credenciales sin guardar el secreto.
    public static String huella(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
