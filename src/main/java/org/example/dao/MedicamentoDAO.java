package org.example.dao;

import org.example.db.Conexion;
import org.example.modelo.Medicamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a datos de la tabla "medicamento".
 */
public class MedicamentoDAO {

    /** Devuelve todos los medicamentos ordenados alfabéticamente (A-Z) por nombre. */
    public List<Medicamento> listar() throws SQLException {
        String sql = "SELECT id, nombre, principio_activo, uso, forma, vencimiento "
                + "FROM medicamento ORDER BY LOWER(nombre)";
        List<Medicamento> lista = new ArrayList<>();

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(new Medicamento(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getString("principio_activo"),
                        rs.getString("uso"),
                        rs.getString("forma"),
                        rs.getDate("vencimiento").toLocalDate()
                ));
            }
        }
        return lista;
    }

    /**
     * Busca medicamentos cuyo nombre o principio activo contenga el texto dado.
     * La búsqueda no distingue mayúsculas/minúsculas y el resultado queda
     * ordenado alfabéticamente (A-Z) por nombre.
     *
     * @param texto parte del nombre o del principio activo a buscar.
     *              Si viene vacío o en blanco, se devuelve el listado completo.
     */
    public List<Medicamento> buscar(String texto) throws SQLException {
        if (texto == null || texto.isBlank()) {
            return listar();
        }

        String sql = "SELECT id, nombre, principio_activo, uso, forma, vencimiento "
                + "FROM medicamento "
                + "WHERE LOWER(nombre) LIKE LOWER(?) OR LOWER(principio_activo) LIKE LOWER(?) "
                + "ORDER BY LOWER(nombre)";
        List<Medicamento> lista = new ArrayList<>();
        String comodin = "%" + texto.trim() + "%";

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, comodin);
            ps.setString(2, comodin);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Medicamento(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("principio_activo"),
                            rs.getString("uso"),
                            rs.getString("forma"),
                            rs.getDate("vencimiento").toLocalDate()
                    ));
                }
            }
        }
        return lista;
    }

    /** Inserta un medicamento nuevo. */
    public void agregar(Medicamento m) throws SQLException {
        String sql = "INSERT INTO medicamento (nombre, principio_activo, uso, forma, vencimiento) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, m.getNombre());
            ps.setString(2, m.getPrincipioActivo());
            ps.setString(3, m.getUso());
            ps.setString(4, m.getForma());
            ps.setDate(5, java.sql.Date.valueOf(m.getVencimiento()));
            ps.executeUpdate(); // el id lo genera la base (SERIAL)
        }
    }

    /**
     * Indica si ya existe un medicamento con ese nombre
     * (sin importar mayúsculas/minúsculas ni espacios extra).
     */
    public boolean existeNombre(String nombre) throws SQLException {
        String sql = "SELECT COUNT(*) FROM medicamento WHERE LOWER(TRIM(nombre)) = LOWER(TRIM(?))";

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /** Actualiza un medicamento existente identificado por su id. */
    public void modificar(Medicamento m) throws SQLException {
        String sql = "UPDATE medicamento "
                + "SET nombre = ?, principio_activo = ?, uso = ?, forma = ?, vencimiento = ? "
                + "WHERE id = ?";

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, m.getNombre());
            ps.setString(2, m.getPrincipioActivo());
            ps.setString(3, m.getUso());
            ps.setString(4, m.getForma());
            ps.setDate(5, java.sql.Date.valueOf(m.getVencimiento()));
            ps.setInt(6, m.getId());

            int filasAfectadas = ps.executeUpdate();
            if (filasAfectadas == 0) {
                throw new SQLException("No existe un medicamento con id = " + m.getId());
            }
        }
    }

    /** Elimina el medicamento con el id indicado. */
    public void eliminar(int id) throws SQLException {
        String sql = "DELETE FROM medicamento WHERE id = ?";

        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            int filasAfectadas = ps.executeUpdate();
            if (filasAfectadas == 0) {
                throw new SQLException("No existe un medicamento con id = " + id);
            }
        }
    }
}
