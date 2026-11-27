package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Livro;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Periodico;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ObraDAO implements GenericDAO<Obra> {
    private final CopiaDAO copiaDAO = new CopiaDAO();

    @Override
    public Obra salvar(Obra obra) throws PersistenciaException, RegraNegocioException {
        if (obra == null) {
            throw new RegraNegocioException("Obra não pode ser nula.");
        }
        String sql = "INSERT INTO obras (tipo, titulo, autor, isbn, edicao, caminho_capa) VALUES (?, ?, ?, ?, ?, ?);";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, obra.getTipoObra());
            ps.setString(2, obra.getTitulo());
            ps.setString(3, obra.getAutor());
            ps.setString(4, obra.getIsbn());
            ps.setString(5, obra.getEdicao());
            ps.setString(6, obra.getCaminhoCapa());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    obra.setId(keys.getInt(1));
                }
            }
            return obra;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao salvar obra.", e);
        }
    }

    @Override
    public void atualizar(Obra obra) throws PersistenciaException, RegraNegocioException {
        if (obra == null || obra.getId() == null) {
            throw new RegraNegocioException("Obra sem ID válido para atualização.");
        }
        String sql = "UPDATE obras SET titulo = ?, autor = ?, isbn = ?, edicao = ?, caminho_capa = ? WHERE id = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, obra.getTitulo());
            ps.setString(2, obra.getAutor());
            ps.setString(3, obra.getIsbn());
            ps.setString(4, obra.getEdicao());
            ps.setString(5, obra.getCaminhoCapa());
            ps.setInt(6, obra.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar obra.", e);
        }
    }

    /** Só exclui obras sem histórico: sem empréstimos (de nenhuma cópia) e sem reservas. */
    @Override
    public void excluir(int id) throws PersistenciaException, RegraNegocioException {
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            int emprestimos = SqlUtil.contar(conn,
                    "SELECT COUNT(*) FROM emprestimos e JOIN copias c ON c.id = e.copia_id WHERE c.obra_id = ?;", id);
            int reservas = SqlUtil.contar(conn, "SELECT COUNT(*) FROM reservas WHERE obra_id = ?;", id);
            if (emprestimos > 0 || reservas > 0) {
                throw new RegraNegocioException("Esta obra tem histórico de empréstimos ou reservas e não pode ser "
                        + "excluída, para não perder o registro de quem a levou.");
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM obras WHERE id = ?;")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao excluir obra.", e);
        }
    }

    @Override
    public Obra buscarPorId(int id) throws PersistenciaException {
        String sql = "SELECT * FROM obras WHERE id = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearObra(rs, copiaDAO.listarPorObra(id));
                }
            }
            return null;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao buscar obra por ID.", e);
        }
    }

    @Override
    public List<Obra> listarTodos() throws PersistenciaException {
        // Uma consulta para as cópias de todas as obras (evita uma consulta por obra).
        Map<Integer, List<Copia>> copiasPorObra = new HashMap<>();
        for (Copia c : copiaDAO.listarTodos()) {
            copiasPorObra.computeIfAbsent(c.getObraId(), k -> new ArrayList<>()).add(c);
        }
        List<Obra> lista = new ArrayList<>();
        String sql = "SELECT * FROM obras ORDER BY titulo COLLATE NOCASE;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearObra(rs, copiasPorObra.getOrDefault(rs.getInt("id"), List.of())));
            }
            return lista;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao listar obras.", e);
        }
    }

    private Obra mapearObra(ResultSet rs, List<Copia> copias) throws SQLException, RegraNegocioException {
        int id = rs.getInt("id");
        String tipo = rs.getString("tipo");
        String titulo = rs.getString("titulo");
        String autor = rs.getString("autor");
        String isbn = rs.getString("isbn");
        String edicao = rs.getString("edicao");

        Obra obra = "PERIODICO".equalsIgnoreCase(tipo)
                ? new Periodico(id, titulo, autor, isbn, edicao)
                : new Livro(id, titulo, autor, isbn, edicao);
        obra.setCaminhoCapa(rs.getString("caminho_capa"));
        for (Copia c : copias) {
            obra.adicionarCopia(c);
        }
        return obra;
    }
}
