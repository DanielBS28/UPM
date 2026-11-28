package upm.etsisi.poo.citim21_13;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Stream;

public class Persistencia {

	public static TreeMap<String, Usuario> USUARIOS = new TreeMap<>();

	private static final String NOMBRE_FICHERO_USUARIOS = "persistencia.txt";
	private static final String NOMBRE_FICHERO_GRUPOS = "grupos.txt";
	private static final String NOMBRE_FICHERO_ENTRADAS = "entradas.txt";
	private static final String NOMBRE_FICHERO_ATRACCIONES = "atracciones.txt";

	private static boolean modoTemporal = false;
	private static Path directorioBase = Paths.get(".");

	private static Path ficheroUsuarios = directorioBase.resolve(NOMBRE_FICHERO_USUARIOS);
	private static Path ficheroGrupos = directorioBase.resolve(NOMBRE_FICHERO_GRUPOS);
	private static Path ficheroEntradas = directorioBase.resolve(NOMBRE_FICHERO_ENTRADAS);
	private static Path ficheroAtracciones = directorioBase.resolve(NOMBRE_FICHERO_ATRACCIONES);

	/**
	 * Mantiene compatibilidad con la invocación sin argumentos (modo normal).
	 */
	public static void inicializar() {
		inicializar(false);
	}

	/**
	 * Configura las rutas de persistencia (permanente o temporal --fly),
	 * crea los ficheros necesarios y reconstruye el estado completo del parque.
	 */
	public static void inicializar(boolean modoFly) {
		modoTemporal = modoFly;
		USUARIOS.clear();
		GestorParque.getInstancia().getGrupos().clear();
		GestorParque.getInstancia().getEntradas().clear();
		GestorParque.getInstancia().getAtracciones().clear();

		if (modoFly) {
			directorioBase = crearDirectorioTemporal();
		} else {
			directorioBase = Paths.get(".");
		}

		ficheroUsuarios = directorioBase.resolve(NOMBRE_FICHERO_USUARIOS);
		ficheroGrupos = directorioBase.resolve(NOMBRE_FICHERO_GRUPOS);
		ficheroEntradas = directorioBase.resolve(NOMBRE_FICHERO_ENTRADAS);
		ficheroAtracciones = directorioBase.resolve(NOMBRE_FICHERO_ATRACCIONES);

		crearFicheroSiNoExiste(ficheroUsuarios);
		crearFicheroSiNoExiste(ficheroGrupos);
		crearFicheroSiNoExiste(ficheroEntradas);
		crearFicheroSiNoExiste(ficheroAtracciones);

		// El orden de carga respeta las dependencias entre entidades
		lecturaUsuarios();
		lecturaGrupos();
		lecturaEntradas();
		lecturaAtracciones();
	}

	private static Path crearDirectorioTemporal() {
		String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
		Path dir = Paths.get("tmp", timestamp);
		int sufijo = 1;

		//Esto es por seguridad, para evitar que haya dos directorios con el mismo nombre y así podemos
		// evitar colisiones.
		while (Files.exists(dir)) {
			dir = Paths.get("tmp", timestamp + "_" + sufijo);
			sufijo++;
		}

		try {
			Files.createDirectories(dir);
			System.out.println("Modo temporal (--fly) activo. Directorio temporal: " + dir);
		} catch (IOException e) {
			System.err.println("Error al crear el directorio temporal: " + e.getMessage());
		}
		return dir;
	}

	private static void crearFicheroSiNoExiste(Path fichero) {
		if (!Files.exists(fichero)) {
			try {
				Files.createFile(fichero);
			} catch (IOException e) {
				System.err.println("Error al crear el fichero " + fichero.getFileName() + ": " + e.getMessage());
			}
		}
	}

	/**
	 * Elimina el directorio temporal creado en modo --fly y todo su contenido.
	 */
	public static void limpiarDirectorioTemporal() {
		if (!modoTemporal || directorioBase == null) {
			return;
		}

		if (Files.exists(directorioBase)) {
			try (Stream<Path> rutas = Files.walk(directorioBase)) {
				rutas.sorted(Comparator.reverseOrder()).forEach(ruta -> {
					try {
						Files.deleteIfExists(ruta);
					} catch (IOException e) {
						System.err.println("Error al eliminar el elemento temporal " + ruta + ": " + e.getMessage());
					}
				});

				// Si la carpeta padre "tmp" queda vacía, también se retira
				Path padre = directorioBase.getParent();
				if (padre != null && Files.exists(padre)) {
					try {
						Files.deleteIfExists(padre);
					} catch (IOException ignored) {
					}
				}
			} catch (IOException e) {
				System.err.println("Error al limpiar el directorio temporal: " + e.getMessage());
			}
		}

		// Restaurar las rutas por defecto para no dejar referencias a un directorio eliminado
		modoTemporal = false;
		directorioBase = Paths.get(".");
		ficheroUsuarios = directorioBase.resolve(NOMBRE_FICHERO_USUARIOS);
		ficheroGrupos = directorioBase.resolve(NOMBRE_FICHERO_GRUPOS);
		ficheroEntradas = directorioBase.resolve(NOMBRE_FICHERO_ENTRADAS);
		ficheroAtracciones = directorioBase.resolve(NOMBRE_FICHERO_ATRACCIONES);
	}


	private static void lecturaUsuarios() {
		try (BufferedReader bf = Files.newBufferedReader(ficheroUsuarios)) {
			String linea;
			while ((linea = bf.readLine()) != null) {
				if (linea.trim().isEmpty()) {
					continue;
				}
				String[] campos = linea.split(";", -1);
				if (campos.length < 7) {
					continue;
				}
				for (int i = 0; i < campos.length; i++) {
					campos[i] = campos[i].trim();
				}

				USUARIOS.put(campos[2], new Usuario(
						campos[0], // Nombre
						campos[1], // Apellidos
						campos[2], // DNI
						campos[3], // Email
						campos[4], // Contraseña
						campos[5], // Teléfono
						campos[6]  // Tarjeta
				));
			}
		} catch (IOException e) {
			System.err.println("Error al leer los usuarios: " + e.getMessage());
		}
	}

	private static void lecturaGrupos() {
		GestorParque gestor = GestorParque.getInstancia();

		try (BufferedReader bf = Files.newBufferedReader(ficheroGrupos)) {
			String linea;
			while ((linea = bf.readLine()) != null) {
				if (linea.trim().isEmpty()) {
					continue;
				}
				String[] campos = linea.split(";", -1);
				if (campos.length < 3) {
					continue;
				}

				String idGrupo = campos[0].trim();
				String nombre = campos[1].trim();
				String listaDnis = campos[2].trim();

				Grupo grupo = new Grupo(idGrupo, nombre);

				if (!listaDnis.isEmpty()) {
					String[] dnis = listaDnis.split(",");
					for (String dni : dnis) {
						Usuario usuario = USUARIOS.get(dni.trim());
						if (usuario != null) {
							grupo.agregarMiembro(usuario);
						}
					}
				}

				gestor.registrarGrupo(grupo);
			}
		} catch (IOException e) {
			System.err.println("Error al leer los grupos: " + e.getMessage());
		}
	}

	private static void lecturaEntradas() {
		GestorParque gestor = GestorParque.getInstancia();

		try (BufferedReader bf = Files.newBufferedReader(ficheroEntradas)) {
			String linea;
			while ((linea = bf.readLine()) != null) {
				if (linea.trim().isEmpty()) {
					continue;
				}
				String[] campos = linea.split(";", -1);
				if (campos.length < 6) {
					continue;
				}

				String tipo = campos[0].trim();
				String id = campos[1].trim();
				LocalDate fecha = LocalDate.parse(campos[2].trim());
				double precioBase = Double.parseDouble(campos[3].trim());

				if (tipo.equals("INDIVIDUAL")) {
					double descuento = Double.parseDouble(campos[4].trim());
					String dniUsuario = campos[5].trim();
					Usuario usuario = USUARIOS.get(dniUsuario);

					EntradaIndividual entrada = new EntradaIndividual(
							id, fecha, precioBase, usuario, dniUsuario, descuento, false
					);
					gestor.registrarEntrada(entrada);

				} else if (tipo.equals("GRUPO") && campos.length >= 7) {
					String idGrupo = campos[4].trim();
					double descuento = Double.parseDouble(campos[5].trim());
					String listaDnis = campos[6].trim();

					Grupo grupo = idGrupo.isEmpty() ? null : gestor.buscarGrupo(idGrupo);
					List<EntradaIndividual> hijas = new ArrayList<>();

					if (!listaDnis.isEmpty()) {
						String[] dnis = listaDnis.split(",");
						for (String dniRaw : dnis) {
							String dni = dniRaw.trim();
							if (!dni.isEmpty()) {
								Usuario usuario = USUARIOS.get(dni);
								String idDerivado = id + ":" + dni;
								hijas.add(new EntradaIndividual(
										idDerivado, fecha, precioBase, usuario, dni, descuento, true
								));
							}
						}
					}

					EntradaGrupo entradaGrupo = new EntradaGrupo(id, fecha, precioBase, grupo, hijas);
					gestor.registrarEntrada(entradaGrupo);
				}
			}
		} catch (IOException | RuntimeException e) {
			System.err.println("Error al leer las entradas: " + e.getMessage());
		}
	}

	private static void lecturaAtracciones() {
		GestorParque gestor = GestorParque.getInstancia();

		try (BufferedReader bf = Files.newBufferedReader(ficheroAtracciones)) {
			String linea;
			while ((linea = bf.readLine()) != null) {
				if (linea.trim().isEmpty()) {
					continue;
				}
				String[] campos = linea.split(";", -1);
				if (campos.length < 3) {
					continue;
				}

				String id = campos[0].trim();
				String nombre = campos[1].trim();
				int capacidad = Integer.parseInt(campos[2].trim());

				// Al iniciar una nueva ejecución, todas las atracciones comienzan vacías
				gestor.registrarAtraccion(new Atraccion(id, nombre, capacidad));
			}
		} catch (IOException | NumberFormatException e) {
			System.err.println("Error al leer las atracciones: " + e.getMessage());
		}
	}



	public static void escribirPersistencia() {
		StringBuilder sb = new StringBuilder();
		for (Usuario u : USUARIOS.values()) {
			sb.append(u.getNombre()).append(";")
					.append(u.getApellidos()).append(";")
					.append(u.getDni()).append(";")
					.append(u.getEmail()).append(";")
					.append(u.getContrasena()).append(";")
					.append(u.getTelefono()).append(";")
					.append(u.getNumeroTarjeta()).append("\n");
		}
		escribirContenido(ficheroUsuarios, sb.toString());
	}

	public static void guardarGrupos() {
		StringBuilder sb = new StringBuilder();
		for (Grupo g : GestorParque.getInstancia().getGrupos().values()) {
			sb.append(g.getIdentificador()).append(";")
					.append(g.getNombre()).append(";");

			boolean primero = true;
			for (String dni : g.getMiembros().keySet()) {
				if (!primero) {
					sb.append(",");
				}
				sb.append(dni);
				primero = false;
			}
			sb.append("\n");
		}
		escribirContenido(ficheroGrupos, sb.toString());
	}

	public static void guardarEntradas() {
		StringBuilder sb = new StringBuilder();
		for (Entrada e : GestorParque.getInstancia().getEntradas().values()) {
			// Las entradas hijas se persisten dentro de su EntradaGrupo
			if (!e.esParteDeGrupo()) {
				sb.append(e.aLineaPersistencia()).append("\n");
			}
		}
		escribirContenido(ficheroEntradas, sb.toString());
	}

	public static void guardarAtracciones() {
		StringBuilder sb = new StringBuilder();
		for (Atraccion a : GestorParque.getInstancia().getAtracciones().values()) {
			sb.append(a.getIdentificador()).append(";")
					.append(a.getNombre()).append(";")
					.append(a.getCapacidadMaxima()).append("\n");
		}
		escribirContenido(ficheroAtracciones, sb.toString());
	}

	private static void escribirContenido(Path fichero, String contenido) {
		try {
			Files.writeString(fichero, contenido);
		} catch (IOException e) {
			System.err.println("Error al escribir en " + fichero.getFileName() + ": " + e.getMessage());
		}
	}


	public static void listarUsuariosTreeMap() {
		if (USUARIOS.isEmpty()) {
			System.out.println("No hay usuarios.");
			return;
		}
		System.out.println("Usuarios registrados: (Esto es el TreeMap)");
		for (Usuario u : USUARIOS.values()) {
			System.out.println(u.getNombre() + ";" + u.getApellidos() + ";" + u.getDni() + ";" + u.getEmail() + ";"
					+ u.getContrasena() + ";" + u.getTelefono() + ";" + u.getNumeroTarjeta());
		}
		System.out.println("-------------------------------------------------");
	}

	public static void listarUsuariosFichero() {
		System.out.println("Usuarios registrados: (Esto es el FICHERO físico)");
		try (BufferedReader bf = Files.newBufferedReader(ficheroUsuarios)) {
			String linea;
			boolean hayContenido = false;
			while ((linea = bf.readLine()) != null) {
				if (!linea.trim().isEmpty()) {
					System.out.println(linea);
					hayContenido = true;
				}
			}
			if (!hayContenido) {
				System.out.println("El fichero de persistencia está vacío.");
			}
			System.out.println("-------------------------------------------------");
		} catch (IOException e) {
			System.err.println("Error al leer el fichero: " + e.getMessage());
		}
	}

	public static void altaUsuarios(Usuario u) {
		USUARIOS.put(u.getDni(), u);
		escribirPersistencia();
	}

	public static void bajaUsuarios(Usuario u) {
		USUARIOS.remove(u.getDni());
		escribirPersistencia();
	}

	public static void modificarUsuario() {
		escribirPersistencia();
	}
}