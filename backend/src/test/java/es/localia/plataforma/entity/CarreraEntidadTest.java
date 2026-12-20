package es.localia.plataforma.entity;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

// Regresión: una capa de carrera nueva debe llegar a save() con el @Id vacío. Spring Data decide persist o merge por el id;
// con el id relleno hacía merge de una fila inexistente y Hibernate 6.6 respondía con ObjectOptimisticLockingFailureException
// (500 en PUT /api/admin/eventos/{id}/carrera la primera vez).
class CarreraEntidadTest {

    @Test
    void unaCapaNuevaNoAsignaElIdPeroExponeElDelEvento() {
        Evento evento = new Evento(new Municipio("Pueblo", "pueblo"), null, "Carrera de prueba", "carrera-de-prueba", LocalDate.of(2027, 3, 1), "MANUAL");
        ReflectionTestUtils.setField(evento, "id", 42L);
        Carrera c = new Carrera(evento);
        assertThat(ReflectionTestUtils.getField(c, "eventoId")).as("el id lo deriva @MapsId al persistir").isNull();
        assertThat(c.getEventoId()).isEqualTo(42L);
    }
}
