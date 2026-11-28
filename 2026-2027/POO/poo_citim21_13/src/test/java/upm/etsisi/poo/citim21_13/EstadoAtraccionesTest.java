package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hito F2-C07: Estado de Atracciones")
class EstadoAtraccionesTest {

    private static final Path RUTA_PERSISTENCIA = Path.of("persistencia.txt");
    private static byte[] backupPersistencia;
    private GestorParque gestor;

    @BeforeAll
    static void respaldarPersistencia() throws IOException {
        backupPersistencia = Files.exists(RUTA_PERSISTENCIA) ? Files.readAllBytes(RUTA_PERSISTENCIA) : null;
    }

    @AfterAll
    static void restaurarPersistencia() throws IOException {
        if (backupPersistencia != null) {
            Files.write(RUTA_PERSISTENCIA, backupPersistencia);
        } else {
            Files.deleteIfExists(RUTA_PERSISTENCIA);
        }
    }

    @BeforeEach
    void setUp() {
        gestor = GestorParque.getInstancia();
        gestor.setFechaActual(LocalDate.of(2027, 4, 15));
        gestor.setPrecioActual(40.00);
        gestor.getGrupos().clear();
        gestor.getEntradas().clear();
        gestor.getAtracciones().clear();
        Persistencia.USUARIOS.clear();

        GestorComandos.analizarComando("USER CREATE; Ana; Garcia; 12345678Z; ana@correo.com; Clave1!; 612345678; 1234567890123456");
        GestorComandos.analizarComando("USER CREATE; Pedro; Lopez; 87654321X; pedro@correo.com; Otra2#; 623456789; 9876543210987654");
    }

    @Test
    @DisplayName("F2-C07: ATTRACTION STATUS en atracción vacía muestra 0 presentes, aforo completo disponible y 'Ninguno'")
    void testEstadoAtraccionVacia() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 10");

        String salida = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A01")
        );

        assertTrue(salida.contains("Identificador: A01"));
        assertTrue(salida.contains("Nombre: Dragon Rojo"));
        assertTrue(salida.contains("Capacidad máxima: 10"));
        assertTrue(salida.contains("Usuarios presentes: 0"));
        assertTrue(salida.contains("Plazas disponibles: 10"));
        assertTrue(salida.contains("Listado de usuarios presentes: Ninguno"));
    }

    @Test
    @DisplayName("F2-C07: ATTRACTION STATUS refleja cambios dinámicos tras accesos y salidas sin alterar el estado")
    void testEstadoAtraccionConMovimientos() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Torre del Cielo; 2");
        GestorComandos.analizarComando("TICKET CREATE; T1; ana@correo.com; 2027-04-15");
        GestorComandos.analizarComando("TICKET CREATE; T2; pedro@correo.com; 2027-04-15");

        Atraccion a01 = gestor.buscarAtraccion("A01");

        // Acceso 1 (parcialmente ocupada)
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; T1");
        String estadoParcial = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A01")
        );
        assertTrue(estadoParcial.contains("Usuarios presentes: 1"));
        assertTrue(estadoParcial.contains("Plazas disponibles: 1"));
        assertTrue(estadoParcial.contains("Listado de usuarios presentes: ana@correo.com"));

        // Acceso 2 (aforo completo)
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; T2");
        String estadoLleno = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A01")
        );
        assertTrue(estadoLleno.contains("Usuarios presentes: 2"));
        assertTrue(estadoLleno.contains("Plazas disponibles: 0"));
        assertTrue(estadoLleno.contains("Listado de usuarios presentes: ana@correo.com, pedro@correo.com"));

        // Salida de Ana (vuelve a 1 plaza disponible)
        GestorComandos.analizarComando("ATTRACTION EXIT; A01; ana@correo.com");
        String estadoTrasSalida = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A01")
        );
        assertTrue(estadoTrasSalida.contains("Usuarios presentes: 1"));
        assertTrue(estadoTrasSalida.contains("Plazas disponibles: 1"));
        assertTrue(estadoTrasSalida.contains("Listado de usuarios presentes: pedro@correo.com"));
        assertFalse(estadoTrasSalida.contains("ana@correo.com"));

        // Confirmar que la consulta no altera los ocupantes
        assertEquals(1, a01.getNumeroOcupantes());
        assertEquals(1, a01.getPlazasDisponibles());
    }

    @Test
    @DisplayName("F2-C07: ATTRACTION STATUS gestiona atracciones inexistentes y argumentos incorrectos")
    void testErroresEstadoAtraccion() {
        String salidaInexistente = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A99")
        );
        assertTrue(salidaInexistente.toLowerCase().contains("error"));

        String salidaSinArgumento = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS")
        );
        assertTrue(salidaSinArgumento.toLowerCase().contains("error"));

        String salidaArgumentosExtra = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION STATUS; A01; EXTRA")
        );
        assertTrue(salidaArgumentosExtra.toLowerCase().contains("error"));
    }

    private String capturarSalida(Runnable accion) {
        PrintStream salidaOriginal = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            accion.run();
        } finally {
            System.setOut(salidaOriginal);
        }
        return buffer.toString();
    }
}