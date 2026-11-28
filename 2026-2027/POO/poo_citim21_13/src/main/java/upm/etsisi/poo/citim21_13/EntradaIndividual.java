package upm.etsisi.poo.citim21_13;

import java.time.LocalDate;
import java.util.List;

public class EntradaIndividual extends Entrada {

	private final Usuario usuario;
	private final String dniUsuario;
	private final double descuento;
	private final boolean parteDeGrupo;

	public EntradaIndividual(String identificador, LocalDate fecha, double precioBase, Usuario usuario) {
		this(identificador, fecha, precioBase, usuario, 0.0, false);
	}

	public EntradaIndividual(String identificador, LocalDate fecha, double precioBase, Usuario usuario,
			double descuento, boolean parteDeGrupo) {
		this(identificador, fecha, precioBase, usuario,
				(usuario != null ? usuario.getDni() : ""), descuento, parteDeGrupo);
	}

	/**
	 * Constructor de reconstrucción desde persistencia (permite usuario == null
	 * en entradas históricas cuyo titular ya fue dado de baja).
	 */
	public EntradaIndividual(String identificador, LocalDate fecha, double precioBase, Usuario usuario,
			String dniUsuario, double descuento, boolean parteDeGrupo) {
		super(identificador, fecha, precioBase);
		this.usuario = usuario;
		this.dniUsuario = dniUsuario;
		this.descuento = descuento;
		this.parteDeGrupo = parteDeGrupo;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public String getDniUsuario() {
		return dniUsuario;
	}

	public double getDescuento() {
		return descuento;
	}

	@Override
	public boolean esEntradaIndividual() {
		return true;
	}

	@Override
	public boolean esParteDeGrupo() {
		return parteDeGrupo;
	}

	@Override
	public double getPrecio() {
		return calcularPrecioConDescuento(descuento);
	}

	@Override
	public List<Usuario> getUsuarios() {
		if (usuario == null) {
			return List.of();
		}
		return List.of(usuario);
	}

	@Override
	public boolean contieneUsuario(Usuario usuarioBuscado) {
		if (this.dniUsuario == null || this.dniUsuario.isEmpty() || usuarioBuscado == null) {
			return false;
		}
		return this.dniUsuario.equalsIgnoreCase(usuarioBuscado.getDni());
	}

	@Override
	public String aLineaPersistencia() {
		return "INDIVIDUAL;" + getIdentificador() + ";" + getFecha() + ";" + getPrecioBase() + ";"
				+ descuento + ";" + dniUsuario;
	}
}