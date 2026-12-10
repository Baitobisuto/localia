package es.localia.plataforma;

import java.time.*;

// Reloj controlable para pruebas de caducidad, agenda y ranking.
public class RelojPrueba extends Clock {
    private Instant ahora;
    public RelojPrueba(Instant inicio) { this.ahora = inicio; }
    public void avanzar(Duration duracion) { ahora = ahora.plus(duracion); }
    public void fijar(Instant instante) { ahora = instante; }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zona) { return this; }
    @Override public Instant instant() { return ahora; }
}
