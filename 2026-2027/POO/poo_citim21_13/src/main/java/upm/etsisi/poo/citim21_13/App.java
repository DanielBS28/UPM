package upm.etsisi.poo.citim21_13;

public class App {

	public static void main(String[] args) {

		boolean modoFly = false;
		String rutaFicheroComandos = null;

		if (args.length > 0 && args[0].equals("--fly")) {
			modoFly = true;
			if (args.length > 1) {
				rutaFicheroComandos = args[1];
			}
		} else if (args.length > 0) {
			rutaFicheroComandos = args[0];
		}

		GestorParque.getInstancia();
		Persistencia.inicializar(modoFly);

		try {
			LecturaComandos.iniciar(rutaFicheroComandos);
		} finally {
			Persistencia.limpiarDirectorioTemporal();
		}
	}
}