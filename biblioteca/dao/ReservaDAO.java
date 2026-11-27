package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Pessoa;
import br.com.biblioteca.model.Reserva;
import br.com.biblioteca.model.StatusReserva;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fila de reservas por obra. Fluxo: ATIVA (na fila) -> PRONTA (cópia separada para o leitor)
 * -> ATENDIDA (quando o empréstimo é feito) ou CANCELADA.
 */
public class ReservaDAO {
    private final PessoaDAO pessoaDAO = new PessoaDAO();
    private final ObraDAO obraDAO = new ObraDAO();

    public Reserva criarReserva(Leitor leitor, Obra obra) throws PersistenciaException, RegraNegocioException {
        if (leitor == null || !leitor.isAtivo()) {
            throw new RegraNegocioException("Selecione um leitor ativo para reservar.");
        }
        if (obra == null || obra.getId() == null) {
            throw new RegraNegocioException("Selecione uma obra válida para reservar.");
        }

        LocalDate hoje = LocalDate.now();
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                if (SqlUtil.contar(conn, "SELECT COUNT(*) FROM copias WHERE obra_id = ? AND status <> 'DANIFICADA';",
                        obra.getId()) == 0) {
                    throw new RegraNegocioException("Esta obra não tem cópias em circulação para reservar.");
                }
                if (SqlUtil.contar(conn, "SELECT COUNT(*) FROM copias WHERE obra_id = ? AND status = 'DISPONIVEL';",
                        obra.getId()) > 0) {
                    throw new RegraNegocioException("Há cópia disponível desta obra. Faça o empréstimo direto.");
                }
                if (SqlUtil.contar(conn, "SELECT COUNT(*) FROM reservas WHERE leitor_id = ? AND obra_id = ? "
                        + "AND status IN ('ATIVA','PRONTA');", leitor.getId(), obra.getId()) > 0) {
                    throw new RegraNegocioException("Este leitor já tem uma reserva em aberto para esta obra.");
                }
                if (SqlUtil.contar(conn, "SELECT COUNT(*) FROM emprestimos e JOIN copias c ON c.id = e.copia_id "
                        + "WHERE e.leitor_id = ? AND c.obra_id = ? AND e.data_devolucao IS NULL;",
                        leitor.getId(), obra.getId()) > 0) {
                    throw new RegraNegocioException("Este leitor já está com uma cópia desta obra.");
                }

                Reserva r = new Reserva();
                String sql = "INSERT INTO reservas (leitor_id, obra_id, data_reserva, status) VALUES (?, ?, ?, 'ATIVA');";
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, leitor.getId());
                    ps.setInt(2, obra.getId());
                    ps.setString(3, hoje.toString());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            r.setId(keys.getInt(1));
                        }
                    }
                }
                conn.commit();
                r.setLeitor(leitor);
                r.setObra(obra);
                r.setDataReserva(hoje);
                r.setStatus(StatusReserva.ATIVA);
                return r;
            } catch (SQLException | RegraNegocioException e) {
                SqlUtil.desfazer(conn);
                if (e instanceof RegraNegocioException regra) {
                    throw regra;
                }
                throw new PersistenciaException("Erro ao criar reserva.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar reserva.", e);
        }
    }

    /** Cancela uma reserva em aberto. Se havia cópia separada, ela é liberada (ou passa ao próximo da fila). */
    public void cancelar(int reservaId) throws PersistenciaException, RegraNegocioException {
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                StatusReserva status;
                Integer copiaId = null;
                int obraId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT status, copia_id, obra_id FROM reservas WHERE id = ?;")) {
                    ps.setInt(1, reservaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new RegraNegocioException("Reserva não encontrada.");
                        }
                        status = StatusReserva.valueOf(rs.getString("status"));
                        int c = rs.getInt("copia_id");
                        copiaId = rs.wasNull() ? null : c;
                        obraId = rs.getInt("obra_id");
                    }
                }
                if (!status.isAberta()) {
                    throw new RegraNegocioException("Só é possível cancelar reservas em aberto.");
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE reservas SET status = 'CANCELADA' WHERE id = ?;")) {
                    ps.setInt(1, reservaId);
                    ps.executeUpdate();
                }
                if (status == StatusReserva.PRONTA && copiaId != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE copias SET status = 'DISPONIVEL' WHERE id = ? AND status = 'RESERVADA';")) {
                        ps.setInt(1, copiaId);
                        if (ps.executeUpdate() == 1) {
                            atribuirCopiaALaFila(conn, copiaId, obraId);
                        }
                    }
                }
                conn.commit();
            } catch (SQLException | RegraNegocioException e) {
                SqlUtil.desfazer(conn);
                if (e instanceof RegraNegocioException regra) {
                    throw regra;
                }
                throw new PersistenciaException("Erro ao cancelar reserva.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao cancelar reserva.", e);
        }
    }

    /**
     * Chamado quando uma cópia acabou de ficar livre (devolvida, cópia nova, volta de Danificada) e já
     * está DISPONIVEL no banco, dentro da transação de quem chama. Se há fila para a obra, separa a
     * cópia para o primeiro da fila: a reserva vira PRONTA e a cópia vira RESERVADA.
     *
     * @return true se a cópia foi para alguém da fila
     */
    static boolean atribuirCopiaALaFila(Connection conn, int copiaId, int obraId) throws SQLException {
        int reservaId;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM reservas WHERE obra_id = ? AND status = 'ATIVA' ORDER BY data_reserva, id LIMIT 1;")) {
            ps.setInt(1, obraId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                reservaId = rs.getInt(1);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE reservas SET status = 'PRONTA', copia_id = ? WHERE id = ?;")) {
            ps.setInt(1, copiaId);
            ps.setInt(2, reservaId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE copias SET status = 'RESERVADA' WHERE id = ? AND status = 'DISPONIVEL';")) {
            ps.setInt(1, copiaId);
            ps.executeUpdate();
        }
        return true;
    }

    public List<Reserva> listarTodas() throws PersistenciaException {
        Map<Integer, Leitor> leitores = new HashMap<>();
        for (Pessoa p : pessoaDAO.listarTodos()) {
            if (p instanceof Leitor l) {
                leitores.put(l.getId(), l);
            }
        }
        Map<Integer, Obra> obras = new HashMap<>();
        Map<Integer, Copia> copias = new HashMap<>();
        for (Obra o : obraDAO.listarTodos()) {
            obras.put(o.getId(), o);
            for (Copia c : o.getCopias()) {
                copias.put(c.getId(), c);
            }
        }

        // Posição na fila: por obra, na ordem em que reservaram.
        Map<Integer, Integer> contadorFila = new HashMap<>();
        Map<Integer, Integer> posicao = new HashMap<>();
        String sqlFila = "SELECT id, obra_id FROM reservas WHERE status = 'ATIVA' ORDER BY data_reserva, id;";
        String sql = "SELECT * FROM reservas ORDER BY id DESC;";
        List<Reserva> lista = new ArrayList<>();
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlFila); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int n = contadorFila.merge(rs.getInt("obra_id"), 1, Integer::sum);
                    posicao.put(rs.getInt("id"), n);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Reserva r = new Reserva();
                    r.setId(rs.getInt("id"));
                    r.setLeitor(leitores.get(rs.getInt("leitor_id")));
                    r.setObra(obras.get(rs.getInt("obra_id")));
                    int copiaId = rs.getInt("copia_id");
                    if (!rs.wasNull()) {
                        r.setCopia(copias.get(copiaId));
                    }
                    r.setDataReserva(LocalDate.parse(rs.getString("data_reserva")));
                    r.setStatus(StatusReserva.valueOf(rs.getString("status").trim().toUpperCase()));
                    r.setPosicaoFila(posicao.getOrDefault(r.getId(), 0));
                    lista.add(r);
                }
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar reservas.", e);
        }
    }
}
