package cl.duoc.amigosecreto.dao;

import cl.duoc.amigosecreto.conexion.ConexionBD;
import cl.duoc.amigosecreto.model.Adulto;
import cl.duoc.amigosecreto.model.Nino;
import cl.duoc.amigosecreto.model.Participante;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación de ParticipanteDAO sobre la base de datos (JDBC).
 * SOLUCIÓN DE REFERENCIA — uso docente.
 */
public class ParticipanteDAOJdbc implements ParticipanteDAO {

    private static final int TIPO_ADULTO = 1;
    private static final int TIPO_NINO = 2;

    private static final String SQL_LISTAR =
            "SELECT id, id_tipo, nombre, edad, sugerencia_regalo, trabajador_activo, "
            + "nombre_tutor, id_amigo_secreto FROM participante ORDER BY id";

    private static final String SQL_INSERTAR =
            "INSERT INTO participante (id_tipo, nombre, edad, sugerencia_regalo, trabajador_activo, "
            + "nombre_tutor, id_amigo_secreto) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
            "UPDATE participante SET id_tipo = ?, nombre = ?, edad = ?, sugerencia_regalo = ?, "
            + "trabajador_activo = ?, nombre_tutor = ?, id_amigo_secreto = ? WHERE id = ?";

    private static final String SQL_ELIMINAR = "DELETE FROM participante WHERE id = ?";

    @Override
    public List<Participante> obtenerTodos() throws PersistenciaException {
        List<Participante> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible obtener los participantes.", e);
        }
    }

    @Override
    public void insertar(Participante participante) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            asignarParametros(ps, participante);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar el participante.", e);
        }
    }

    @Override
    public void actualizar(Participante participante) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignarParametros(ps, participante);
            ps.setInt(8, participante.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar el participante.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar el participante.", e);
        }
    }

    // ---------------------------------------------------------------- apoyo

    /** Asigna los parámetros 1 a 7, comunes a INSERT y UPDATE. */
    private void asignarParametros(PreparedStatement ps, Participante p) throws SQLException {
        ps.setString(2, p.getNombre());
        ps.setInt(3, p.getEdad());
        if (p.getSugerenciaRegalo().isEmpty()) {
            ps.setNull(4, Types.VARCHAR);
        } else {
            ps.setString(4, p.getSugerenciaRegalo());
        }
        if (p instanceof Adulto a) {
            ps.setInt(1, TIPO_ADULTO);
            ps.setBoolean(5, a.isTrabajadorActivo());
            ps.setNull(6, Types.VARCHAR);
        } else if (p instanceof Nino n) {
            ps.setInt(1, TIPO_NINO);
            ps.setNull(5, Types.BOOLEAN);
            ps.setString(6, n.getNombreTutor());
        } else {
            throw new SQLException("Tipo de participante no soportado: " + p.getTipo());
        }
        if (p.tieneAmigoSecreto()) {
            ps.setInt(7, p.getIdAmigoSecreto());
        } else {
            ps.setNull(7, Types.INTEGER);
        }
    }

    /** Reconstruye la fila actual del ResultSet como Adulto o Nino. */
    private Participante mapear(ResultSet rs) throws SQLException {
        int idTipo = rs.getInt("id_tipo");
        String nombre = rs.getString("nombre");
        int edad = rs.getInt("edad");
        String sugerencia = rs.getString("sugerencia_regalo");   // null -> "" en el modelo

        Participante participante;
        if (idTipo == TIPO_ADULTO) {
            participante = new Adulto(nombre, edad, sugerencia, rs.getBoolean("trabajador_activo"));
        } else if (idTipo == TIPO_NINO) {
            participante = new Nino(nombre, edad, sugerencia, rs.getString("nombre_tutor"));
        } else {
            throw new SQLException("Tipo de participante desconocido: " + idTipo);
        }
        participante.setId(rs.getInt("id"));
        participante.setIdAmigoSecreto(rs.getInt("id_amigo_secreto"));   // NULL -> 0
        return participante;
    }
}
