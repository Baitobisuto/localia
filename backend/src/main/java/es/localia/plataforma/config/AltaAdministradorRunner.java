package es.localia.plataforma.config;

import es.localia.plataforma.service.AutenticacionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

// Modo CLI para dar de alta o recuperar administradores sin registro público ni contraseñas por defecto.
// Uso: java -jar app.jar --crear-administrador=usuario [--nombre="Nombre visible"] | --restablecer-contrasena=usuario
@Component
public class AltaAdministradorRunner implements ApplicationRunner {
    static final String CREAR = "crear-administrador";
    static final String RESTABLECER = "restablecer-contrasena";
    private final AutenticacionService autenticacion;

    public AltaAdministradorRunner(AutenticacionService autenticacion) { this.autenticacion = autenticacion; }

    // Ejecuta la operación pedida e imprime la contraseña temporal una sola vez por la salida estándar (nunca en el log).
    @Override
    public void run(ApplicationArguments args) {
        if (args.containsOption(CREAR)) {
            String usuario = valor(args, CREAR);
            String nombre = args.containsOption("nombre") ? valor(args, "nombre") : null;
            imprimir("Administrador «" + usuario + "» creado.", autenticacion.crearAdministrador(usuario, nombre));
        } else if (args.containsOption(RESTABLECER)) {
            String usuario = valor(args, RESTABLECER);
            imprimir("Contraseña de «" + usuario + "» restablecida y sesiones cerradas.", autenticacion.restablecerContrasena(usuario));
        }
    }

    // Indica si los argumentos piden el modo CLI (sin servidor web).
    public static boolean esModoCli(String[] args) {
        for (String a : args) if (a.startsWith("--" + CREAR + "=") || a.startsWith("--" + RESTABLECER + "=")) return true;
        return false;
    }

    private static String valor(ApplicationArguments args, String opcion) {
        var valores = args.getOptionValues(opcion);
        if (valores == null || valores.size() != 1 || valores.getFirst().isBlank()) throw new IllegalArgumentException("Indica un único valor para --" + opcion);
        return valores.getFirst();
    }

    private static void imprimir(String mensaje, String contrasena) {
        System.out.println(mensaje);
        System.out.println("Contraseña temporal (se muestra una sola vez; deberás cambiarla al entrar): " + contrasena);
    }
}
