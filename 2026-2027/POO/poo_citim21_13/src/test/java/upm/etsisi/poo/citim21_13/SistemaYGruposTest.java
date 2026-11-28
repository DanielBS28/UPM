package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hitos F2-C01 y F2-C02: Sistema y Grupos")
class SistemaYGruposTest {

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
		gestor.setFechaActual(LocalDate.now());
		gestor.setPrecioActual(40.00);
		gestor.getGrupos().clear();
		gestor.getEntradas().clear();
		Persistencia.USUARIOS.clear();

		GestorComandos.analizarComando("USER CREATE; Ana; Garcia Lopez; 12345678Z; ana@correo.com; Clave1!; 612345678; 1234567890123456");
		GestorComandos.analizarComando("USER CREATE; Pedro; Lopez Martin; 87654321X; pedro@correo.com; Otra2#; 623456789; 9876543210987654");
	}

	@Test
	@DisplayName("F2-C01: GestorParque cumple el patrón Singleton y valores iniciales")
	void testSingletonYValoresIniciales() {
		assertSame(gestor, GestorParque.getInstancia(), "Debe existir una única instancia de GestorParque");
		assertEquals(LocalDate.now(), gestor.getFechaActual());
		assertEquals(40.00, gestor.getPrecioActual(), 0.001);
	}

	@Test
	@DisplayName("F2-C01: SYSTEM DATE modifica la fecha actual y rechaza formatos inválidos")
	void testSystemDate() {
		GestorComandos.analizarComando("SYSTEM DATE; 2027-04-15");
		assertEquals(LocalDate.of(2027, 4, 15), gestor.getFechaActual());

		GestorComandos.analizarComando("SYSTEM DATE; 15/04/2027");
		assertEquals(LocalDate.of(2027, 4, 15), gestor.getFechaActual());
	}

	@Test
	@DisplayName("F2-C01: SYSTEM PRICE actualiza el precio base y rechaza valores <= 0")
	void testSystemPrice() {
		GestorComandos.analizarComando("SYSTEM PRICE; 45.50");
		assertEquals(45.50, gestor.getPrecioActual(), 0.001);

		GestorComandos.analizarComando("SYSTEM PRICE; 0");
		assertEquals(45.50, gestor.getPrecioActual(), 0.001);

		GestorComandos.analizarComando("SYSTEM PRICE; -15.0");
		assertEquals(45.50, gestor.getPrecioActual(), 0.001);
	}

	@Test
	@DisplayName("F2-C02: GROUP CREATE crea un grupo vacío y rechaza identificadores duplicados")
	void testCrearGrupo() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Familia Garcia");

		Grupo g01 = gestor.buscarGrupo("G01");
		assertNotNull(g01);
		assertEquals("Familia Garcia", g01.getNombre());
		assertTrue(g01.getMiembros().isEmpty(), "El grupo debe crearse inicialmente vacío");

		GestorComandos.analizarComando("GROUP CREATE; G01; Otro Nombre");
		assertEquals("Familia Garcia", gestor.buscarGrupo("G01").getNombre());
	}

	@Test
	@DisplayName("F2-C02: GROUP ADD incorpora usuarios existentes y evita duplicados")
	void testAgregarUsuariosAGrupo() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Familia Garcia");

		GestorComandos.analizarComando("GROUP ADD; G01; ana@correo.com");
		GestorComandos.analizarComando("GROUP ADD; G01; pedro@correo.com");
		assertEquals(2, gestor.buscarGrupo("G01").getMiembros().size());

		GestorComandos.analizarComando("GROUP ADD; G01; ana@correo.com");
		assertEquals(2, gestor.buscarGrupo("G01").getMiembros().size(), "No se debe duplicar un miembro");

		GestorComandos.analizarComando("GROUP ADD; G01; noexiste@correo.com");
		assertEquals(2, gestor.buscarGrupo("G01").getMiembros().size());
	}

	@Test
	@DisplayName("F2-C02: GROUP REMOVE elimina miembros y mantiene consistencia al cambiar email")
	void testEliminarUsuarioDeGrupoYConsistenciaEmail() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Familia Garcia");
		GestorComandos.analizarComando("GROUP ADD; G01; ana@correo.com");
		GestorComandos.analizarComando("GROUP ADD; G01; pedro@correo.com");

		GestorComandos.analizarComando("USER UPDATE; pedro@correo.com; Otra2#; EMAIL; pedro.nuevo@correo.com");
		GestorComandos.analizarComando("GROUP REMOVE; G01; ana@correo.com");

		Grupo g01 = gestor.buscarGrupo("G01");
		Usuario ana = Persistencia.USUARIOS.get("12345678Z");
		Usuario pedro = Persistencia.USUARIOS.get("87654321X");

		assertEquals(1, g01.getMiembros().size());
		assertFalse(g01.contieneMiembro(ana), "Ana debe haber sido eliminada del grupo");
		assertTrue(g01.contieneMiembro(pedro), "Pedro debe seguir en el grupo tras actualizar su correo");
	}
}