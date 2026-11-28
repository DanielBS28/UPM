package upm.etsisi.poo.citim21_13;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
public class Atraccion {
    private final String identificador;
    private String nombre;
    private final int capacidadMaxima;
    // Relación unidireccional hacia los usuarios presentes en la atracción (clave: DNI)
    private final TreeMap<String, Usuario> ocupantes;
    public Atraccion(String identificador, String nombre, int capacidadMaxima) {
        this.identificador = identificador;
        this.nombre = nombre;
        this.capacidadMaxima = capacidadMaxima;
        this.ocupantes = new TreeMap<>();
    }
    public String getIdentificador() {
        return identificador;
    }
    public String getNombre() {
        return nombre;
    }
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
    public int getCapacidadMaxima() {
        return capacidadMaxima;
    }
    public TreeMap<String, Usuario> getOcupantes() {
        return ocupantes;
    }
    public int getNumeroOcupantes() {
        return ocupantes.size();
    }
    public int getPlazasDisponibles() {
        return capacidadMaxima - ocupantes.size();
    }
    public boolean hayCapacidad(int numeroPersonas) {
        return numeroPersonas > 0 && numeroPersonas <= getPlazasDisponibles();
    }
    public boolean contieneOcupante(Usuario usuario) {
        if (usuario == null) {
            return false;
        }
        return ocupantes.containsKey(usuario.getDni());
    }
    /**
     * Comprueba si alguno de los usuarios de la lista ya está dentro de la atracción.
     */
    public boolean contieneAlgunOcupante(List<Usuario> usuarios) {
        if (usuarios == null) {
            return false;
        }
        for (Usuario usuario : usuarios) {
            if (contieneOcupante(usuario)) {
                return true;
            }
        }
        return false;
    }
    /**
     * Registra el acceso atómico de uno o varios usuarios (individual o grupo).
     * Si falta capacidad o algún usuario ya se encuentra dentro, no accede ninguno.
     */
    public boolean entrarUsuarios(List<Usuario> usuarios) {
        if (usuarios == null || usuarios.isEmpty()) {
            return false;
        }
        if (!hayCapacidad(usuarios.size()) || contieneAlgunOcupante(usuarios)) {
            return false;
        }
        for (Usuario usuario : usuarios) {
            if (usuario == null) {
                return false;
            }
        }
        for (Usuario usuario : usuarios) {
            ocupantes.put(usuario.getDni(), usuario);
        }
        return true;
    }
    /**
     * Retira a un usuario de la atracción mediante su correo electrónico,
     * liberando su plaza correspondiente.
     */
    public boolean salirUsuario(String correo) {
        if (correo == null || correo.isEmpty()) {
            return false;
        }
        for (Usuario usuario : ocupantes.values()) {
            if (usuario.getEmail().equalsIgnoreCase(correo)) {
                ocupantes.remove(usuario.getDni());
                return true;
            }
        }
        return false;
    }
    /**
     * Devuelve los correos electrónicos de los usuarios presentes actualmente
     * en la atracción sin modificar su estado.
     */
    public List<String> getCorreosOcupantes() {
        List<String> correos = new ArrayList<>();
        for (Usuario usuario : ocupantes.values()) {
            correos.add(usuario.getEmail());
        }
        return Collections.unmodifiableList(correos);
    }
    /**
     * Construye el informe completo del estado actual de la atracción
     * a partir de sus propios atributos.
     */
    public String obtenerEstado() {
        StringBuilder sb = new StringBuilder();
        sb.append("--- ESTADO DE LA ATRACCIÓN ---\n");
        sb.append("Identificador: ").append(identificador).append("\n");
        sb.append("Nombre: ").append(nombre).append("\n");
        sb.append("Capacidad máxima: ").append(capacidadMaxima).append("\n");
        sb.append("Usuarios presentes: ").append(getNumeroOcupantes()).append("\n");
        sb.append("Plazas disponibles: ").append(getPlazasDisponibles()).append("\n");
        sb.append("Listado de usuarios presentes: ");
        List<String> correos = getCorreosOcupantes();
        if (correos.isEmpty()) {
            sb.append("Ninguno");
        } else {
            sb.append(String.join(", ", correos));
        }
        return sb.toString();
    }
}