package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Emprestimo;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Pessoa;
import br.com.biblioteca.model.StatusCopia;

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

public class EmprestimoDAO {
    private final PessoaDAO pessoaDAO = new PessoaDAO();
    private final CopiaDAO copiaDAO = new CopiaDAO();
    private final ObraDAO obraDAO = new ObraDAO();

    /**
     * Registra um empréstimo de forma atômica: separar a cópia, checar as regras do leitor e inserir o
     * empréstimo acontecem na mesma transação. Se qualquer passo falhar, nada é gravado.
     * Uma cópia RESERVADA só pode ser emprestada ao leitor para quem foi separada.
     */
    public Emprestimo registrarEmprestimo(Leitor leitor, Copia copia, Funcionario funcionario)
            throws PersistenciaException, RegraNegocioException {
        if (leitor == null || !leitor.isAtivo()) {
            throw new RegraNegocioException("Selecione um leitor ativo.");
        }
        if (copia == null || copia.getId() == null) {
            throw new RegraNegocioException("Selecione uma cópia válida.");
        }
        if (funcionario == null || !funcionario.isAtivo()) {
            throw new RegraNegocioException("Selecione um funcionário responsável ativo.");
        }

        // O prazo é o menor entre o do perfil do leitor e o padrão da obra (periódico: 3 dias).
        Obra obra = obraDAO.buscarPorId(copia.getObraId());
        if (obra == null) {
            throw new RegraNegocioException("A obra desta cópia não foi encontrada.");
        }
        LocalDate hoje = LocalDate.now();
        LocalDate prevista = hoje.plusDays(Math.min(leitor.calcularPrazoDias(), obra.getPrazoPadraoDias()));

        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                // 1) Lê o status real da cópia no banco e a reserva separada para ela, se houver.
                StatusCopia statusReal;
                try (PreparedStatement ps = conn.prepareStatement("SELECT status FROM copias WHERE id = ?;")) {
                    ps.setInt(1, copia.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new RegraNegocioException("Cópia não encontrada.");
                        }
                        statusReal = StatusCopia.valueOf(rs.getString("status"));
                    }
                }
                Integer reservaProntaId = null;
                if (statusReal == StatusCopia.RESERVADA) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT id, leitor_id FROM reservas WHERE copia_id = ? AND status = 'PRONTA';")) {
                        ps.setInt(1, copia.getId());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                if (rs.getInt("leitor_id") != leitor.getId()) {
                                    throw new RegraNegocioException("Esta cópia está separada para outro leitor.");
                                }
                                reservaProntaId = rs.getInt("id");
                            }
                        }
                    }
                } else if (statusReal != StatusCopia.DISPONIVEL) {
                    throw new RegraNegocioException("A cópia selecionada não está disponível para empréstimo.");
                }

                // 2) Separa a cópia no banco. O WHERE garante que só uma pessoa consiga, mesmo que outra
                //    tela tenha o mesmo objeto desatualizado. Este UPDATE já pega o lock de escrita do
                //    SQLite, então as contagens abaixo não ficam desatualizadas.
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE copias SET status = 'EMPRESTADA' WHERE id = ? AND status = ?;")) {
                    ps.setInt(1, copia.getId());
                    ps.setString(2, statusReal.name());
                    if (ps.executeUpdate() == 0) {
                        throw new RegraNegocioException("A cópia selecionada não está mais disponível.");
                    }
                }

                // 3) Regras do leitor, dentro da mesma transação
                int ativos = SqlUtil.contar(conn,
                        "SELECT COUNT(*) FROM emprestimos WHERE leitor_id = ? AND data_devolucao IS NULL;", leitor.getId());
                if (ativos >= leitor.getLimiteEmprestimos()) {
                    throw new RegraNegocioException("O leitor já atingiu o limite de "
                            + leitor.getLimiteEmprestimos() + " empréstimos ativos.");
                }
                int atrasados = SqlUtil.contar(conn,
                        "SELECT COUNT(*) FROM emprestimos WHERE leitor_id = ? AND data_devolucao IS NULL "
                                + "AND data_prevista < ?;", leitor.getId(), hoje.toString());
                if (atrasados > 0) {
                    throw new RegraNegocioException("O leitor tem " + atrasados + (atrasados == 1
                            ? " empréstimo em atraso." : " empréstimos em atraso.")
                            + " Registre a devolução antes de um novo empréstimo.");
                }

                // 4) Grava o empréstimo
                Emprestimo emp = new Emprestimo();
                String sqlInserir = """
                        INSERT INTO emprestimos (leitor_id, copia_id, funcionario_id, data_emprestimo, data_prevista, multa_paga)
                        VALUES (?, ?, ?, ?, ?, 0.0);
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sqlInserir, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, leitor.getId());
                    ps.setInt(2, copia.getId());
                    ps.setInt(3, funcionario.getId());
                    ps.setString(4, hoje.toString());
                    ps.setString(5, prevista.toString());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            emp.setId(keys.getInt(1));
                        }
                    }
                }

                // 5) Dá baixa na reserva que este empréstimo atende
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE reservas SET status = 'ATENDIDA' WHERE status IN ('ATIVA','PRONTA') "
                                + "AND leitor_id = ? AND obra_id = ? AND (status = 'ATIVA' OR copia_id = ?);")) {
                    ps.setInt(1, leitor.getId());
                    ps.setInt(2, copia.getObraId());
                    ps.setInt(3, copia.getId());
                    ps.executeUpdate();
                }

                conn.commit();

                // Só mexe nos objetos em memória depois do commit
                copia.setStatus(StatusCopia.EMPRESTADA);
                emp.setLeitor(leitor);
                emp.setCopia(copia);
                emp.setFuncionario(funcionario);
                emp.setDataEmprestimo(hoje);
                emp.setDataPrevista(prevista);
                return emp;
            } catch (SQLException | RuntimeException | RegraNegocioException e) {
                SqlUtil.desfazer(conn);
                if (e instanceof RegraNegocioException regra) {
                    throw regra;
                }
                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new PersistenciaException("Erro ao registrar empréstimo no banco.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao registrar empréstimo no banco.", e);
        }
    }

    /**
     * Registra a devolução de forma atômica: fechar o empréstimo, liberar a cópia e, se houver fila de
     * reservas para a obra, separar a cópia para o primeiro da fila.
     */
    public double registrarDevolucao(int emprestimoId) throws PersistenciaException, RegraNegocioException {
        Emprestimo emp = buscarPorId(emprestimoId);
        if (emp == null) {
            throw new RegraNegocioException("Empréstimo não encontrado.");
        }
        if (!emp.isAtivo()) {
            throw new RegraNegocioException("Este empréstimo já foi devolvido.");
        }

        LocalDate hoje = LocalDate.now();
        double multa = emp.calcularMulta(hoje);
        Copia copia = emp.getCopia();

        try (Connection conn = ConexaoSQLite.obterConexao()) {
            conn.setAutoCommit(false);
            try {
                // 1) Fecha o empréstimo. O "IS NULL" evita devolver duas vezes.
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE emprestimos SET data_devolucao = ?, multa_paga = ? WHERE id = ? AND data_devolucao IS NULL;")) {
                    ps.setString(1, hoje.toString());
                    ps.setDouble(2, multa);
                    ps.setInt(3, emprestimoId);
                    if (ps.executeUpdate() == 0) {
                        throw new RegraNegocioException("Este empréstimo já foi devolvido.");
                    }
                }

                // 2) Libera a cópia. Só muda se ainda estiver EMPRESTADA, para não apagar um status
                //    DANIFICADA marcado enquanto o livro estava fora.
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE copias SET status = 'DISPONIVEL' WHERE id = ? AND status = 'EMPRESTADA';")) {
                    ps.setInt(1, copia.getId());
                    if (ps.executeUpdate() == 1) {
                        // 3) Se há fila para esta obra, a cópia já vai para o primeiro da fila
                        ReservaDAO.atribuirCopiaALaFila(conn, copia.getId(), copia.getObraId());
                    }
                }
                conn.commit();
                return multa;
            } catch (SQLException | RuntimeException | RegraNegocioException e) {
                SqlUtil.desfazer(conn);
                if (e instanceof RegraNegocioException regra) {
                    throw regra;
                }
                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new PersistenciaException("Erro ao registrar devolução.", e);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao registrar devolução.", e);
        }
    }

    public int contarEmprestimosAtivosDoLeitor(int leitorId) throws PersistenciaException {
        try (Connection conn = ConexaoSQLite.obterConexao()) {
            return SqlUtil.contar(conn,
                    "SELECT COUNT(*) FROM emprestimos WHERE leitor_id = ? AND data_devolucao IS NULL;", leitorId);
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao consultar empréstimos ativos do leitor.", e);
        }
    }

    public Emprestimo buscarPorId(int id) throws PersistenciaException {
        String sql = "SELECT * FROM emprestimos WHERE id = ?;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Emprestimo emp = mapearBasico(rs);
                    emp.setLeitor(pessoaDAO.buscarPorId(rs.getInt("leitor_id")) instanceof Leitor l ? l : null);
                    emp.setCopia(copiaDAO.buscarPorId(rs.getInt("copia_id")));
                    emp.setFuncionario(pessoaDAO.buscarPorId(rs.getInt("funcionario_id")) instanceof Funcionario f ? f : null);
                    return emp;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao buscar empréstimo.", e);
        }
    }

    public List<Emprestimo> listarTodos() throws PersistenciaException {
        // Carrega pessoas e cópias uma vez só, em vez de uma consulta por empréstimo.
        Map<Integer, Pessoa> pessoas = new HashMap<>();
        for (Pessoa p : pessoaDAO.listarTodos()) {
            pessoas.put(p.getId(), p);
        }
        Map<Integer, Copia> copias = new HashMap<>();
        for (Copia c : copiaDAO.listarTodos()) {
            copias.put(c.getId(), c);
        }

        List<Emprestimo> lista = new ArrayList<>();
        String sql = "SELECT * FROM emprestimos ORDER BY id DESC;";
        try (Connection conn = ConexaoSQLite.obterConexao();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Emprestimo emp = mapearBasico(rs);
                emp.setLeitor(pessoas.get(rs.getInt("leitor_id")) instanceof Leitor l ? l : null);
                emp.setCopia(copias.get(rs.getInt("copia_id")));
                emp.setFuncionario(pessoas.get(rs.getInt("funcionario_id")) instanceof Funcionario f ? f : null);
                lista.add(emp);
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar empréstimos.", e);
        }
    }

    private Emprestimo mapearBasico(ResultSet rs) throws SQLException {
        Emprestimo emp = new Emprestimo();
        emp.setId(rs.getInt("id"));
        emp.setDataEmprestimo(LocalDate.parse(rs.getString("data_emprestimo")));
        emp.setDataPrevista(LocalDate.parse(rs.getString("data_prevista")));
        String dev = rs.getString("data_devolucao");
        if (dev != null && !dev.isBlank()) {
            emp.setDataDevolucao(LocalDate.parse(dev));
        }
        emp.setMultaPaga(rs.getDouble("multa_paga"));
        return emp;
    }
}
