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

@DisplayName("Hito F2-C10: Integración completa de la Entrega 2")
class IntegracionEntrega2Test {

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
	@DisplayName("F2-C10: Flujo completo de Fase 1 y Fase 2 mediante App.main en modo --fly")
	void testFlujoCompletoEntrega2EnModoFly() throws IOException {
		// Crear un elemento previo en persistencia permanente para verificar aislamiento
		capturarSalida(() -> GestorComandos.analizarComando("ATTRACTION CREATE; A_ORIG; Noria Base; 15"));

		Path ficheroScript = Files.createTempFile("integracion_f2_", ".txt");
		Set<Path> tmpAntes = listarSubdirectoriosTmp();
		try {
			String guion = String.join("\n",
					"SYSTEM DATE; 2027-04-15",
					"SYSTEM PRICE; 40.00",
					"USER CREATE; Ana; Garcia Lopez; 12345678Z; ana@correo.com; Clave123!; 612345678; 1234567890123456",
					"USER CREATE; Pedro; Lopez Martin; 87654321X; pedro@correo.com; Otra2345#; 623456789; 9876543210987654",
					"USER CREATE; Laura; Martin Ruiz; 11111111H; laura@correo.com; Laura345$; 634567890; 1111222233334444",
					"USER CREATE; Marta; Sanchez Perez; 00000000T; marta@correo.com; Marta456%; 645678901; 2222333344445555",
					"USER UPDATE; ana@correo.com; Clave123!; PHONE; 699888777",
					"GROUP CREATE; G01; Familia Garcia",
					"GROUP ADD; G01; ana@correo.com",
					"GROUP ADD; G01; pedro@correo.com",
					"GROUP ADD; G01; laura@correo.com",
					"ATTRACTION CREATE; A01; Dragon Rojo; 20",
					"ATTRACTION CREATE; A02; Torre del Cielo; 2",
					"GROUPTICKET CREATE; TG01; G01; 2027-04-15",
					"ATTRACTION ENTER; A02; TG01",
					"ATTRACTION ENTER; A01; TG01",
					"ATTRACTION STATUS; A01",
					"ATTRACTION EXIT; A01; ana@correo.com",
					"ATTRACTION EXIT; A01; pedro@correo.com",
					"ATTRACTION EXIT; A01; laura@correo.com",
					"ATTRACTION STATUS; A01",
					"TICKET CREATE; T001; ana@correo.com; 2027-04-15",
					"ATTRACTION ENTER; A02; T001",
					"ATTRACTION LIST; A02",
					"ATTRACTION EXIT; A02; ana@correo.com",
					"SYSTEM PRICE; 45.50",
					"TICKET CREATE; T002; marta@correo.com; 2027-04-20",
					"TICKET DELETE; T002",
					"USER DELETE; marta@correo.com; Marta456%",
					"GROUP CREATE; G02; Visita Mayo",
					"GROUP ADD; G02; pedro@correo.com",
					"GROUP ADD; G02; laura@correo.com",
					"GROUPTICKET CREATE; TG02; G02; 2027-04-20",
					"GROUPTICKET DELETE; TG02",
					"GROUP REMOVE; G02; laura@correo.com",
					"GROUP DELETE; G02",
					"HELP",
					"EXIT"
			);
			Files.writeString(ficheroScript, guion, StandardCharsets.UTF_8);

			String salida = capturarSalida(() -> App.main(new String[] { "--fly", ficheroScript.toString() }));

			// Verificar precios (3 miembros con 10% -> 108.00; individual -> 40.00; tras SYSTEM PRICE -> 45.50; 2 miembros 0% -> 91.00)
			assertTrue(salida.contains("108.00 euros"));
			assertTrue(salida.contains("40.00 euros"));
			assertTrue(salida.contains("45.50 euros"));
			assertTrue(salida.contains("91.00 euros"));

			// Verificar rechazo atómico en A02 (aforo 2 < 3) y acceso/salida correctos en A01
			assertTrue(salida.contains("no dispone de capacidad suficiente para los 3 usuarios"));
			assertTrue(salida.contains("Acceso concedido a la atracción A01 para 3 usuario(s)"));
			assertTrue(salida.contains("Usuarios presentes: 3"));
			assertTrue(salida.contains("Plazas disponibles: 17"));
			assertTrue(salida.contains("Usuarios presentes: 0"));
			assertTrue(salida.contains("Plazas disponibles: 20"));

			// Verificar liberaciones de Marta y G02
			assertTrue(salida.contains("El usuario se ha eliminado correctamente."));
			assertTrue(salida.contains("El grupo se ha eliminado correctamente."));

			// Verificar limpieza de tmp/ e integridad de los ficheros permanentes
			assertEquals(tmpAntes, listarSubdirectoriosTmp());
			assertTrue(Files.readString(FICHERO_ATRACCIONES).contains("A_ORIG"));
			assertFalse(Files.readString(FICHERO_ATRACCIONES).contains("A01"));
		} finally {
			Files.deleteIfExists(ficheroScript);
		}
	}

	@Test
	@DisplayName("F2-C10: Coexistencia entre dos ejecuciones permanentes y conservación histórica tras bajas")
	void testCoexistenciaEntreDosEjecucionesPermanentes() throws IOException {
		Path script1 = Files.createTempFile("ejecucion1_f2_", ".txt");
		Path script2 = Files.createTempFile("ejecucion2_f2_", ".txt");

		try {
			// Ejecución 1: alta de usuarios, cambio de correo, grupo, entrada de grupo y acceso a atracción
			Files.writeString(script1, String.join("\n",
					"SYSTEM DATE; 2027-04-15",
					"SYSTEM PRICE; 40.00",
					"USER CREATE; Ana; Garcia Lopez; 12345678Z; ana@correo.com; Clave123!; 612345678; 1234567890123456",
					"USER CREATE; Pedro; Lopez Martin; 87654321X; pedro@correo.com; Otra2345#; 623456789; 9876543210987654",
					"GROUP CREATE; G01; Pareja",
					"GROUP ADD; G01; ana@correo.com",
					"GROUP ADD; G01; pedro@correo.com",
					"USER UPDATE; ana@correo.com; Clave123!; EMAIL; ana.actualizada@correo.com",
					"GROUPTICKET CREATE; TG01; G01; 2027-04-15",
					"ATTRACTION CREATE; A01; Dragon Rojo; 10",
					"ATTRACTION ENTER; A01; TG01",
					"EXIT"
			), StandardCharsets.UTF_8);

			capturarSalida(() -> App.main(new String[] { script1.toString() }));

			// Simular inicio de nueva JVM (precio base vuelve a 40.00)
			gestor.setPrecioActual(40.00);

			// Ejecución 2: atracción vacía al arrancar; al avanzar la fecha, TG01 es histórica y permite bajas
			Files.writeString(script2, String.join("\n",
					"SYSTEM DATE; 2027-04-20",
					"ATTRACTION STATUS; A01",
					"GROUP DELETE; G01",
					"USER DELETE; ana.actualizada@correo.com; Clave123!",
					"EXIT"
			), StandardCharsets.UTF_8);

			String salida2 = capturarSalida(() -> App.main(new String[] { script2.toString() }));

			// La atracción debe haber arrancado vacía tras el reinicio
			assertTrue(salida2.contains("Identificador: A01"));
			assertTrue(salida2.contains("Usuarios presentes: 0"));
			assertTrue(salida2.contains("Plazas disponibles: 10"));

			// Grupo y usuario eliminados al pasar a histórico
			assertTrue(salida2.contains("El grupo se ha eliminado correctamente."));
			assertTrue(salida2.contains("El usuario se ha eliminado correctamente."));
			assertNull(gestor.buscarGrupo("G01"));
			assertNull(Persistencia.USUARIOS.get("12345678Z"));
			assertNotNull(Persistencia.USUARIOS.get("87654321X"));

			// La entrada histórica TG01 debe seguir persistida con su composición y precio original
			Entrada tg01 = gestor.buscarEntrada("TG01");
			assertNotNull(tg01);
			assertEquals(80.00, tg01.getPrecio(), 0.001);
			assertTrue(Files.readString(FICHERO_ENTRADAS).contains("GRUPO;TG01;2027-04-15;40.0;;0.0;12345678Z,87654321X"));
		} finally {
			Files.deleteIfExists(script1);
			Files.deleteIfExists(script2);
		}
	}

	@Test
	@DisplayName("F2-C10: Validación integrada de tramos de descuento, bloqueo indirecto y colisión de IDs derivados")
	void testDescuentosTramosBloqueosYColisionDerivados() {
		capturarSalida(() -> {
			GestorComandos.analizarComando(
					"USER CREATE; Ana; Garcia; 12345678Z; ana@correo.com; Clave123!; 612345678; 1234567890123456");
			GestorComandos.analizarComando(
					"USER CREATE; Pedro; Lopez; 87654321X; pedro@correo.com; Otra2345#; 623456789; 9876543210987654");
			GestorComandos.analizarComando(
					"USER CREATE; Laura; Martin; 11111111H; laura@correo.com; Laura345$; 634567890; 1111222233334444");
			GestorComandos.analizarComando(
					"USER CREATE; Marta; Sanchez; 00000000T; marta@correo.com; Marta456%; 645678901; 2222333344445555");
			GestorComandos.analizarComando(
					"USER CREATE; Carlos; Diaz; 22222222J; carlos@correo.com; Carlos56!; 656789012; 3333444455556666");
			GestorComandos.analizarComando(
					"USER CREATE; Sofia; Ruiz; 33333333P; sofia@correo.com; Sofia678#; 667890123; 4444555566667777");
			GestorComandos.analizarComando("GROUP CREATE; G06; Pandilla Seis");
			GestorComandos.analizarComando("GROUP ADD; G06; ana@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G06; pedro@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G06; laura@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G06; marta@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G06; carlos@correo.com");
			GestorComandos.analizarComando("GROUP ADD; G06; sofia@correo.com");
		});

		// Verificar todos los tramos de descuento del enunciado
		assertEquals(0.0, EntradaGrupo.calcularDescuento(2), 0.0001);
		assertEquals(0.10, EntradaGrupo.calcularDescuento(3), 0.0001);
		assertEquals(0.10, EntradaGrupo.calcularDescuento(5), 0.0001);
		assertEquals(0.20, EntradaGrupo.calcularDescuento(6), 0.0001);
		assertEquals(0.20, EntradaGrupo.calcularDescuento(10), 0.0001);
		assertEquals(0.50, EntradaGrupo.calcularDescuento(11), 0.0001);

		// Colisión previa con identificador derivado: no debe crear parcialmente la entrada de grupo
		capturarSalida(() -> GestorComandos.analizarComando("TICKET CREATE; TG06:12345678Z; ana@correo.com; 2027-04-15"));
		String salidaColision = capturarSalida(
				() -> GestorComandos.analizarComando("GROUPTICKET CREATE; TG06; G06; 2027-04-15"));
		assertTrue(salidaColision.toLowerCase().contains("error"));
		assertNull(gestor.buscarEntrada("TG06"));
		assertNull(gestor.buscarEntrada("TG06:87654321X"));

		// Compra válida con 6 miembros -> 20% descuento -> 6 * 32.00 = 192.00 euros
		String salidaCompra = capturarSalida(
				() -> GestorComandos.analizarComando("GROUPTICKET CREATE; TG_OK; G06; 2027-04-15"));
		assertTrue(salidaCompra.contains("192.00 euros"));
		assertEquals(192.00, gestor.buscarEntrada("TG_OK").getPrecio(), 0.001);

		// Bloqueo: no se puede borrar una entrada hija ni eliminar al usuario con entrada de grupo activa
		String salidaHija = capturarSalida(() -> GestorComandos.analizarComando("TICKET DELETE; TG_OK:87654321X"));
		assertTrue(salidaHija.toLowerCase().contains("error"));
		assertNotNull(gestor.buscarEntrada("TG_OK:87654321X"));

		String salidaBorradoUser = capturarSalida(
				() -> GestorComandos.analizarComando("USER DELETE; pedro@correo.com; Otra2345#"));
		assertTrue(salidaBorradoUser.toLowerCase().contains("error"));
		assertNotNull(Persistencia.USUARIOS.get("87654321X"));
	}

	@Test
	@DisplayName("F2-C10: El comando HELP muestra la sintaxis completa de Fase 1 y Fase 2")
	void testComandoHelpContieneSintaxisCompletaEntrega2() {
		String salidaHelp = capturarSalida(() -> GestorComandos.analizarComando("HELP"));

		List<String> comandosEsperados = List.of(
				"USER CREATE",
				"USER DELETE",
				"USER UPDATE",
				"SYSTEM DATE",
				"SYSTEM PRICE",
				"GROUP CREATE",
				"GROUP ADD",
				"GROUP REMOVE",
				"GROUP DELETE",
				"TICKET CREATE",
				"TICKET DELETE",
				"GROUPTICKET CREATE",
				"GROUPTICKET DELETE",
				"ATTRACTION CREATE",
				"ATTRACTION ENTER",
				"ATTRACTION EXIT",
				"ATTRACTION LIST",
				"ATTRACTION STATUS",
				"HELP",
				"EXIT"
		);

		for (String comando : comandosEsperados) {
			assertTrue(salidaHelp.contains(comando), "HELP debe incluir el comando: " + comando);
		}
	}
}