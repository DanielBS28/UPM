package upm.etsisi.poo.citim21_13;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.*;

@DisplayName("Hito F2-C08: Persistencia completa del parque y modo --fly")
class PersistenciaParqueTest {

	private static final Path FICHERO_USUARIOS = Path.of("persistencia.txt");
	private static final Path FICHERO_GRUPOS = Path.of("grupos.txt");
	private static final Path FICHERO_ENTRADAS = Path.of("entradas.txt");
	private static final Path FICHERO_ATRACCIONES = Path.of("atracciones.txt");
	private static final List<Path> FICHEROS_PERSISTENCIA = List.of(
			FICHERO_USUARIOS,
			FICHERO_GRUPOS,
			FICHERO_ENTRADAS,
			FICHERO_ATRACCIONES
	);

	private static final Map<Path, byte[]> respaldos = new HashMap<>();

	private GestorParque gestor;

	@BeforeAll
	static void respaldarPersistencia() throws IOException {
		respaldos.clear();
		for (Path fichero : FICHEROS_PERSISTENCIA) {
			if (Files.exists(fichero)) {
				respaldos.put(fichero, Files.readAllBytes(fichero));
			}
		}
	}

	@AfterAll
	static void restaurarPersistencia() throws IOException {
		Persistencia.limpiarDirectorioTemporal();
		for (Path fichero : FICHEROS_PERSISTENCIA) {
			if (respaldos.containsKey(fichero)) {
				Files.write(fichero, respaldos.get(fichero));
			} else {
				Files.deleteIfExists(fichero);
			}
		}
	}

	@BeforeEach
	void setUp() throws IOException {
		// Asegurar limpieza de cualquier directorio temporal previo y volver al modo normal
		Persistencia.limpiarDirectorioTemporal();
		for (Path fichero : FICHEROS_PERSISTENCIA) {
			Files.writeString(fichero, "", StandardCharsets.UTF_8);
		}

		gestor = GestorParque.getInstancia();
		Persistencia.inicializar(false);

		gestor.setFechaActual(LocalDate.of(2027, 4, 15));
		gestor.setPrecioActual(40.00);
		Persistencia.USUARIOS.clear();
		gestor.getGrupos().clear();
		gestor.getEntradas().clear();
		gestor.getAtracciones().clear();

		// Usuarios base válidos para los escenarios de prueba
		capturarSalida(() -> {
			GestorComandos.analizarComando(
					"USER CREATE; Ana; Garcia Lopez; 12345678Z; ana@correo.com; Clave123!; 612345678; 1234567890123456");
			GestorComandos.analizarComando(
					"USER CREATE; Pedro; Lopez Martin; 87654321X; pedro@correo.com; Otra2345#; 623456789; 9876543210987654");
			GestorComandos.analizarComando(
					"USER CREATE; Laura; Martin Ruiz; 11111111H; laura@correo.com; Laura345$; 634567890; 1111222233334444");
		});
	}

	@AfterEach
	void tearDown() {
		Persistencia.limpiarDirectorioTemporal();
	}

	private String capturarSalida(Runnable accion) {
		PrintStream salidaOriginal = System.out;
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		try {
			System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
			accion.run();
		} finally {
			System.setOut(salidaOriginal);
		}
		return buffer.toString(StandardCharsets.UTF_8);
	}

	private Set<Path> listarSubdirectoriosTmp() throws IOException {
		Path tmp = Path.of("tmp");
		if (!Files.exists(tmp)) {
			return Set.of();
		}
		Set<Path> subdirs = new HashSet<>();
		try (Stream<Path> stream = Files.list(tmp)) {
			stream.forEach(subdirs::add);
		}
		return subdirs;
	}

	@Test
	@DisplayName("F2-C08: Persistencia y reconstrucción completa de usuarios, grupos, entradas y atracciones")
	void testPersistenciaCompletaYReconstruccionEstado() {
		capturarSalida(() -> {
			GestorComandos.analizarComando("GROUP CREATE; G01; Familia Garcia");
			GestorComandos.analizarComando("GROUP ADD; G01; ana@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G01; pedro@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G01; laura@correo.com");
			GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-15");
			GestorComandos.analizarComando("GROUPTICKET CREATE; TG01; G01; 2027-04-15");
			GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 20");
		});

		// Simular reinicio completo de la aplicación en modo persistencia normal
		Persistencia.inicializar(false);

		// Verificar reconstrucción de usuarios
		assertEquals(3, Persistencia.USUARIOS.size());
		Usuario ana = Persistencia.USUARIOS.get("12345678Z");
		Usuario pedro = Persistencia.USUARIOS.get("87654321X");
		Usuario laura = Persistencia.USUARIOS.get("11111111H");
		assertNotNull(ana);
		assertNotNull(pedro);
		assertNotNull(laura);

		// Verificar reconstrucción del grupo con referencias reales a Usuario
		Grupo g01 = gestor.buscarGrupo("G01");
		assertNotNull(g01);
		assertEquals("Familia Garcia", g01.getNombre());
		assertEquals(3, g01.getMiembros().size());
		assertSame(ana, g01.getMiembros().get("12345678Z"));
		assertSame(pedro, g01.getMiembros().get("87654321X"));
		assertSame(laura, g01.getMiembros().get("11111111H"));

		// Verificar reconstrucción de la entrada individual
		Entrada t001 = gestor.buscarEntrada("T001");
		assertNotNull(t001);
		assertTrue(t001.esEntradaIndividual());
		assertFalse(t001.esParteDeGrupo());
		assertEquals(LocalDate.of(2027, 4, 15), t001.getFecha());
		assertEquals(40.00, t001.getPrecio(), 0.001);
		assertEquals(1, t001.getUsuarios().size());
		assertSame(ana, t001.getUsuarios().get(0));

		// Verificar reconstrucción de la entrada de grupo (3 miembros -> 10% desc. -> 3 * 36.00 = 108.00)
		Entrada tg01 = gestor.buscarEntrada("TG01");
		assertNotNull(tg01);
		assertTrue(tg01.esEntradaGrupo());
		assertTrue(tg01.perteneceAGrupo(g01));
		assertEquals(108.00, tg01.getPrecio(), 0.001);
		assertEquals(3, tg01.getUsuarios().size());

		// Verificar que todas las entradas derivadas están registradas en el espacio común de IDs
		assertEquals(5, gestor.getEntradas().size());
		Entrada hijaAna = gestor.buscarEntrada("TG01:12345678Z");
		assertNotNull(hijaAna);
		assertTrue(hijaAna.esEntradaIndividual());
		assertTrue(hijaAna.esParteDeGrupo());
		assertEquals(36.00, hijaAna.getPrecio(), 0.001);
		assertSame(ana, hijaAna.getUsuarios().get(0));
		assertTrue(gestor.existeEntrada("TG01:87654321X"));
		assertTrue(gestor.existeEntrada("TG01:11111111H"));

		// Verificar reconstrucción de la atracción
		Atraccion a01 = gestor.buscarAtraccion("A01");
		assertNotNull(a01);
		assertEquals("Dragon Rojo", a01.getNombre());
		assertEquals(20, a01.getCapacidadMaxima());
		assertEquals(0, a01.getNumeroOcupantes());
	}

	@Test
	@DisplayName("F2-C08: Los ocupantes de una atracción no se persisten y comienzan vacíos tras reiniciar")
	void testOcupantesAtraccionNoSePersistenTrasReinicio() {
		capturarSalida(() -> {
			GestorComandos.analizarComando("ATTRACTION CREATE; A01; Dragon Rojo; 20");
			GestorComandos.analizarComando("TICKET CREATE; T001; ana@correo.com; 2027-04-15");
			GestorComandos.analizarComando("ATTRACTION ENTER; A01; T001");
		});

		assertEquals(1, gestor.buscarAtraccion("A01").getNumeroOcupantes());

		// Reinicio desde disco
		Persistencia.inicializar(false);

		Atraccion a01 = gestor.buscarAtraccion("A01");
		assertNotNull(a01);
		assertEquals(0, a01.getNumeroOcupantes());
		assertEquals(20, a01.getPlazasDisponibles());
		assertTrue(a01.getOcupantes().isEmpty());
		assertThrows(UnsupportedOperationException.class, () -> a01.getCorreosOcupantes().add("otro@correo.com"));

		String salidaLista = capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION LIST; A01"));
		assertTrue(salidaLista.contains("no tiene usuarios actualmente"));

		String salidaEstado = capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION STATUS; A01"));
		assertTrue(salidaEstado.contains("Identificador: A01"));
		assertTrue(salidaEstado.contains("Usuarios presentes: 0"));
		assertTrue(salidaEstado.contains("Plazas disponibles: 20"));
		assertTrue(salidaEstado.contains("Ninguno"));
		assertEquals(0, a01.getNumeroOcupantes());
	}

	@Test
	@DisplayName("F2-C08: Las entradas históricas se conservan intactas tras eliminar el grupo o el usuario y reiniciar")
	void testPersistenciaHistoricaTrasEliminarGrupoYUsuario() {
		capturarSalida(() -> {
			GestorComandos.analizarComando("GROUP CREATE; G01; Pareja");
			GestorComandos.analizarComando("GROUP ADD; G01; ana@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G01; pedro@correo.com");
			GestorComandos.analizarComando("GROUPTICKET CREATE; TG01; G01; 2027-04-15");
			GestorComandos.analizarComando("TICKET CREATE; T001; laura@correo.com; 2027-04-15");
			// Avanzar fecha para convertir ambas entradas en históricas
			GestorComandos.analizarComando("SYSTEM DATE; 2027-04-20");
			GestorComandos.analizarComando("GROUP DELETE; G01");
			GestorComandos.analizarComando("USER DELETE; laura@correo.com; Laura345$");
		});

		// Simular reinicio del sistema
		Persistencia.inicializar(false);

		// Ni el grupo ni Laura deben existir como entidades activas
		assertNull(gestor.buscarGrupo("G01"));
		assertNull(Persistencia.USUARIOS.get("11111111H"));

		// La entrada individual histórica de Laura debe conservarse como registro fiscal
		Entrada t001 = gestor.buscarEntrada("T001");
		assertNotNull(t001);
		assertTrue(t001.esEntradaIndividual());
		assertEquals(40.00, t001.getPrecio(), 0.001);
		assertTrue(t001.getUsuarios().isEmpty());
		assertEquals("INDIVIDUAL;T001;2027-04-15;40.0;0.0;11111111H", t001.aLineaPersistencia());

		// La entrada de grupo histórica debe conservar composición y precio con referencia al grupo a null
		Entrada tg01 = gestor.buscarEntrada("TG01");
		assertNotNull(tg01);
		assertTrue(tg01.esEntradaGrupo());
		assertFalse(tg01.perteneceAGrupo(new Grupo("G01", "Pareja")));
		assertEquals(80.00, tg01.getPrecio(), 0.001);
		assertEquals(2, tg01.getUsuarios().size());
		assertEquals("GRUPO;TG01;2027-04-15;40.0;;0.0;12345678Z,87654321X", tg01.aLineaPersistencia());
		assertTrue(gestor.existeEntrada("TG01:12345678Z"));
		assertTrue(gestor.existeEntrada("TG01:87654321X"));
	}

	@Test
	@DisplayName("F2-C08: Las bajas de entradas futuras, cambios de grupo y actualizaciones de usuario se reflejan en disco")
	void testPersistenciaReflejaEliminacionesYModificaciones() {
		capturarSalida(() -> {
			GestorComandos.analizarComando("GROUP CREATE; G02; Amigos");
			GestorComandos.analizarComando("GROUP ADD; G02; ana@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G02; pedro@correo.com");
			GestorComandos.analizarComando("TICKET CREATE; T_FUT; laura@correo.com; 2027-04-20");
			GestorComandos.analizarComando("GROUPTICKET CREATE; TG_FUT; G02; 2027-04-20");

			// Eliminar entradas futuras, retirar miembro, eliminar usuario y actualizar email
			GestorComandos.analizarComando("TICKET DELETE; T_FUT");
			GestorComandos.analizarComando("GROUPTICKET DELETE; TG_FUT");
			GestorComandos.analizarComando("GROUP REMOVE; G02; pedro@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G02; laura@correo.com");
			GestorComandos.analizarComando("USER DELETE; laura@correo.com; Laura345$");
			GestorComandos.analizarComando("USER UPDATE; ana@correo.com; Clave123!; EMAIL; ana.nueva@correo.com");
		});

		// Simular reinicio
		Persistencia.inicializar(false);

		assertNull(gestor.buscarEntrada("T_FUT"));
		assertNull(gestor.buscarEntrada("TG_FUT"));
		assertNull(gestor.buscarEntrada("TG_FUT:12345678Z"));
		assertTrue(gestor.getEntradas().isEmpty());

		assertNull(Persistencia.USUARIOS.get("11111111H"));
		assertEquals("ana.nueva@correo.com", Persistencia.USUARIOS.get("12345678Z").getEmail());

		Grupo g02 = gestor.buscarGrupo("G02");
		assertNotNull(g02);
		assertEquals(1, g02.getMiembros().size());
		assertTrue(g02.contieneMiembro(Persistencia.USUARIOS.get("12345678Z")));
		assertFalse(g02.contieneMiembro(Persistencia.USUARIOS.get("87654321X")));
	}

	@Test
	@DisplayName("F2-C08: Modo --fly aísla los repositorios en un directorio temporal y lo elimina al limpiar")
	void testModoFlyAislamientoYLimpiezaAutomatica() throws IOException {
		// Guardar datos en el entorno permanente
		capturarSalida(() -> {
			GestorComandos.analizarComando("GROUP CREATE; G_REAL; Grupo Permanente");
			GestorComandos.analizarComando("ATTRACTION CREATE; A_REAL; Noria Real; 30");
		});

		Set<Path> tmpAntes = listarSubdirectoriosTmp();

		// Iniciar modo temporal (--fly)
		String salidaFly = capturarSalida(() -> Persistencia.inicializar(true));
		assertTrue(salidaFly.contains("--fly"));
		assertTrue(salidaFly.contains("tmp"));

		// Verificar que el entorno temporal arranca vacío y crea su directorio propio
		assertTrue(Persistencia.USUARIOS.isEmpty());
		assertTrue(gestor.getGrupos().isEmpty());
		assertTrue(gestor.getEntradas().isEmpty());
		assertTrue(gestor.getAtracciones().isEmpty());

		Set<Path> tmpDurante = listarSubdirectoriosTmp();
		tmpDurante.removeAll(tmpAntes);
		assertEquals(1, tmpDurante.size(), "Debe haberse creado exactamente un directorio temporal con timestamp");
		Path dirTemporal = tmpDurante.iterator().next();
		assertTrue(Files.exists(dirTemporal.resolve("persistencia.txt")));
		assertTrue(Files.exists(dirTemporal.resolve("grupos.txt")));
		assertTrue(Files.exists(dirTemporal.resolve("entradas.txt")));
		assertTrue(Files.exists(dirTemporal.resolve("atracciones.txt")));

		// Crear entidades solo dentro del modo temporal
		capturarSalida(() -> {
			GestorComandos.analizarComando(
					"USER CREATE; Marta; Sanchez Perez; 00000000T; marta@correo.com; Marta456%; 645678901; 2222333344445555");
			GestorComandos.analizarComando("GROUP CREATE; G_FLY; Grupo Temporal");
			GestorComandos.analizarComando("ATTRACTION CREATE; A_FLY; Atraccion Temporal; 10");
		});

		assertNotNull(gestor.buscarGrupo("G_FLY"));
		assertNotNull(gestor.buscarAtraccion("A_FLY"));
		assertTrue(Files.readString(dirTemporal.resolve("grupos.txt")).contains("G_FLY"));
		assertFalse(Files.readString(FICHERO_GRUPOS).contains("G_FLY"));

		// Limpiar directorio temporal y verificar que ha desaparecido
		Persistencia.limpiarDirectorioTemporal();
		assertFalse(Files.exists(dirTemporal));

		// Volver al modo permanente y comprobar que nada se alteró
		Persistencia.inicializar(false);
		assertNotNull(gestor.buscarGrupo("G_REAL"));
		assertNotNull(gestor.buscarAtraccion("A_REAL"));
		assertNull(gestor.buscarGrupo("G_FLY"));
		assertNull(gestor.buscarAtraccion("A_FLY"));
		assertNull(Persistencia.USUARIOS.get("00000000T"));
		assertEquals(3, Persistencia.USUARIOS.size());
	}

	@Test
	@DisplayName("F2-C08: Ejecución completa de App.main con --fly y fichero de comandos limpia el directorio temporal")
	void testEjecucionAppConModoFlyYFicheroDeComandos() throws IOException {
		// Guardar un grupo permanente para comprobar que no se corrompe
		capturarSalida(() -> GestorComandos.analizarComando("GROUP CREATE; G_PERM; Permanente"));

		Path ficheroComandos = Files.createTempFile("input_fase2_test_", ".txt");
		Set<Path> tmpAntes = listarSubdirectoriosTmp();
		try {
			String guionComandos = String.join("\n",
					"SYSTEM DATE; 2027-04-15",
					"SYSTEM PRICE; 40.00",
					"USER CREATE; Marta; Sanchez Perez; 00000000T; marta@correo.com; Marta456%; 645678901; 2222333344445555",
					"GROUP CREATE; G_TMP; Grupo Fly",
					"GROUP ADD; G_TMP; marta@correo.com",
					"ATTRACTION CREATE; A_TMP; Montaña Fly; 5",
					"GROUPTICKET CREATE; TG_TMP; G_TMP; 2027-04-15",
					"ATTRACTION ENTER; A_TMP; TG_TMP",
					"ATTRACTION STATUS; A_TMP",
					"EXIT"
			);
			Files.writeString(ficheroComandos, guionComandos, StandardCharsets.UTF_8);

			String salida = capturarSalida(() -> App.main(new String[] { "--fly", ficheroComandos.toString() }));

			assertTrue(salida.contains("Modo temporal (--fly) activo"));
			assertTrue(salida.contains("Identificador: A_TMP"));
			assertTrue(salida.contains("Usuarios presentes: 1"));
			assertTrue(salida.contains("marta@correo.com"));

			// Verificar que no quedó ningún directorio temporal residual
			assertEquals(tmpAntes, listarSubdirectoriosTmp());

			// Verificar que los ficheros permanentes no contienen nada del modo --fly
			assertFalse(Files.readString(FICHERO_GRUPOS).contains("G_TMP"));
			assertTrue(Files.readString(FICHERO_GRUPOS).contains("G_PERM"));
		} finally {
			Files.deleteIfExists(ficheroComandos);
		}
	}

	@Test
	@DisplayName("F2-C08: App.main con --fly y fichero inexistente muestra error y limpia el directorio temporal")
	void testEjecucionAppConFicheroInexistenteEnModoFlyLimpiaTemporal() throws IOException {
		Set<Path> tmpAntes = listarSubdirectoriosTmp();

		String salida = capturarSalida(
				() -> App.main(new String[] { "--fly", "fichero_inexistente_f2_c08.txt" }));

		assertTrue(salida.toLowerCase().contains("error"));
		assertEquals(tmpAntes, listarSubdirectoriosTmp());
	}

	@Test
	@DisplayName("F2-C08: Serialización polimórfica, tolerancia a líneas vacías/malformadas y métodos defensivos")
	void testSerializacionPolimorficaYMetodosDefensivos() throws IOException {
		// Comprobación defensiva de EntradaIndividual reconstruida sin objeto Usuario (registro histórico)
		EntradaIndividual historica = new EntradaIndividual(
				"T_HIST",
				LocalDate.of(2027, 1, 10),
				40.00,
				null,
				"12345678Z",
				0.20,
				false
		);
		assertNull(historica.getUsuario());
		assertEquals("12345678Z", historica.getDniUsuario());
		assertEquals(0.20, historica.getDescuento(), 0.001);
		assertEquals(32.00, historica.getPrecio(), 0.001);
		assertTrue(historica.getUsuarios().isEmpty());
		assertFalse(historica.contieneUsuario(null));
		assertTrue(historica.contieneUsuario(Persistencia.USUARIOS.get("12345678Z")));
		assertEquals("INDIVIDUAL;T_HIST;2027-01-10;40.0;0.2;12345678Z", historica.aLineaPersistencia());

		// EntradaIndividual con DNI vacío o nulo no debe lanzar excepción en contieneUsuario
		EntradaIndividual sinDni = new EntradaIndividual(
				"T_VACIA",
				LocalDate.of(2027, 1, 10),
				40.00,
				null,
				"",
				0.0,
				false
		);
		assertFalse(sinDni.contieneUsuario(Persistencia.USUARIOS.get("12345678Z")));

		// EntradaGrupo reconstruida con grupo == null
		EntradaIndividual hija = new EntradaIndividual(
				"TG_H:12345678Z",
				LocalDate.of(2027, 1, 10),
				40.00,
				null,
				"12345678Z",
				0.10,
				true
		);
		EntradaGrupo grupoHistorico = new EntradaGrupo(
				"TG_H",
				LocalDate.of(2027, 1, 10),
				40.00,
				null,
				List.of(hija)
		);
		assertNull(grupoHistorico.getGrupo());
		assertEquals(36.00, grupoHistorico.getPrecio(), 0.001);
		assertEquals("GRUPO;TG_H;2027-01-10;40.0;;0.1;12345678Z", grupoHistorico.aLineaPersistencia());

		// limpiarDirectorioTemporal() en modo normal NO debe eliminar los ficheros permanentes
		Persistencia.limpiarDirectorioTemporal();
		assertTrue(Files.exists(FICHERO_USUARIOS));
		assertTrue(Files.exists(FICHERO_GRUPOS));

		// Tolerancia a líneas en blanco y líneas incompletas en los ficheros de texto al cargar
		Files.writeString(FICHERO_GRUPOS, "\nlinea_incompleta\nG_OK;Grupo Valido;12345678Z\n\n", StandardCharsets.UTF_8);
		Files.writeString(FICHERO_ATRACCIONES, "\nA_MAL;SinCapacidad\nA_OK;Carrusel;15\n", StandardCharsets.UTF_8);
		Files.writeString(FICHERO_ENTRADAS, "\nlinea_mala\nINDIVIDUAL;T_OK;2027-04-15;40.0;0.0;12345678Z\n",
				StandardCharsets.UTF_8);

		assertDoesNotThrow(() -> Persistencia.inicializar(false));
		assertNotNull(gestor.buscarGrupo("G_OK"));
		assertEquals(1, gestor.buscarGrupo("G_OK").getMiembros().size());
		assertNotNull(gestor.buscarAtraccion("A_OK"));
		assertEquals(15, gestor.buscarAtraccion("A_OK").getCapacidadMaxima());
		assertNotNull(gestor.buscarEntrada("T_OK"));
	}
}
