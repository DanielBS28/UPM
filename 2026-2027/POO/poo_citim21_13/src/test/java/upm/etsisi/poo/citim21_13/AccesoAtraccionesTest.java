package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hito F2-C06: Acceso y Salida de Atracciones")
class AccesoAtraccionesTest {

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

        // Usuarios base
        GestorComandos.analizarComando("USER CREATE; Ana; Garcia; 12345678Z; ana@correo.com; Clave1!; 612345678; 1234567890123456");
        GestorComandos.analizarComando("USER CREATE; Pedro; Lopez; 87654321X; pedro@correo.com; Otra2#; 623456789; 9876543210987654");
        GestorComandos.analizarComando("USER CREATE; Carlos; Ruiz; 11111111H; carlos@correo.com; Pass3$; 634567890; 1111222233334444");
    }

    @Test
    @DisplayName("F2-C06: Acceso y salida con entrada individual válida actualiza ocupantes y plazas")
    void testAccesoYSalidaIndividual() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 2");
        GestorComandos.analizarComando("TICKET CREATE; T1; ana@correo.com; 2027-04-15");

        Atraccion a01 = gestor.buscarAtraccion("A01");
        Usuario ana = Persistencia.USUARIOS.get("12345678Z");

        String salidaAcceso = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; T1")
        );
        assertTrue(salidaAcceso.contains("Acceso concedido"));
        assertEquals(1, a01.getNumeroOcupantes());
        assertEquals(1, a01.getPlazasDisponibles());
        assertTrue(a01.contieneOcupante(ana));

        // Salida ignorando mayúsculas/minúsculas en el correo
        String salidaExit = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION EXIT; A01; ANA@CORREO.COM")
        );
        assertTrue(salidaExit.contains("ha salido correctamente"));
        assertEquals(0, a01.getNumeroOcupantes());
        assertEquals(2, a01.getPlazasDisponibles());
        assertFalse(a01.contieneOcupante(ana));

        // Puede volver a entrar el mismo día tras haber salido
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; T1");
        assertEquals(1, a01.getNumeroOcupantes());
    }

    @Test
    @DisplayName("F2-C06: Validación temporal solo en el acceso (no futura ni pasada) y salida independiente de la fecha")
    void testValidezTemporalAccesoYSalida() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 5");
        GestorComandos.analizarComando("TICKET CREATE; T_HOY; ana@correo.com; 2027-04-15");
        GestorComandos.analizarComando("TICKET CREATE; T_FUTURO; pedro@correo.com; 2027-04-16");

        Atraccion a01 = gestor.buscarAtraccion("A01");

        // Entrada futura no válida hoy
        String salidaFutura = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; T_FUTURO")
        );
        assertTrue(salidaFutura.toLowerCase().contains("error"));
        assertEquals(0, a01.getNumeroOcupantes());

        // Acceso válido hoy
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; T_HOY");
        assertEquals(1, a01.getNumeroOcupantes());

        // Avanza la fecha del sistema: la entrada del día 15 deja de valer para entrar, pero el usuario dentro puede salir
        GestorComandos.analizarComando("SYSTEM DATE; 2027-04-16");
        GestorComandos.analizarComando("ATTRACTION EXIT; A01; ana@correo.com");
        assertEquals(0, a01.getNumeroOcupantes());

        // Al intentar entrar de nuevo con entrada caducada, se rechaza
        String salidaCaducada = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; T_HOY")
        );
        assertTrue(salidaCaducada.toLowerCase().contains("error"));
        assertEquals(0, a01.getNumeroOcupantes());
    }

    @Test
    @DisplayName("F2-C06: Acceso atómico con entrada de grupo (aforo, duplicados y salida individual)")
    void testAccesoAtomicoEntradaGrupo() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Noria; 2");
        GestorComandos.analizarComando("GROUP CREATE; G1; Amigos");
        GestorComandos.analizarComando("GROUP ADD; G1; ana@correo.com");
        GestorComandos.analizarComando("GROUP ADD; G1; pedro@correo.com");
        GestorComandos.analizarComando("GROUPTICKET CREATE; GT1; G1; 2027-04-15");

        // Grupo de 3 para probar aforo insuficiente
        GestorComandos.analizarComando("GROUP CREATE; G2; Trio");
        GestorComandos.analizarComando("GROUP ADD; G2; ana@correo.com");
        GestorComandos.analizarComando("GROUP ADD; G2; pedro@correo.com");
        GestorComandos.analizarComando("GROUP ADD; G2; carlos@correo.com");
        GestorComandos.analizarComando("GROUPTICKET CREATE; GT2; G2; 2027-04-15");

        Atraccion a01 = gestor.buscarAtraccion("A01");

        // Aforo insuficiente (3 personas en aforo 2): no entra nadie
        String salidaSinAforo = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; GT2")
        );
        assertTrue(salidaSinAforo.toLowerCase().contains("error"));
        assertEquals(0, a01.getNumeroOcupantes());

        // Entra un miembro con su entrada derivada (<idGrupoTicket>:<dni>)
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; GT1:12345678Z");
        assertEquals(1, a01.getNumeroOcupantes());

        // Intentar entrar con GT1 completo debe fallar atómicamente porque Ana ya está dentro
        String salidaDuplicadoGrupo = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; GT1")
        );
        assertTrue(salidaDuplicadoGrupo.toLowerCase().contains("error"));
        assertEquals(1, a01.getNumeroOcupantes(), "No debe entrar Pedro si Ana ya estaba dentro");

        // Sale Ana y ahora entra el grupo GT1 al completo
        GestorComandos.analizarComando("ATTRACTION EXIT; A01; ana@correo.com");
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; GT1");
        assertEquals(2, a01.getNumeroOcupantes());
        assertEquals(0, a01.getPlazasDisponibles());

        // Salida individual de un miembro del grupo libera 1 plaza
        GestorComandos.analizarComando("ATTRACTION EXIT; A01; pedro@correo.com");
        assertEquals(1, a01.getNumeroOcupantes());
        assertEquals(1, a01.getPlazasDisponibles());
    }

    @Test
    @DisplayName("F2-C06: Errores en acceso y salida (duplicado, aforo lleno, inexistentes y argumentos)")
    void testErroresAccesoYSalida() {
        GestorComandos.analizarComando("ATTRACTION CREATE; A01; Caida Libre; 1");
        GestorComandos.analizarComando("TICKET CREATE; T1; ana@correo.com; 2027-04-15");
        GestorComandos.analizarComando("TICKET CREATE; T2; pedro@correo.com; 2027-04-15");

        Atraccion a01 = gestor.buscarAtraccion("A01");
        GestorComandos.analizarComando("ATTRACTION ENTER; A01; T1");

        // Mismo usuario intenta entrar de nuevo
        String errorDuplicado = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; T1")
        );
        assertTrue(errorDuplicado.toLowerCase().contains("error"));

        // Atracción llena
        String errorAforo = capturarSalida(() ->
                GestorComandos.analizarComando("ATTRACTION ENTER; A01; T2")
        );
        assertTrue(errorAforo.toLowerCase().contains("error"));
        assertEquals(1, a01.getNumeroOcupantes());

        // Atracción o entrada inexistentes
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION ENTER; A99; T1")).toLowerCase().contains("error"));
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION ENTER; A01; T99")).toLowerCase().contains("error"));
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION EXIT; A99; ana@correo.com")).toLowerCase().contains("error"));

        // Usuario que no está en la atracción
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION EXIT; A01; pedro@correo.com")).toLowerCase().contains("error"));

        // Número incorrecto de argumentos
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION ENTER; A01")).toLowerCase().contains("error"));
        assertTrue(capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION EXIT; A01")).toLowerCase().contains("error"));

        // Validaciones defensivas directas del modelo Atraccion
        Atraccion a02 = new Atraccion("A02", "Test", 2);
        Usuario ana = Persistencia.USUARIOS.get("12345678Z");
        assertFalse(a02.entrarUsuarios(null));
        assertFalse(a02.entrarUsuarios(Collections.emptyList()));
        assertFalse(a02.entrarUsuarios(Arrays.asList(ana, null)));
        assertFalse(a02.salirUsuario(null));
        assertFalse(a02.salirUsuario(""));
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