package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hito F2-C03: Entradas Individuales")
class EntradasIndividualesTest {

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
		Persistencia.USUARIOS.clear();

		GestorComandos.analizarComando("USER CREATE; Ana; Garcia Lopez; 12345678Z; ana@correo.com; Clave1!; 612345678; 1234567890123456");
	}

	@Test
	@DisplayName("F2-C03: TICKET CREATE crea entrada válida y mantiene su precio aunque cambie SYSTEM PRICE")
	void testCrearEntradaIndividualYPrecioInmutable() {
		GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-15");

		Entrada entrada = gestor.buscarEntrada("T001");
		assertNotNull(entrada);
		assertInstanceOf(EntradaIndividual.class, entrada);
		assertTrue(entrada.esEntradaIndividual());
		assertFalse(entrada.esParteDeGrupo());
		assertEquals(40.00, entrada.getPrecio(), 0.001);

		GestorComandos.analizarComando("SYSTEM PRICE; 55.00");
		assertEquals(40.00, gestor.buscarEntrada("T001").getPrecio(), 0.001);

		GestorComandos.analizarComando("TICKET CREATE; T002; ana@correo.com; 2027-04-16");
		assertEquals(55.00, gestor.buscarEntrada("T002").getPrecio(), 0.001);
	}

	@Test
	@DisplayName("F2-C03: TICKET CREATE rechaza fechas pasadas, IDs duplicados y usuarios inexistentes")
	void testValidacionesCrearEntradaIndividual() {
		GestorComandos.analizarComando("TICKET CREATE; T_PASADA; ana@correo.com; 2027-04-14");
		assertNull(gestor.buscarEntrada("T_PASADA"));

		GestorComandos.analizarComando("TICKET CREATE; T_NOUSER; nadie@correo.com; 2027-04-15");
		assertNull(gestor.buscarEntrada("T_NOUSER"));

		GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-15");
		GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-20");
		assertEquals(LocalDate.of(2027, 4, 15), gestor.buscarEntrada("T001").getFecha());
	}

	@Test
	@DisplayName("F2-C03: TICKET DELETE solo elimina entradas estrictamente futuras")
	void testEliminarEntradaIndividual() {
		GestorComandos.analizarComando("TICKET CREATE; T_HOY; ana@correo.com; 2027-04-15");
		GestorComandos.analizarComando("TICKET CREATE; T_FUTURA; ana@correo.com; 2027-04-20");

		GestorComandos.analizarComando("TICKET DELETE; T_HOY");
		assertNotNull(gestor.buscarEntrada("T_HOY"), "Las entradas del día actual no deben eliminarse");

		GestorComandos.analizarComando("TICKET DELETE; T_FUTURA");
		assertNull(gestor.buscarEntrada("T_FUTURA"), "Las entradas futuras deben eliminarse");

		GestorComandos.analizarComando("SYSTEM DATE; 2027-04-16");
		GestorComandos.analizarComando("TICKET DELETE; T_HOY");
		assertNotNull(gestor.buscarEntrada("T_HOY"), "Las entradas históricas deben conservarse");
	}

	@Test
	@DisplayName("F2-C03: USER DELETE se bloquea con entradas activas y se permite cuando son históricas")
	void testBloqueoUserDeletePorEntradasIndividuales() {
		GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-15");

		GestorComandos.analizarComando("USER DELETE; ana@correo.com; Clave1!");
		assertTrue(Persistencia.USUARIOS.containsKey("12345678Z"));

		GestorComandos.analizarComando("SYSTEM DATE; 2027-04-16");
		GestorComandos.analizarComando("USER DELETE; ana@correo.com; Clave1!");
		assertFalse(Persistencia.USUARIOS.containsKey("12345678Z"),
				"Debe permitir borrar el usuario si solo tiene entradas históricas");
		assertNotNull(gestor.buscarEntrada("T001"), "La entrada histórica debe conservarse como registro");
	}
}