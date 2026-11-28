package upm.etsisi.poo.citim21_13;

import org.junit.jupiter.api.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hito F2-C04: Entradas de Grupo y Bloqueos")
class EntradasGrupoTest {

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

		GestorComandos.analizarComando("USER CREATE; U1; Ap1; 00000001R; u1@correo.com; Clave1!; 600000001; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U2; Ap2; 00000002W; u2@correo.com; Clave1!; 600000002; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U3; Ap3; 00000003A; u3@correo.com; Clave1!; 600000003; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U4; Ap4; 00000004G; u4@correo.com; Clave1!; 600000004; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U5; Ap5; 00000005M; u5@correo.com; Clave1!; 600000005; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U6; Ap6; 00000006Y; u6@correo.com; Clave1!; 600000006; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U7; Ap7; 00000007F; u7@correo.com; Clave1!; 600000007; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U8; Ap8; 00000008P; u8@correo.com; Clave1!; 600000008; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U9; Ap9; 00000009D; u9@correo.com; Clave1!; 600000009; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U10; Ap10; 00000010X; u10@correo.com; Clave1!; 600000010; 1111111111111111");
		GestorComandos.analizarComando("USER CREATE; U11; Ap11; 00000011B; u11@correo.com; Clave1!; 600000011; 1111111111111111");
	}

	@Test
	@DisplayName("F2-C04: GROUPTICKET CREATE rechaza grupos vacíos, fechas pasadas y colisiones de ID")
	void testValidacionesCreacionEntradaGrupo() {
		GestorComandos.analizarComando("GROUP CREATE; G_VACIO; Grupo Vacio");
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG_ERR; G_VACIO; 2027-04-15");
		assertNull(gestor.buscarEntrada("TG_ERR"), "No se puede crear entrada para un grupo vacío");

		GestorComandos.analizarComando("GROUP ADD; G_VACIO; u1@correo.com");
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG_PASADA; G_VACIO; 2027-04-14");
		assertNull(gestor.buscarEntrada("TG_PASADA"));

		GestorComandos.analizarComando("TICKET CREATE; TG_COL:00000001R; u2@correo.com; 2027-04-15");
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG_COL; G_VACIO; 2027-04-15");
		assertNull(gestor.buscarEntrada("TG_COL"), "No debe crearse parcialmente si colisiona un ID derivado");
	}

	@Test
	@DisplayName("F2-C04: Descuentos por tamaño de grupo (0%, 10%, 20% y 50%) y generación de sub-entradas")
	void testDescuentosYComposicionEntradaGrupo() {
		// Tramo < 3 miembros (0%)
		GestorComandos.analizarComando("GROUP CREATE; G2; Dos");
		GestorComandos.analizarComando("GROUP ADD; G2; u1@correo.com");
		GestorComandos.analizarComando("GROUP ADD; G2; u2@correo.com");
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG2; G2; 2027-04-15");

		Entrada tg2 = gestor.buscarEntrada("TG2");
		assertNotNull(tg2);
		assertTrue(tg2.esEntradaGrupo());
		assertEquals(80.00, tg2.getPrecio(), 0.001);

		Entrada sub1 = gestor.buscarEntrada("TG2:00000001R");
		assertNotNull(sub1);
		assertTrue(sub1.esEntradaIndividual());
		assertTrue(sub1.esParteDeGrupo());
		assertEquals(40.00, sub1.getPrecio(), 0.001);

		// Tramo 3 a 5 miembros (10%)
		GestorComandos.analizarComando("GROUP CREATE; G3; Tres");
		for (int i = 1; i <= 3; i++) {
			GestorComandos.analizarComando("GROUP ADD; G3; u" + i + "@correo.com");
		}
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG3; G3; 2027-04-15");
		assertEquals(108.00, gestor.buscarEntrada("TG3").getPrecio(), 0.001);

		// Tramo 6 a 10 miembros (20%)
		GestorComandos.analizarComando("GROUP CREATE; G6; Seis");
		for (int i = 1; i <= 6; i++) {
			GestorComandos.analizarComando("GROUP ADD; G6; u" + i + "@correo.com");
		}
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG6; G6; 2027-04-15");
		assertEquals(192.00, gestor.buscarEntrada("TG6").getPrecio(), 0.001);

		// Tramo > 10 miembros (50%)
		GestorComandos.analizarComando("GROUP CREATE; G11; Once");
		for (int i = 1; i <= 11; i++) {
			GestorComandos.analizarComando("GROUP ADD; G11; u" + i + "@correo.com");
		}
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG11; G11; 2027-04-15");
		assertEquals(220.00, gestor.buscarEntrada("TG11").getPrecio(), 0.001);
	}

	@Test
	@DisplayName("F2-C04: Bloqueo de grupo activo, GROUPTICKET DELETE y desbloqueo posterior")
	void testBloqueoGrupoYBorradoEntradaGrupo() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Grupo Excursion");
		GestorComandos.analizarComando("GROUP ADD; G01; u1@correo.com");
		GestorComandos.analizarComando("GROUP ADD; G01; u2@correo.com");

		GestorComandos.analizarComando("GROUPTICKET CREATE; TG01; G01; 2027-04-20");

		GestorComandos.analizarComando("TICKET DELETE; TG01:00000001R");
		assertNotNull(gestor.buscarEntrada("TG01:00000001R"));

		GestorComandos.analizarComando("GROUP ADD; G01; u3@correo.com");
		assertEquals(2, gestor.buscarGrupo("G01").getMiembros().size());

		GestorComandos.analizarComando("GROUP REMOVE; G01; u1@correo.com");
		assertEquals(2, gestor.buscarGrupo("G01").getMiembros().size());

		GestorComandos.analizarComando("GROUP DELETE; G01");
		assertNotNull(gestor.buscarGrupo("G01"));

		GestorComandos.analizarComando("GROUPTICKET DELETE; TG01");
		assertNull(gestor.buscarEntrada("TG01"));
		assertNull(gestor.buscarEntrada("TG01:00000001R"));
		assertNull(gestor.buscarEntrada("TG01:00000002W"));

		GestorComandos.analizarComando("GROUP REMOVE; G01; u2@correo.com");
		assertEquals(1, gestor.buscarGrupo("G01").getMiembros().size());

		GestorComandos.analizarComando("GROUP DELETE; G01");
		assertNull(gestor.buscarGrupo("G01"));
	}

	@Test
	@DisplayName("F2-C04: GROUPTICKET DELETE no borra hoy, pero al pasar la fecha desbloquea y desvincula el grupo")
	void testEntradaGrupoHoyYDesvinculacionHistorica() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Grupo Hoy");
		GestorComandos.analizarComando("GROUP ADD; G01; u1@correo.com");
		GestorComandos.analizarComando("GROUPTICKET CREATE; TG_HOY; G01; 2027-04-15");

		GestorComandos.analizarComando("GROUPTICKET DELETE; TG_HOY");
		assertNotNull(gestor.buscarEntrada("TG_HOY"));

		GestorComandos.analizarComando("SYSTEM DATE; 2027-04-16");

		GestorComandos.analizarComando("GROUP DELETE; G01");
		assertNull(gestor.buscarGrupo("G01"));

		EntradaGrupo historica = assertInstanceOf(EntradaGrupo.class, gestor.buscarEntrada("TG_HOY"));
		assertNull(historica.getGrupo(), "La referencia al grupo eliminado debe quedar a null");
		assertEquals(1, historica.getEntradasIndividuales().size());
		assertEquals(40.00, historica.getPrecio(), 0.001);
	}

	@Test
	@DisplayName("F2-C04: USER DELETE bloqueado por entrada de grupo activa y retirada automática al borrar")
	void testUserDeleteConGruposYEntradasDeGrupo() {
		GestorComandos.analizarComando("GROUP CREATE; G01; Grupo Activo");
		GestorComandos.analizarComando("GROUP ADD; G01; u1@correo.com");
		GestorComandos.analizarComando("GROUP ADD; G01; u2@correo.com");

		GestorComandos.analizarComando("GROUP CREATE; G02; Grupo Sin Entradas");
		GestorComandos.analizarComando("GROUP ADD; G02; u1@correo.com");

		GestorComandos.analizarComando("GROUPTICKET CREATE; TG01; G01; 2027-04-15");

		GestorComandos.analizarComando("USER DELETE; u1@correo.com; Clave1!");
		assertTrue(Persistencia.USUARIOS.containsKey("00000001R"));

		GestorComandos.analizarComando("SYSTEM DATE; 2027-04-16");
		Usuario u1 = Persistencia.USUARIOS.get("00000001R");
		GestorComandos.analizarComando("USER DELETE; u1@correo.com; Clave1!");

		assertFalse(Persistencia.USUARIOS.containsKey("00000001R"));
		assertFalse(gestor.buscarGrupo("G01").contieneMiembro(u1),
				"Al borrar un usuario se le debe retirar de los grupos");
		assertFalse(gestor.buscarGrupo("G02").contieneMiembro(u1));
	}
}