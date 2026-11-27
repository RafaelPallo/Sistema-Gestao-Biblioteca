package br.com.biblioteca.view;

import br.com.biblioteca.dao.EmprestimoDAO;
import br.com.biblioteca.dao.ReservaDAO;
import br.com.biblioteca.model.Emprestimo;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Reserva;
import br.com.biblioteca.model.StatusReserva;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Empréstimos, devoluções e reservas. */
public class PainelCirculacao extends JPanel implements Recarregavel {
    private final Runnable aoMudar;
    private final EmprestimoDAO emprestimoDAO = new EmprestimoDAO();
    private final ReservaDAO reservaDAO = new ReservaDAO();
    private Dados dados;

    private final JComboBox<Funcionario> comboAtendente = new JComboBox<>();
    private final JTabbedPane abas = new JTabbedPane();

    private final TabelaDados tabelaEmprestimos = new TabelaDados(
            new String[]{"Leitor", "Obra", "Cópia", "Saída", "Previsto", "Devolvido em", "Situação", "Multa"},
            new Class<?>[]{String.class, String.class, String.class, LocalDate.class, LocalDate.class,
                    LocalDate.class, Badge.class, Double.class});
    private final JComboBox<String> filtroEmprestimos = new JComboBox<>(
            new String[]{"Em aberto", "Atrasados", "Devolvidos", "Todos"});
    private final JButton devolver = Componentes.botaoSecundario("Registrar devolução");

    private final TabelaDados tabelaReservas = new TabelaDados(
            new String[]{"Leitor", "Obra", "Reservada em", "Situação", "Cópia separada"},
            new Class<?>[]{String.class, String.class, LocalDate.class, Badge.class, String.class});
    private final JComboBox<String> filtroReservas = new JComboBox<>(new String[]{"Em aberto", "Todas"});
    private final JButton cancelarReserva = Componentes.botaoPerigo("Cancelar reserva");

    public PainelCirculacao(Runnable aoMudar) {
        super(new BorderLayout());
        this.aoMudar = aoMudar;
        setOpaque(false);

        comboAtendente.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof Funcionario fn ? fn.getNome() : "Nenhum funcionário ativo", i, s, f);
            }
        });
        JPanel atendente = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        atendente.setOpaque(false);
        atendente.add(new Rotulo("Atendente", Rotulo.Estilo.CAMPO));
        atendente.add(comboAtendente);
        add(Componentes.cabecalho("Circulação", "Empréstimos, devoluções e reservas do dia a dia", atendente), BorderLayout.NORTH);

        abas.putClientProperty("JTabbedPane.tabType", "underlined");
        abas.addTab("Empréstimos", montarEmprestimos());
        abas.addTab("Reservas", montarReservas());
        add(abas, BorderLayout.CENTER);
    }

    public Funcionario getAtendente() {
        return comboAtendente.getSelectedItem() instanceof Funcionario f ? f : null;
    }

    // ---------- empréstimos ----------
    private JPanel montarEmprestimos() {
        tabelaEmprestimos.setMensagemSemDados("Nenhum empréstimo registrado ainda.");
        tabelaEmprestimos.definirLarguras(150, 200, 90, 90, 90, 100, 150, 80);
        filtroEmprestimos.addActionListener(e -> aplicarFiltroEmprestimos());
        aplicarFiltroEmprestimos();

        JButton novo = Componentes.botaoPrimario("+ Novo empréstimo");
        novo.addActionListener(e -> novoEmprestimo());
        devolver.addActionListener(e -> registrarDevolucao());
        tabelaEmprestimos.aoSelecionar(this::atualizarBotoes);

        return aba(tabelaEmprestimos, "Buscar por leitor, obra ou tombamento", filtroEmprestimos, devolver, novo);
    }

    private void aplicarFiltroEmprestimos() {
        String escolha = (String) filtroEmprestimos.getSelectedItem();
        tabelaEmprestimos.setFiltroExtra(linha -> {
            Tema.TipoBadge tipo = linha[7] instanceof Badge b ? b.tipo() : Tema.TipoBadge.NEUTRO;
            return switch (escolha == null ? "Todos" : escolha) {
                case "Em aberto" -> tipo != Tema.TipoBadge.NEUTRO;
                case "Atrasados" -> tipo == Tema.TipoBadge.PERIGO;
                case "Devolvidos" -> tipo == Tema.TipoBadge.NEUTRO;
                default -> true;
            };
        });
    }

    private void novoEmprestimo() {
        Funcionario atendente = getAtendente();
        if (atendente == null) {
            UiHelper.mostrarAviso(this, "Para registrar empréstimos é preciso ter um funcionário ativo. "
                    + "Cadastre um em Pessoas, na aba Funcionários.");
            return;
        }
        EmprestimoDialogo dialogo = new EmprestimoDialogo(SwingUtilities.getWindowAncestor(this), dados, atendente);
        if (dialogo.exibir()) {
            UiHelper.mostrarInfo(this, dialogo.getMensagemSucesso());
            aoMudar.run();
        }
    }

    private Emprestimo emprestimoSelecionado() {
        Integer id = tabelaEmprestimos.idSelecionado();
        if (id == null || dados == null) {
            return null;
        }
        return dados.emprestimos.stream().filter(e -> e.getId().equals(id)).findFirst().orElse(null);
    }

    private void registrarDevolucao() {
        Emprestimo e = emprestimoSelecionado();
        if (e == null || !e.isAtivo()) {
            return;
        }
        Obra obra = dados.obraDaCopia(e.getCopia());
        double multa = e.getLeitor() == null ? 0 : e.calcularMulta(LocalDate.now());
        String mensagem = "Registrar a devolução de \"" + (obra == null ? "?" : obra.getTitulo()) + "\" por "
                + (e.getLeitor() == null ? "?" : e.getLeitor().getNome()) + "?"
                + (multa > 0 ? "\n\nMulta por atraso: " + Texto.moeda(multa) : "");
        if (!UiHelper.confirmar(this, "Registrar devolução", mensagem, "Registrar devolução")) {
            return;
        }
        try {
            double cobrada = emprestimoDAO.registrarDevolucao(e.getId());
            UiHelper.mostrarInfo(this, cobrada > 0
                    ? "Devolução registrada. Multa de " + Texto.moeda(cobrada) + "."
                    : "Devolução registrada.");
            aoMudar.run();
        } catch (Exception ex) {
            UiHelper.tratarExcecao(this, ex);
        }
    }

    // ---------- reservas ----------
    private JPanel montarReservas() {
        tabelaReservas.setMensagemSemDados("Nenhuma reserva registrada ainda.");
        tabelaReservas.definirLarguras(150, 220, 100, 170, 110);
        filtroReservas.addActionListener(e -> aplicarFiltroReservas());
        aplicarFiltroReservas();

        JButton nova = Componentes.botaoPrimario("+ Nova reserva");
        nova.addActionListener(e -> {
            ReservaDialogo dialogo = new ReservaDialogo(SwingUtilities.getWindowAncestor(this), dados);
            if (dialogo.exibir()) {
                UiHelper.mostrarInfo(this, dialogo.getMensagemSucesso());
                aoMudar.run();
            }
        });
        cancelarReserva.addActionListener(e -> cancelarReservaSelecionada());
        tabelaReservas.aoSelecionar(this::atualizarBotoes);

        return aba(tabelaReservas, "Buscar por leitor ou obra", filtroReservas, cancelarReserva, nova);
    }

    private void aplicarFiltroReservas() {
        String escolha = (String) filtroReservas.getSelectedItem();
        tabelaReservas.setFiltroExtra(linha -> {
            boolean aberta = linha[4] instanceof Badge b && b.tipo() != Tema.TipoBadge.NEUTRO;
            return "Todas".equals(escolha) || aberta;
        });
    }

    private Reserva reservaSelecionada() {
        Integer id = tabelaReservas.idSelecionado();
        if (id == null || dados == null) {
            return null;
        }
        return dados.reservas.stream().filter(r -> r.getId().equals(id)).findFirst().orElse(null);
    }

    private void cancelarReservaSelecionada() {
        Reserva r = reservaSelecionada();
        if (r == null || !r.getStatus().isAberta()) {
            return;
        }
        if (!UiHelper.confirmar(this, "Cancelar reserva", "Cancelar a reserva de \"" + r.getObra().getTitulo()
                + "\" para " + r.getLeitor().getNome() + "?", "Cancelar reserva")) {
            return;
        }
        try {
            reservaDAO.cancelar(r.getId());
            UiHelper.mostrarInfo(this, "Reserva cancelada.");
            aoMudar.run();
        } catch (Exception ex) {
            UiHelper.tratarExcecao(this, ex);
        }
    }

    // ---------- comum ----------
    private JPanel aba(TabelaDados tabela, String placeholder, JComboBox<String> filtro, JButton secundario, JButton primario) {
        JTextField busca = Componentes.campoBusca(placeholder);
        Consumer<String> aplicar = tabela::setBusca;
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicar.accept(busca.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicar.accept(busca.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicar.accept(busca.getText());
            }
        });
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        esquerda.setOpaque(false);
        esquerda.add(busca);
        esquerda.add(filtro);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        direita.add(secundario);
        direita.add(primario);
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(esquerda, BorderLayout.WEST);
        barra.add(direita, BorderLayout.EAST);

        Cartao cartao = new Cartao(new BorderLayout(), 6);
        cartao.add(tabela.componente(), BorderLayout.CENTER);
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        p.add(barra, BorderLayout.NORTH);
        p.add(cartao, BorderLayout.CENTER);
        return p;
    }

    private void atualizarBotoes() {
        Emprestimo e = emprestimoSelecionado();
        devolver.setEnabled(e != null && e.isAtivo());
        Reserva r = reservaSelecionada();
        cancelarReserva.setEnabled(r != null && r.getStatus().isAberta());
    }

    @Override
    public void atualizar(Dados d) {
        this.dados = d;
        atualizarAtendentes(d);

        LocalDate hoje = LocalDate.now();
        List<Object[]> linhasEmprestimos = new ArrayList<>();
        for (Emprestimo e : d.emprestimos) {
            Obra obra = d.obraDaCopia(e.getCopia());
            Badge situacao;
            double multa;
            if (!e.isAtivo()) {
                situacao = new Badge("Devolvido", Tema.TipoBadge.NEUTRO);
                multa = e.getMultaPaga();
            } else if (e.isAtrasado(hoje)) {
                situacao = new Badge("Atrasado " + Texto.dias(e.calcularDiasAtraso(hoje)), Tema.TipoBadge.PERIGO);
                multa = e.getLeitor() == null ? 0 : e.calcularMulta(hoje);
            } else if (e.getDataPrevista().equals(hoje)) {
                situacao = new Badge("Vence hoje", Tema.TipoBadge.AVISO);
                multa = 0;
            } else {
                situacao = new Badge("Em dia", Tema.TipoBadge.SUCESSO);
                multa = 0;
            }
            linhasEmprestimos.add(new Object[]{e.getId(),
                    e.getLeitor() == null ? "" : e.getLeitor().getNome(),
                    obra == null ? "" : obra.getTitulo(),
                    e.getCopia() == null ? "" : e.getCopia().getCodigoTombamento(),
                    e.getDataEmprestimo(), e.getDataPrevista(), e.getDataDevolucao(), situacao, multa});
        }
        tabelaEmprestimos.definirLinhas(linhasEmprestimos);

        List<Object[]> linhasReservas = new ArrayList<>();
        for (Reserva r : d.reservas) {
            linhasReservas.add(new Object[]{r.getId(),
                    r.getLeitor() == null ? "" : r.getLeitor().getNome(),
                    r.getObra() == null ? "" : r.getObra().getTitulo(),
                    r.getDataReserva(), badgeReserva(r),
                    r.getCopia() == null ? "" : r.getCopia().getCodigoTombamento()});
        }
        tabelaReservas.definirLinhas(linhasReservas);
        atualizarBotoes();
    }

    private static Badge badgeReserva(Reserva r) {
        return switch (r.getStatus()) {
            case ATIVA -> new Badge("Na fila (" + r.getPosicaoFila() + "º)", Tema.TipoBadge.INFO);
            case PRONTA -> new Badge("Pronta para retirar", Tema.TipoBadge.SUCESSO);
            case ATENDIDA -> new Badge(StatusReserva.ATENDIDA.getRotulo(), Tema.TipoBadge.NEUTRO);
            case CANCELADA -> new Badge(StatusReserva.CANCELADA.getRotulo(), Tema.TipoBadge.NEUTRO);
        };
    }

    private void atualizarAtendentes(Dados d) {
        Funcionario anterior = getAtendente();
        DefaultComboBoxModel<Funcionario> modelo = new DefaultComboBoxModel<>();
        Funcionario escolhido = null;
        for (Funcionario f : d.funcionarios) {
            if (f.isAtivo()) {
                modelo.addElement(f);
                if (anterior != null && f.getId().equals(anterior.getId())) {
                    escolhido = f;
                }
            }
        }
        comboAtendente.setModel(modelo);
        if (escolhido != null) {
            comboAtendente.setSelectedItem(escolhido);
        }
        comboAtendente.setEnabled(modelo.getSize() > 0);
    }
}
