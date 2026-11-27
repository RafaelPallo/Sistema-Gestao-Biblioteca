package br.com.biblioteca.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Pequenas utilidades compartilhadas pelos DAOs. */
final class SqlUtil {
    private SqlUtil() {
    }

    static boolean isViolacaoUnica(SQLException e) {
        String msg = e.getMessage();
        return msg != null && msg.contains("UNIQUE");
    }

    /** Executa um SELECT COUNT(*) (ou qualquer consulta que devolva um inteiro na 1ª coluna). */
    static int contar(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    static void desfazer(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignorada) {
            // a conexão é fechada em seguida e o SQLite descarta a transação
        }
    }
}
