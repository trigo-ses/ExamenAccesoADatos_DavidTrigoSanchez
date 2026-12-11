package com.davidtrigosanchez.service;

import com.davidtrigosanchez.dto.MascotaRecord;
import com.davidtrigosanchez.dto.VisitaRecord;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class JdbcService {

    private static final String URL = "jdbc:mysql://localhost:32770/veterinaria?useSSL=false&serverTimezone=UTC";
    private static final String USER = "user";
    private static final String PASSWORD = "pwd";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // H3: Importar mascotas sin duplicar (mismo nombre y mismo dueño)
    public int importarMascotas(List<MascotaRecord> mascotas) throws SQLException {
        if (mascotas == null || mascotas.isEmpty()) {
            return 0;
        }

        String sqlCheck = "SELECT id FROM mascota WHERE nombre = ? AND nombre_dueno = ?";
        String sqlInsertMascota = "INSERT INTO mascota (nombre, especie, fecha_nacimiento, nombre_dueno, telefono_dueno, ultima_visita) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlInsertVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";

        int insertadas = 0;

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck);
                 PreparedStatement psMascota = conn.prepareStatement(sqlInsertMascota, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psVisita = conn.prepareStatement(sqlInsertVisita)) {

                for (MascotaRecord m : mascotas) {
                    psCheck.setString(1, m.nombre());
                    psCheck.setString(2, m.nombreDueno());

                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next()) {
                            continue;
                        }
                    }

                    LocalDate ultimaVisita = m.ultimaVisita();
                    if (ultimaVisita == null && m.visitas() != null && !m.visitas().isEmpty()) {
                        ultimaVisita = m.visitas().stream()
                                .map(VisitaRecord::fecha)
                                .filter(f -> f != null)
                                .max(Comparator.naturalOrder())
                                .orElse(null);
                    }

                    psMascota.setString(1, m.nombre());
                    psMascota.setString(2, m.especie());
                    psMascota.setDate(3, m.fechaNacimiento() != null ? Date.valueOf(m.fechaNacimiento()) : null);
                    psMascota.setString(4, m.nombreDueno());
                    psMascota.setString(5, m.telefonoDueno());
                    psMascota.setDate(6, ultimaVisita != null ? Date.valueOf(ultimaVisita) : null);
                    psMascota.executeUpdate();

                    int mascotaId;
                    try (ResultSet keys = psMascota.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se pudo obtener el ID generado para la mascota: " + m.nombre());
                        }
                        mascotaId = keys.getInt(1);
                    }

                    if (m.visitas() != null) {
                        for (VisitaRecord v : m.visitas()) {
                            psVisita.setDate(1, v.fecha() != null ? Date.valueOf(v.fecha()) : null);
                            psVisita.setString(2, v.motivo());
                            psVisita.setBigDecimal(3, v.importe());
                            psVisita.setInt(4, mascotaId);
                            psVisita.executeUpdate();
                        }
                    }
                    insertadas++;
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        return insertadas;
    }

    // H4: Registrar visita y actualizar ultima_visita de forma atómica
    public void registrarVisita(int mascotaId, LocalDate fecha, String motivo, BigDecimal importe) throws SQLException {
        String sqlInsertVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";
        String sqlUpdateMascota = "UPDATE mascota SET ultima_visita = ? WHERE id = ? AND (ultima_visita IS NULL OR ultima_visita < ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement psVisita = conn.prepareStatement(sqlInsertVisita);
                 PreparedStatement psUpdate = conn.prepareStatement(sqlUpdateMascota)) {

                Date sqlFecha = fecha != null ? Date.valueOf(fecha) : null;

                psVisita.setDate(1, sqlFecha);
                psVisita.setString(2, motivo);
                psVisita.setBigDecimal(3, importe);
                psVisita.setInt(4, mascotaId);
                psVisita.executeUpdate();

                psUpdate.setDate(1, sqlFecha);
                psUpdate.setInt(2, mascotaId);
                psUpdate.setDate(3, sqlFecha);
                psUpdate.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // H5: Facturación total por mascota
    public BigDecimal facturacionPorMascota(int mascotaId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(importe), 0) AS total FROM visita WHERE mascota_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, mascotaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    return total != null ? total : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }
}