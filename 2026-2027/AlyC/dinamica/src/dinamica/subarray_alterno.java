package dinamica;

public class subarray_alterno {
	
	public static int maxSumaAlterna(int[] v) {
	
	    int maxEnd = v[0];
	    int maxTotal = v[0];
	    // Si v[0] es impar (!esPar), el siguiente debe ser par (true)
	    boolean buscarPar = !esPar(v[0]);

	    for (int i = 1; i < v.length; i++) {
	        if (buscarPar) {
	            if (esPar(v[i])) {
	                // Cumple alternancia: decide entre empezar de nuevo en v[i] o continuar la racha
	                maxEnd = Math.max(v[i], maxEnd + v[i]);
	                buscarPar = false;
	            } else {
	                // Rompe alternancia (impar tras impar): reinicia el subarray en v[i]
	                maxEnd = v[i];
	                buscarPar = true;
	            }
	        } else {
	            if (!esPar(v[i])) {
	                // Cumple alternancia: decide entre empezar de nuevo en v[i] o continuar la racha
	                maxEnd = Math.max(v[i], maxEnd + v[i]);
	                buscarPar = true;
	            } else {
	                // Rompe alternancia (par tras par): reinicia el subarray en v[i]
	                maxEnd = v[i];
	                buscarPar = false;
	            }
	        }

	        // Actualiza el máximo global en cada iteración, tanto si continúa la racha como si reinicia
	        maxTotal = Math.max(maxTotal, maxEnd);
	    }

	    return maxTotal;
	}

	private static boolean esPar(int n) {
	    return Math.abs(n % 2) == 0;
	}

}
