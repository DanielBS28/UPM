package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hito F2-C05: Incorporación de Atracciones")
class AtraccionesTest {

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
	}

	@Test
	@DisplayName("F2-C05: ATTRACTION CREATE crea una atracción válida con colección de ocupantes vacía")
	void testCrearAtraccionValida() {
		GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 20");
		GestorComandos.analizarComando("ATTRACTION CREATE; A02; Torre del Cielo; 12");

		Atraccion a01 = gestor.buscarAtraccion("A01");
		assertNotNull(a01);
		assertEquals("A01", a01.getIdentificador());
		assertEquals("Dragon Rojo", a01.getNombre());
		assertEquals(20, a01.getCapacidadMaxima());
		assertTrue(a01.getOcupantes().isEmpty(), "La atracción debe iniciar sin ocupantes");
		assertTrue(a01.getCorreosOcupantes().isEmpty());

		assertNotNull(gestor.buscarAtraccion("A02"));
		assertEquals(2, gestor.getAtracciones().size());
	}

	@Test
	@DisplayName("F2-C05: ATTRACTION CREATE rechaza identificadores duplicados, campos vacíos o capacidades inválidas")
	void testValidacionesCrearAtraccion() {
		GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 20");

		// Identificador duplicado: no debe sobrescribir la existente
		GestorComandos.analizarComando("ATTRACTION CREATE; A01; Montaña Rusa; 30");
		assertEquals("Dragon Rojo", gestor.buscarAtraccion("A01").getNombre());
		assertEquals(20, gestor.buscarAtraccion("A01").getCapacidadMaxima());

		// Capacidades no válidas (cero, negativa, no numérica)
		GestorComandos.analizarComando("ATTRACTION CREATE; A03; Noria; 0");
		assertNull(gestor.buscarAtraccion("A03"));

		GestorComandos.analizarComando("ATTRACTION CREATE; A04; Noria; -5");
		assertNull(gestor.buscarAtraccion("A04"));

		GestorComandos.analizarComando("ATTRACTION CREATE; A05; Noria; veinte");
		assertNull(gestor.buscarAtraccion("A05"));

		// Campos vacíos o número incorrecto de argumentos
		GestorComandos.analizarComando("ATTRACTION CREATE; ; Sin ID; 10");
		assertNull(gestor.buscarAtraccion(""));

		GestorComandos.analizarComando("ATTRACTION CREATE; A06; ; 10");
		assertNull(gestor.buscarAtraccion("A06"));

		GestorComandos.analizarComando("ATTRACTION CREATE; A07; Faltan Argumentos");
		assertNull(gestor.buscarAtraccion("A07"));
	}

	@Test
	@DisplayName("F2-C05: ATTRACTION LIST muestra los correos de ocupantes sin modificar el estado")
	void testListarOcupantesAtraccion() {
		GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 20");
		Atraccion a01 = gestor.buscarAtraccion("A01");

		// Caso 1: Atracción vacía (salida controlada sin error)
		String salidaVacia = capturarSalida(() ->
				GestorComandos.analizarComando("ATTRACTION LIST; A01")
		);
		assertTrue(salidaVacia.contains("A01"));
		assertTrue(a01.getOcupantes().isEmpty());

		// Caso 2: Atracción con ocupantes presentes (simulamos ocupantes antes del Hito 6)
		Usuario ana = new Usuario("Ana", "Garcia", "12345678Z", "ana@correo.com", "Clave1!", "612345678", "1234567890123456");
		Usuario pedro = new Usuario("Pedro", "Lopez", "87654321X", "pedro@correo.com", "Otra2#", "623456789", "9876543210987654");
		a01.getOcupantes().put(ana.getDni(), ana);
		a01.getOcupantes().put(pedro.getDni(), pedro);

		String salidaConUsuarios = capturarSalida(() ->
				GestorComandos.analizarComando("ATTRACTION LIST; A01")
		);

		assertTrue(salidaConUsuarios.contains("ana@correo.com"));
		assertTrue(salidaConUsuarios.contains("pedro@correo.com"));
		assertEquals(2, a01.getOcupantes().size(), "ATTRACTION LIST no debe modificar el estado de la atracción");
		assertThrows(UnsupportedOperationException.class, () -> a01.getCorreosOcupantes().add("hack@correo.com"),
				"La lista devuelta por getCorreosOcupantes debe ser inmodificable");

		// Caso 3: Atracción inexistente
		String salidaInexistente = capturarSalida(() ->
				GestorComandos.analizarComando("ATTRACTION LIST; A99")
		);
		assertTrue(salidaInexistente.toLowerCase().contains("error"));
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