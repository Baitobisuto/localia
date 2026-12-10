package es.localia.plataforma.exception;

import org.springframework.http.HttpStatus;

// Error de negocio con código estable y mensaje seguro para el cliente (sin datos internos).
public class ErrorNegocio extends RuntimeException {
    private final HttpStatus estado;
    private final String codigo;

    public ErrorNegocio(HttpStatus estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public HttpStatus getEstado() { return estado; }
    public String getCodigo() { return codigo; }

    public static ErrorNegocio noEncontrado(String mensaje) { return new ErrorNegocio(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", mensaje); }
    public static ErrorNegocio invalido(String mensaje) { return new ErrorNegocio(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA", mensaje); }
    public static ErrorNegocio conflicto(String mensaje) { return new ErrorNegocio(HttpStatus.CONFLICT, "CONFLICTO", mensaje); }
}
