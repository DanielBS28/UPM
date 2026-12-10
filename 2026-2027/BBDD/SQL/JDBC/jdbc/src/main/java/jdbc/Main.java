package jdbc;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

public class Main {

	// Recuerda tener estos imports arriba de tu clase:
	// import java.sql.*;

	public static void main(String[] args) throws InstantiationException, IllegalAccessException, ClassNotFoundException {
			
		// 1. Carga el driver de MySQL en memoria
		Class.forName("com.mysql.cj.jdbc.Driver").newInstance();
		
		// 2. Datos de conexión a tu servidor local
		String server = "localhost";
		int port = 3306;
		String dbname = "formula1";
		String user = "root";
		String pass = "cfgscfgs";
		
		try {
			// 3. Abre la conexión con la base de datos 'formula1'
			Connection conn = DriverManager.getConnection("jdbc:mysql://"+server+":"+port+"/"+dbname, user, pass);
			
			// --- TU CÓDIGO ANTERIOR (CONSULTA SELECT) ---
			
			// Statement st = conn.createStatement();
			// ResultSet rs = st.executeQuery("Select forename, surname FROM drivers");
			// ResultSet rs = st.executeQuery("Select forename, surname FROM drivers where nationality = 'Spanish'");
			
			// Prepara una consulta parametrizada (el '?' evita inyección SQL)
			String sql = "SELECT forename, surname FROM drivers WHERE nationality = ?";
			PreparedStatement pst = conn.prepareStatement(sql);
			
			// Sustituye el primer '?' por la palabra "Spanish"
			pst.setString(1, "Spanish");

			// Ejecuta la consulta y guarda la tabla de resultados en 'rs'
			ResultSet rs = pst.executeQuery();
			
			// Recorre fila a fila los resultados obtenidos
			while(rs.next()) {
				String forename = rs.getString("forename");
				String surname = rs.getString("surname");
				
				System.out.println(forename + " " + surname);
			}
			
			// Cierra los recursos de esta primera consulta
			rs.close();
			// st.close();
			pst.close();
			
			
			// --- NUEVO CÓDIGO: LLAMADA AL PROCEDIMIENTO ALMACENADO ---
			
			
			/* 
			 * Script SQL original en MySQL al que equivale este bloque:
			 * 
			 * DELIMITER //
			 * CREATE procedure sp (IN a varchar(10), OUT b varchar(10))
			 * BEGIN 
			 *     SET b = a;
			 * END //
			 * DELIMITER ;
			 * 
			 * CALL sp('abc', @v);
			 * SELECT @v;
			 */
			
			
			// Usamos CallableStatement (en lugar de PreparedStatement) para llamar a procedimientos
			// El primer '?' es el parámetro IN (a) y el segundo '?' es el parámetro OUT (b)
			String sqlProc = "{CALL sp(?, ?)}";
			CallableStatement cst = conn.prepareCall(sqlProc);
			
			// Asignamos el valor de entrada al primer '?' (equivale a pasar 'abc')
			cst.setString(1, "abc");
			
			// Registramos el segundo '?' como parámetro de salida de tipo VARCHAR (equivale a @v)
			cst.registerOutParameter(2, Types.VARCHAR);
			
			// Ejecutamos el procedimiento en MySQL
			cst.execute();
			
			// Leemos lo que el procedimiento ha guardado en el parámetro 2 (equivale a SELECT @v)
			String valorSalida = cst.getString(2);
			System.out.println("Valor devuelto por sp: " + valorSalida);
			
			// Cerramos el CallableStatement y finalmente la conexión completa
			cst.close();
			conn.close();
			
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}


}
