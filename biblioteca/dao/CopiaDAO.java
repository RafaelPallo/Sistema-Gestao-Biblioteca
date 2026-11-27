package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.StatusCopia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CopiaDAO implements GenericDAO<Copia> {

    @Override
    public Copia salvar(Copia copia) throws PersistenciaException, RegraNegocioException {
        if (copia == null || copia.getObraId() == null) {
            throw new RegraNegocioException("A cópia precisa estar vinculada a uma obra.");
        }
        // Emprestada e Reservada são definidas pelo sistema; uma cópia nova começa Disponível ou Danificada.
        if (copia.getStatus() == null || copia.getStatus().isControladoPeloSistema()) {
            copia.setStatus(StatusCopia.DISPONIVEL);
        }
        String sql = "INSERT INTO copias (obra_id, codigo_tombamento, status) VALUES (?, ?, ?);";
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, copia.getObraId());
                    ps.setString(2, copia.getCodigoTombamento());
                    ps.setString(3, copia.getStatus().name());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            copia.setId(keys.getInt(1));
                        }
                    }
                }
                // Se há gente na fila de reservas desta obra, a cópia nova já vai para o primeiro da fila.
                boolean foiParaFila = copia.getStatus() == StatusCopia.DISPONIVEL
                        && ReservaDAO.atribuirCopiaALaFila(conn, copia.getId(), copia.getObraId());
                conn.commit();
                if (foiParaFila) {
                    copia.setStatus(StatusCopia.RESERVADA);
                }
                return copia;
            } catch (SQLException e) {
                SqlUtil.desfazer(conn);
                if (SqlUtil.isViolacaoUnica(e)) {
                    throw new RegraNegocioException("Já existe uma cópia com este código de tombamento.");
                }
                throw new PersistenciaException("Erro ao salvar cópia.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao salvar cópia.", e);
        }
    }

    /**
     * Atualiza o tombamento e o status. O status só pode alternar entre Disponível e Danificada:
     * Emprestada e Reservada pertencem aos fluxos de empréstimo e reserva.
     */
    @Override
    public void atualizar(Copia copia) throws PersistenciaException, RegraNegocioException {
        if (copia == null || copia.getId() == null) {
            throw new RegraNegocioException("Cópia sem ID válido para atualização.");
        }
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                StatusCopia atual;
                int obraId;
                try (PreparedStatement ps = conn.prepareStatement("SELECT status, obra_id FROM copias WHERE id = ?;")) {
                    ps.setInt(1, copia.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new RegraNegocioException("Cópia não encontrada.");
                        }
                        atual = StatusCopia.valueOf(rs.getString("status"));
                        obraId = rs.getInt("obra_id");
                    }
                }
                StatusCopia novo = copia.getStatus();
                if (novo != atual && (atual.isControladoPeloSistema() || novo.isControladoPeloSistema())) {
                    throw new RegraNegocioException("O status Emprestada ou Reservada é controlado pelos empréstimos "
                            + "e reservas e não pode ser alterado manualmente.");
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE copias SET codigo_tombamento = ?, status = ? WHERE id = ?;")) {
                    ps.setString(1, copia.getCodigoTombamento());
                    ps.setString(2, novo.name());
                    ps.setInt(3, copia.getId());
                    ps.executeUpdate();
                }

                // Uma cópia que volta a ficar Disponível pode atender a fila de reservas.
                boolean foiParaFila = atual == StatusCopia.DANIFICADA && novo == StatusCopia.DISPONIVEL
                        && ReservaDAO.atribuirCopiaALaFila(conn, copia.getId(), obraId);
                conn.commit();
                if (foiParaFila) {
                    copia.setStatus(StatusCopia.RESERVADA);
                }
            } catch (SQLException | RegraNegocioException e) {
                SqlUtil.desfazer(conn);
                if (e instanceof RegraNegocioException regra) {
                    throw regra;
                }
                if (SqlUtil.isViolacaoUnica((SQLException) e)) {
                    throw new RegraNegocioException("Já existe outra cópia com este código de tombamento.");
                }
                throw new PersistenciaException("Erro ao atualizar cópia.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar cópia.", e);
        }
    }

    @Override
    public void excluir(int id) throws PersistenciaException, RegraNegocioException {
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            Copia copia = buscarPorId(id);
            if (copia == null) {
                return;
            }
            if (copia.getStatus().isControladoPeloSistema()) {
                throw new RegraNegocioException("Esta cópia está " + copia.getStatus().getRotulo().toLowerCase()
                        + " e não pode ser excluída agora.");
            }
            if (SqlUtil.contar(conn, "SELECT COUNT(*) FROM emprestimos WHERE copia_id = ?;", id) > 0) {
                throw new RegraNegocioException("Esta cópia tem histórico de empréstimos e não pode ser excluída. "
                        + "Se ela saiu do acervo, marque-a como Danificada.");
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM copias WHERE id = ?;")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível excluir a cópia.", e);
        }
    }

    @Override
    public Copia buscarPorId(int id) throws PersistenciaException {
        String sql = "SELECT * FROM copias WHERE id = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCopia(rs);
                }
            }
            return null;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao buscar cópia por ID.", e);
        }
    }

    public Copia buscarPorTombamento(String codigo) throws PersistenciaException {
        String sql = "SELECT * FROM copias WHERE codigo_tombamento = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCopia(rs);
                }
            }
            return null;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao buscar cópia por código.", e);
        }
    }

    public List<Copia> listarPorObra(int obraId) throws PersistenciaException {
        List<Copia> lista = new ArrayList<>();
        String sql = "SELECT * FROM copias WHERE obra_id = ? ORDER BY codigo_tombamento;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, obraId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearCopia(rs));
                }
            }
            return lista;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao listar cópias da obra.", e);
        }
    }

    @Override
    public List<Copia> listarTodos() throws PersistenciaException {
        List<Copia> lista = new ArrayList<>();
        String sql = "SELECT * FROM copias ORDER BY codigo_tombamento;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearCopia(rs));
            }
            return lista;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao listar cópias.", e);
        }
    }

    private Copia mapearCopia(ResultSet rs) throws SQLException, RegraNegocioException {
        return new Copia(
                rs.getInt("id"),
                rs.getInt("obra_id"),
                rs.getString("codigo_tombamento"),
                StatusCopia.valueOf(rs.getString("status"))
        );
    }
}
