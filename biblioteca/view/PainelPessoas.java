package br.com.biblioteca.view;

import br.com.biblioteca.dao.PessoaDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Pessoa;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Leitores e funcionários, em abas separadas, cada uma com busca, filtro de situação, edição e exclusão. */
public class PainelPessoas extends JPanel implements Recarregavel {
    private final Runnable aoMudar;
    private final JTabbedPane abas = new JTabbedPane();
    private final Aba abaLeitores;
    private final Aba abaFuncionarios;

    public PainelPessoas(Runnable aoMudar) {
        super(new BorderLayout());
        this.aoMudar = aoMudar;
        setOpaque(false);
        add(Componentes.cabecalho("Pessoas", "Cadastro de leitores e de funcionários do atendimento", null), BorderLayout.NORTH);

        abaLeitores = new Aba(false);
        abaFuncionarios = new Aba(true);
        abas.putClientProperty("JTabbedPane.tabType", "underlined");
        abas.addTab("Leitores", abaLeitores);
        abas.addTab("Funcionários", abaFuncionarios);
        add(abas, BorderLayout.CENTER);
    }

    @Override
    public void atualizar(Dados d) {
        abaLeitores.atualizar(d);
        abaFuncionarios.atualizar(d);
        abas.setTitleAt(0, "Leitores (" + d.leitores.size() + ")");
        abas.setTitleAt(1, "Funcionários (" + d.funcionarios.size() + ")");
    }

    private final class Aba extends JPanel {
        private final boolean funcionario;
        private final PessoaDAO dao = new PessoaDAO();
        private final TabelaDados tabela;
        private final JComboBox<String> filtro = new JComboBox<>(new String[]{"Ativos", "Inativos", "Todos"});
        private final JButton editar = Componentes.botaoSecundario("Editar");
        private final JButton alternar = Componentes.botaoSecundario("Inativar");
        private final JButton excluir = Componentes.botaoPerigo("Excluir");
        private Dados dados;

        Aba(boolean funcionario) {
            super(new BorderLayout(0, 14));
            this.funcionario = funcionario;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

            tabela = funcionario
                    ? new TabelaDados(new String[]{"Nome", "CPF", "E-mail", "Matrícula", "Cargo", "Situação"},
                    new Class<?>[]{String.class, String.class, String.class, String.class, String.class, Badge.class})
                    : new TabelaDados(new String[]{"Nome", "CPF", "E-mail", "Empréstimos", "Situação"},
                    new Class<?>[]{String.class, String.class, String.class, String.class, Badge.class});
            tabela.setMensagemSemDados(funcionario ? "Nenhum funcionário cadastrado ainda." : "Nenhum leitor cadastrado ainda.");

            JTextField busca = Componentes.campoBusca(funcionario
                    ? "Buscar funcionário por nome, CPF, e-mail ou cargo"
                    : "Buscar leitor por nome, CPF ou e-mail");
            busca.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    tabela.setBusca(busca.getText());
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    tabela.setBusca(busca.getText());
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    tabela.setBusca(busca.getText());
                }
            });
            filtro.addActionListener(e -> aplicarFiltro());
            aplicarFiltro();

            JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            esquerda.setOpaque(false);
            esquerda.add(busca);
            esquerda.add(filtro);

            JButton novo = Componentes.botaoPrimario(funcionario ? "+ Novo funcionário" : "+ Novo leitor");
            novo.addActionListener(e -> abrirFormulario(null));
            editar.addActionListener(e -> editarSelecionado());
            alternar.addActionListener(e -> alternarAtivo());
            excluir.addActionListener(e -> excluirSelecionado());
            JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            direita.setOpaque(false);
            direita.add(excluir);
            direita.add(alternar);
            direita.add(editar);
            direita.add(novo);

            JPanel barra = new JPanel(new BorderLayout());
            barra.setOpaque(false);
            barra.add(esquerda, BorderLayout.WEST);
            barra.add(direita, BorderLayout.EAST);

            Cartao cartao = new Cartao(new BorderLayout(), 6);
            cartao.add(tabela.componente(), BorderLayout.CENTER);
            add(barra, BorderLayout.NORTH);
            add(cartao, BorderLayout.CENTER);

            tabela.aoSelecionar(this::atualizarBotoes);
            tabela.aoDuploClique(this::editarSelecionado);
            atualizarBotoes();
        }

        private void aplicarFiltro() {
            int ultima = funcionario ? 6 : 5;
            String escolha = (String) filtro.getSelectedItem();
            tabela.setFiltroExtra(linha -> {
                boolean ativo = linha[ultima] instanceof Badge b && b.tipo() == Tema.TipoBadge.SUCESSO;
                return "Todos".equals(escolha) || ("Ativos".equals(escolha) == ativo);
            });
        }

        void atualizar(Dados d) {
            this.dados = d;
            List<Object[]> linhas = new ArrayList<>();
            if (funcionario) {
                for (Funcionario f : d.funcionarios) {
                    linhas.add(new Object[]{f.getId(), f.getNome(), f.getCpf(), f.getEmail(),
                            f.getMatricula(), f.getCargo(), situacao(f)});
                }
            } else {
                for (Leitor l : d.leitores) {
                    linhas.add(new Object[]{l.getId(), l.getNome(), l.getCpf(), l.getEmail(),
                            d.emprestimosAbertos(l) + " de " + l.getLimiteEmprestimos(), situacao(l)});
                }
            }
            tabela.definirLinhas(linhas);
            atualizarBotoes();
        }

        private Badge situacao(Pessoa p) {
            return p.isAtivo() ? new Badge("Ativo", Tema.TipoBadge.SUCESSO) : new Badge("Inativo", Tema.TipoBadge.NEUTRO);
        }

        private Pessoa selecionada() {
            Integer id = tabela.idSelecionado();
            if (id == null || dados == null) {
                return null;
            }
            List<? extends Pessoa> base = funcionario ? dados.funcionarios : dados.leitores;
            return base.stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
        }

        private void atualizarBotoes() {
            Pessoa p = selecionada();
            editar.setEnabled(p != null);
            excluir.setEnabled(p != null);
            alternar.setEnabled(p != null);
            alternar.setText(p != null && !p.isAtivo() ? "Reativar" : "Inativar");
        }

        private void abrirFormulario(Pessoa existente) {
            Window janela = SwingUtilities.getWindowAncestor(this);
            if (new PessoaDialogo(janela, funcionario, existente).exibir()) {
                UiHelper.mostrarInfo(this, existente == null ? "Cadastro criado." : "Alterações salvas.");
                aoMudar.run();
            }
        }

        private void editarSelecionado() {
            Pessoa p = selecionada();
            if (p != null) {
                abrirFormulario(p);
            }
        }

        private void alternarAtivo() {
            Pessoa p = selecionada();
            if (p == null) {
                return;
            }
            try {
                Pessoa atual = dao.buscarPorId(p.getId());
                if (atual == null) {
                    throw new RegraNegocioException("Este cadastro não existe mais.");
                }
                atual.setAtivo(!atual.isAtivo());
                dao.atualizar(atual);
                UiHelper.mostrarInfo(this, atual.getNome() + (atual.isAtivo() ? " foi reativado." : " foi inativado."));
                aoMudar.run();
            } catch (Exception ex) {
                UiHelper.tratarExcecao(this, ex);
            }
        }

        private void excluirSelecionado() {
            Pessoa p = selecionada();
            if (p == null) {
                return;
            }
            if (!UiHelper.confirmar(this, "Excluir cadastro",
                    "Excluir " + p.getNome() + "? Esta ação não pode ser desfeita.", "Excluir")) {
                return;
            }
            try {
                dao.excluir(p.getId());
                UiHelper.mostrarInfo(this, "Cadastro excluído.");
                aoMudar.run();
            } catch (Exception ex) {
                UiHelper.tratarExcecao(this, ex);
            }
        }
    }
}
