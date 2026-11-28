package upm.etsisi.poo.citim21_13;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.Scanner;

public class LecturaComandos {

	static boolean ejecutandoPorFichero = false;
	static Scanner teclado = new Scanner(System.in);
	static File ficheroTerminal = null;
	static BufferedReader lectorBuffer = null;

	public static void iniciar(String rutaFichero) {

		if (rutaFichero == null) {
			ejecutandoPorFichero = false;
		} else {
			ejecutandoPorFichero = true;
			ficheroTerminal = new File(rutaFichero);
			try {
				lectorBuffer = new BufferedReader(new FileReader(ficheroTerminal));
			} catch (FileNotFoundException e) {
				System.out.println("Error: no se ha encontrado el fichero " + rutaFichero);
				finalizarPrograma();
				return;
			}
		}

		System.out.println("""
				╔══════════════════════════════════════════════════════╗
				║         Parque de atracciones - CITIM21_13           ║
				╚══════════════════════════════════════════════════════╝
				""");
		String comandoActual = "";

		try {
			while ((comandoActual = obtenerSiguienteComando()) != null
					&& !comandoActual.trim().equalsIgnoreCase("exit")) {
				GestorComandos.analizarComando(comandoActual);
			}
		} catch (IOException e) {
			System.err.println("Error de lectura: " + e.getMessage());
		} finally {
			if (lectorBuffer != null) {
				try {
					lectorBuffer.close();
				} catch (IOException e) {
					System.err.println("Error al cerrar el fichero de comandos: " + e.getMessage());
				}
				lectorBuffer = null;
			}
		}

		finalizarPrograma();
	}

	public static void finalizarPrograma() {
		try {
			System.out.println("Saliendo de la aplicación...");
			Thread.sleep(2000);
			System.out.println("Se cerró la aplicación con éxito");
		} catch (InterruptedException e) {
			System.out.println("Hubo un error en la pausa");
		}
	}

	private static String obtenerSiguienteComando() throws IOException {
		if (ejecutandoPorFichero) {
			return lectorBuffer.readLine();
		} else {
			if (!teclado.hasNextLine()) {
				return null;
			}
			return teclado.nextLine();
		}
	}
}