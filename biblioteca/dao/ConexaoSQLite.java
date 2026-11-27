package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;

import org.sqlite.SQLiteConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ConexaoSQLite {
    // Por padrão usa "biblioteca.db" na pasta de execução. Dá para trocar com
    // -Dbiblioteca.db=caminho/do/arquivo.db (os testes usam um arquivo temporário).
    private static volatile String url = "jdbc:sqlite:" + System.getProperty("biblioteca.db", "biblioteca.db");

    public static void usarArquivo(String caminho) {
        url = "jdbc:sqlite:" + caminho;
    }

    public static Connection obterConexao() throws PersistenciaException {
        try {
            SQLiteConfig config = new SQLiteConfig();
            config.enforceForeignKeys(true);
            config.setBusyTimeout(5000);
            // Transações já começam com o direito de escrita. Sem isso, duas pessoas operando ao mesmo
            // tempo podem receber "database is locked" no meio da transação; assim, quem chega depois espera.
            config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
            return DriverManager.getConnection(url, config.toProperties());
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao conectar ao banco de dados SQLite.", e);
        }
    }

    public static void inicializarBanco() throws PersistenciaException {
        String sqlPessoas = """
                CREATE TABLE IF NOT EXISTS pessoas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    tipo VARCHAR(20) NOT NULL,
                    nome VARCHAR(120) NOT NULL,
                    cpf VARCHAR(14) NOT NULL UNIQUE,
                    email VARCHAR(120) NOT NULL,
                    ativo INTEGER NOT NULL DEFAULT 1,
                    matricula VARCHAR(30),
                    cargo VARCHAR(60),
                    limite_emprestimos INTEGER NOT NULL DEFAULT 3
                );
                """;

        String sqlObras = """
                CREATE TABLE IF NOT EXISTS obras (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    tipo VARCHAR(20) NOT NULL,
                    titulo VARCHAR(160) NOT NULL,
                    autor VARCHAR(120) NOT NULL,
                    isbn VARCHAR(30),
                    edicao VARCHAR(40),
                    caminho_capa VARCHAR(255)
                );
                """;

        String sqlCopias = """
                CREATE TABLE IF NOT EXISTS copias (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    obra_id INTEGER NOT NULL,
                    codigo_tombamento VARCHAR(40) NOT NULL UNIQUE,
                    status VARCHAR(25) NOT NULL,
                    FOREIGN KEY (obra_id) REFERENCES obras(id) ON DELETE CASCADE
                );
                """;

        String sqlEmprestimos = """
                CREATE TABLE IF NOT EXISTS emprestimos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    leitor_id INTEGER NOT NULL,
                    copia_id INTEGER NOT NULL,
                    funcionario_id INTEGER NOT NULL,
                    data_emprestimo VARCHAR(20) NOT NULL,
                    data_prevista VARCHAR(20) NOT NULL,
                    data_devolucao VARCHAR(20),
                    multa_paga REAL NOT NULL DEFAULT 0.0,
                    FOREIGN KEY (leitor_id) REFERENCES pessoas(id),
                    FOREIGN KEY (copia_id) REFERENCES copias(id),
                    FOREIGN KEY (funcionario_id) REFERENCES pessoas(id)
                );
                """;

        String sqlReservas = """
                CREATE TABLE IF NOT EXISTS reservas (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    leitor_id INTEGER NOT NULL,
                    obra_id INTEGER NOT NULL,
                    data_reserva VARCHAR(20) NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    copia_id INTEGER REFERENCES copias(id),
                    FOREIGN KEY (leitor_id) REFERENCES pessoas(id),
                    FOREIGN KEY (obra_id) REFERENCES obras(id)
                );
                """;

        try (Connection conn = obterConexao(); Statement st = conn.createStatement()) {
            st.execute(sqlPessoas);
            st.execute(sqlObras);
            st.execute(sqlCopias);
            st.execute(sqlEmprestimos);
            st.execute(sqlReservas);

            // Bancos criados por versões anteriores: acrescenta as colunas novas sem perder dados.
            garantirColuna(conn, "pessoas", "limite_emprestimos", "INTEGER NOT NULL DEFAULT 3");
            garantirColuna(conn, "reservas", "copia_id", "INTEGER REFERENCES copias(id)");

            st.execute("CREATE INDEX IF NOT EXISTS ix_emprestimos_leitor ON emprestimos(leitor_id, data_devolucao);");
            st.execute("CREATE INDEX IF NOT EXISTS ix_copias_obra ON copias(obra_id);");
            st.execute("CREATE INDEX IF NOT EXISTS ix_reservas_obra ON reservas(obra_id, status);");
            try {
                // Trava no próprio banco: uma cópia nunca tem dois empréstimos em aberto.
                st.execute("CREATE UNIQUE INDEX IF NOT EXISTS ux_emprestimo_aberto_copia "
                        + "ON emprestimos(copia_id) WHERE data_devolucao IS NULL;");
            } catch (SQLException ignorada) {
                // Se já houver dados duplicados de versões antigas, o índice não é criado; o app continua funcionando.
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar as tabelas do banco de dados.", e);
        }
    }

    private static void garantirColuna(Connection conn, String tabela, String coluna, String definicao)
            throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + tabela + ");")) {
            while (rs.next()) {
                if (coluna.equalsIgnoreCase(rs.getString("name"))) {
                    return;
                }
            }
        }
        try (Statement st = conn.createStatement()) {
            st.execute("ALTER TABLE " + tabela + " ADD COLUMN " + coluna + " " + definicao + ";");
        }
    }
}
