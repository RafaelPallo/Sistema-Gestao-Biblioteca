package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Pessoa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PessoaDAO implements GenericDAO<Pessoa> {

    @Override
    public Pessoa salvar(Pessoa pessoa) throws PersistenciaException, RegraNegocioException {
        if (pessoa == null) {
            throw new RegraNegocioException("Pessoa não pode ser nula.");
        }
        String sql = """
                INSERT INTO pessoas (tipo, nome, cpf, email, ativo, matricula, cargo, limite_emprestimos)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, pessoa);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    pessoa.setId(keys.getInt(1));
                }
            }
            return pessoa;
        } catch (SQLException e) {
            if (SqlUtil.isViolacaoUnica(e)) {
                throw new RegraNegocioException("Já existe um cadastro com este CPF.");
            }
            throw new PersistenciaException("Erro ao salvar pessoa.", e);
        }
    }

    @Override
    public void atualizar(Pessoa pessoa) throws PersistenciaException, RegraNegocioException {
        if (pessoa == null || pessoa.getId() == null) {
            throw new RegraNegocioException("Pessoa sem ID válido para atualização.");
        }
        String sql = """
                UPDATE pessoas
                SET nome = ?, cpf = ?, email = ?, ativo = ?, matricula = ?, cargo = ?, limite_emprestimos = ?
                WHERE id = ?;
                """;
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pessoa.getNome());
            ps.setString(2, pessoa.getCpf());
            ps.setString(3, pessoa.getEmail());
            ps.setInt(4, pessoa.isAtivo() ? 1 : 0);
            if (pessoa instanceof Funcionario func) {
                ps.setString(5, func.getMatricula());
                ps.setString(6, func.getCargo());
            } else {
                ps.setNull(5, java.sql.Types.VARCHAR);
                ps.setNull(6, java.sql.Types.VARCHAR);
            }
            ps.setInt(7, pessoa instanceof Leitor l ? l.getLimiteEmprestimos() : 3);
            ps.setInt(8, pessoa.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (SqlUtil.isViolacaoUnica(e)) {
                throw new RegraNegocioException("Já existe outro cadastro com este CPF.");
            }
            throw new PersistenciaException("Erro ao atualizar pessoa.", e);
        }
    }

    /** Só exclui quem nunca teve empréstimo ou reserva; nos demais casos o caminho é inativar. */
    @Override
    public void excluir(int id) throws PersistenciaException, RegraNegocioException {
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            int vinculos = SqlUtil.contar(conn,
                    "SELECT (SELECT COUNT(*) FROM emprestimos WHERE leitor_id = ? OR funcionario_id = ?)"
                            + " + (SELECT COUNT(*) FROM reservas WHERE leitor_id = ?);", id, id, id);
            if (vinculos > 0) {
                throw new RegraNegocioException("Este cadastro tem histórico de empréstimos ou reservas e não pode "
                        + "ser excluído. Marque-o como inativo para que ele deixe de aparecer nas operações.");
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM pessoas WHERE id = ?;")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Não foi possível excluir o cadastro.", e);
        }
    }

    @Override
    public Pessoa buscarPorId(int id) throws PersistenciaException {
        String sql = "SELECT * FROM pessoas WHERE id = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearPessoa(rs);
                }
            }
            return null;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao buscar pessoa por ID.", e);
        }
    }

    public Pessoa buscarPorCpf(String cpf) throws PersistenciaException {
        String sql = "SELECT * FROM pessoas WHERE cpf = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cpf.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearPessoa(rs);
                }
            }
            return null;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao buscar pessoa por CPF.", e);
        }
    }

    @Override
    public List<Pessoa> listarTodos() throws PersistenciaException {
        List<Pessoa> lista = new ArrayList<>();
        String sql = "SELECT * FROM pessoas ORDER BY nome COLLATE NOCASE;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapearPessoa(rs));
            }
            return lista;
        } catch (SQLException | RegraNegocioException e) {
            throw new PersistenciaException("Erro ao listar pessoas.", e);
        }
    }

    public List<Leitor> listarLeitores() throws PersistenciaException {
        List<Leitor> leitores = new ArrayList<>();
        for (Pessoa p : listarTodos()) {
            if (p instanceof Leitor leitor) {
                leitores.add(leitor);
            }
        }
        return leitores;
    }

    public List<Funcionario> listarFuncionarios() throws PersistenciaException {
        List<Funcionario> funcionarios = new ArrayList<>();
        for (Pessoa p : listarTodos()) {
            if (p instanceof Funcionario func) {
                funcionarios.add(func);
            }
        }
        return funcionarios;
    }

    private void preencher(PreparedStatement ps, Pessoa pessoa) throws SQLException {
        ps.setString(1, pessoa.getTipoPerfil());
        ps.setString(2, pessoa.getNome());
        ps.setString(3, pessoa.getCpf());
        ps.setString(4, pessoa.getEmail());
        ps.setInt(5, pessoa.isAtivo() ? 1 : 0);
        if (pessoa instanceof Funcionario func) {
            ps.setString(6, func.getMatricula());
            ps.setString(7, func.getCargo());
        } else {
            ps.setNull(6, java.sql.Types.VARCHAR);
            ps.setNull(7, java.sql.Types.VARCHAR);
        }
        ps.setInt(8, pessoa instanceof Leitor l ? l.getLimiteEmprestimos() : 3);
    }

    private Pessoa mapearPessoa(ResultSet rs) throws SQLException, RegraNegocioException {
        int id = rs.getInt("id");
        String tipo = rs.getString("tipo");
        String nome = rs.getString("nome");
        String cpf = rs.getString("cpf");
        String email = rs.getString("email");
        boolean ativo = rs.getInt("ativo") == 1;

        if ("FUNCIONARIO".equalsIgnoreCase(tipo)) {
            return new Funcionario(id, nome, cpf, email, ativo,
                    rs.getString("matricula"), rs.getString("cargo"));
        }
        int limite = rs.getInt("limite_emprestimos");
        return new Leitor(id, nome, cpf, email, ativo, limite < 1 ? 3 : limite);
    }
}
