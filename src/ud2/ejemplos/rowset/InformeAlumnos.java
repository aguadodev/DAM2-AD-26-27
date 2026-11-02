package ud2.ejemplos.rowset;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;

import ud2.appalumnado.JdbcUtilProp;

public class InformeAlumnos {

    public static CachedRowSet obtenerAlumnosConCurso() throws SQLException {
        String sql = """
                SELECT a.id, a.nombre, a.apellidos, a.nota_media, c.nombre AS curso
                FROM alumnos a
                JOIN cursos c ON c.id = a.curso_id
                ORDER BY c.id, a.apellidos
                """;

        CachedRowSet rowSet = RowSetProvider.newFactory().createCachedRowSet();

        // Se rellena el RowSet la conexión está abierta
        try (Connection conn = JdbcUtilProp.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            rowSet.populate(rs);
        } catch (IOException e) {
            e.printStackTrace();
        }
        // Con la conexión ya cerrada se devuelve el RowSet
        return rowSet;
    }

    public static void imprimirInforme(CachedRowSet rs) throws SQLException {
        rs.beforeFirst();
        while (rs.next()) {
            System.out.printf("%-4d %-12s %-25s %-6.2f %s%n",
                    rs.getInt("id"),
                    rs.getString("nombre"),
                    rs.getString("apellidos"),
                    rs.getDouble("nota_media"),
                    rs.getString("curso"));
        }
    }

    public static void main(String[] args) {
        try (CachedRowSet rs = obtenerAlumnosConCurso();) {
            // IMprime el informe con los datos del RowSet y con la conexión a la BD ya cerrada
            imprimirInforme(rs);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}