package br.com.biblioteca.view;

import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Emprestimo;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Reserva;
import br.com.biblioteca.model.StatusCopia;
import br.com.biblioteca.model.StatusReserva;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Tela inicial: indicadores, pendências do dia e vitrine de capas. */
public class PainelInicio extends JPanel implements Recarregavel {
    private final Indicador obras = new Indicador("OBRAS");
    private final Indicador copias = new Indicador("CÓPIAS DISPONÍVEIS");
    private final Indicador emprestados = new Indicador("EMPRESTADAS");
    private final Indicador atrasados = new Indicador("ATRASADAS");
    private final Indicador reservas = new Indicador("RESERVAS");

    private final TabelaDados tabelaAtrasos = new TabelaDados(
            new String[]{"Leitor", "Obra", "Previsto para", "Atraso"},
            new Class<?>[]{String.class, String.class, LocalDate.class, Badge.class});
    private final TabelaDados tabelaProntas = new TabelaDados(
            new String[]{"Leitor", "Obra", "Cópia separada"},
            new Class<?>[]{String.class, String.class, String.class});
    private final JPanel vitrine = new JPanel(new GradeLayout(150, 262, 18));
    private final JLabel subtituloVitrine = new Rotulo(" ", Rotulo.Estilo.SUAVE);

    public PainelInicio() {
        super(new BorderLayout());
        setOpaque(false);

        String hoje = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy",
                Locale.forLanguageTag("pt-BR")));
        add(Componentes.cabecalho("Visão geral", Character.toUpperCase(hoje.charAt(0)) + hoje.substring(1), null),
                BorderLayout.NORTH);

        tabelaAtrasos.setMensagemSemDados("Nenhuma devolução atrasada. Tudo em dia.");
        tabelaProntas.setMensagemSemDados("Nenhuma reserva aguardando retirada.");
        tabelaAtrasos.definirLarguras(150, 220, 110, 100);

        JPanel indicadores = new JPanel(new GridLayout(1, 5, 16, 0));
        indicadores.setOpaque(false);
        for (Indicador i : new Indicador[]{obras, copias, emprestados, atrasados, reservas}) {
            indicadores.add(i);
        }

        JPanel listas = new JPanel(new GridLayout(1, 2, 16, 0));
        listas.setOpaque(false);
        listas.add(cartaoTabela("Devoluções atrasadas", "Quem já passou do prazo e precisa ser cobrado", tabelaAtrasos));
        listas.add(cartaoTabela("Reservas prontas para retirada", "Cópias separadas esperando o leitor", tabelaProntas));
        listas.setPreferredSize(new Dimension(100, 300));
        listas.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));

        Cartao cartaoVitrine = new Cartao(new BorderLayout(0, 12), 20);
        JPanel tituloVitrine = new JPanel(new BorderLayout());
        tituloVitrine.setOpaque(false);
        tituloVitrine.add(new Rotulo("Vitrine do acervo", Rotulo.Estilo.SECAO), BorderLayout.WEST);
        tituloVitrine.add(subtituloVitrine, BorderLayout.EAST);
        cartaoVitrine.add(tituloVitrine, BorderLayout.NORTH);
        vitrine.setOpaque(false);
        cartaoVitrine.add(vitrine, BorderLayout.CENTER);
        vitrine.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                cartaoVitrine.revalidate();
            }
        });

        PainelRolavel conteudo = new PainelRolavel();
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setOpaque(false);
        conteudo.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 12));
        for (JComponent c : new JComponent[]{indicadores, listas, cartaoVitrine}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        indicadores.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        conteudo.add(indicadores);
        conteudo.add(Box.createVerticalStrut(16));
        conteudo.add(listas);
        conteudo.add(Box.createVerticalStrut(16));
        conteudo.add(cartaoVitrine);

        JScrollPane rolagem = Componentes.rolagem(conteudo);
        rolagem.setOpaque(false);
        rolagem.getViewport().setOpaque(false);
        add(rolagem, BorderLayout.CENTER);
    }

    private static Cartao cartaoTabela(String titulo, String subtitulo, TabelaDados tabela) {
        Cartao c = new Cartao(new BorderLayout(0, 10), 20);
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(new Rotulo(titulo, Rotulo.Estilo.SECAO), BorderLayout.NORTH);
        cab.add(new Rotulo(subtitulo, Rotulo.Estilo.SUAVE), BorderLayout.CENTER);
        c.add(cab, BorderLayout.NORTH);
        c.add(tabela.componente(), BorderLayout.CENTER);
        return c;
    }

    @Override
    public void atualizar(Dados d) {
        LocalDate hoje = LocalDate.now();
        long totalCopias = d.obras.stream().mapToLong(o -> o.getCopias().size()).sum();
        long disponiveis = d.obras.stream().mapToLong(Obra::contarCopiasDisponiveis).sum();
        long abertos = d.emprestimos.stream().filter(Emprestimo::isAtivo).count();
        List<Emprestimo> atrasos = new ArrayList<>(d.emprestimos.stream().filter(e -> e.isAtrasado(hoje)).toList());
        atrasos.sort(Comparator.comparing(Emprestimo::getDataPrevista));
        long reservasAbertas = d.reservas.stream().filter(r -> r.getStatus().isAberta()).count();
        long prontas = d.reservas.stream().filter(r -> r.getStatus() == StatusReserva.PRONTA).count();

        obras.definir(String.valueOf(d.obras.size()), totalCopias + (totalCopias == 1 ? " cópia no total" : " cópias no total"), false);
        copias.definir(String.valueOf(disponiveis), "de " + totalCopias + " cópias", false);
        emprestados.definir(String.valueOf(abertos), "com " + d.leitores.stream().filter(l -> d.emprestimosAbertos(l) > 0).count() + " leitores", false);
        atrasados.definir(String.valueOf(atrasos.size()), atrasos.isEmpty() ? "tudo em dia" : "precisam de cobrança", !atrasos.isEmpty());
        reservas.definir(String.valueOf(reservasAbertas), prontas + " pronta(s) para retirar", false);

        List<Object[]> linhasAtraso = new ArrayList<>();
        for (Emprestimo e : atrasos) {
            Obra o = d.obraDaCopia(e.getCopia());
            long dias = ChronoUnit.DAYS.between(e.getDataPrevista(), hoje);
            linhasAtraso.add(new Object[]{e.getId(), e.getLeitor() == null ? "" : e.getLeitor().getNome(),
                    o == null ? "" : o.getTitulo(), e.getDataPrevista(),
                    new Badge(Texto.dias(dias), Tema.TipoBadge.PERIGO)});
        }
        tabelaAtrasos.definirLinhas(linhasAtraso);

        List<Object[]> linhasProntas = new ArrayList<>();
        for (Reserva r : d.reservas) {
            if (r.getStatus() == StatusReserva.PRONTA) {
                linhasProntas.add(new Object[]{r.getId(), r.getLeitor() == null ? "" : r.getLeitor().getNome(),
                        r.getObra() == null ? "" : r.getObra().getTitulo(),
                        r.getCopia() == null ? "" : r.getCopia().getCodigoTombamento()});
            }
        }
        tabelaProntas.definirLinhas(linhasProntas);

        vitrine.removeAll();
        for (Obra o : d.obras) {
            vitrine.add(new CartaoObra(o));
        }
        subtituloVitrine.setText(d.obras.size() + (d.obras.size() == 1 ? " obra" : " obras"));
        vitrine.revalidate();
        vitrine.repaint();
    }

    // ---------- componentes internos ----------
    private static final class Indicador extends Cartao {
        private final Rotulo valor = new Rotulo("0", Rotulo.Estilo.VALOR);
        private final Rotulo detalhe = new Rotulo(" ", Rotulo.Estilo.SUAVE);

        Indicador(String titulo) {
            super(new BorderLayout(0, 4), 18);
            add(new Rotulo(titulo, Rotulo.Estilo.CAMPO), BorderLayout.NORTH);
            add(valor, BorderLayout.CENTER);
            add(detalhe, BorderLayout.SOUTH);
        }

        void definir(String v, String d, boolean alerta) {
            valor.setText(v);
            detalhe.setText(d);
            valor.setForeground(alerta ? Tema.perigo() : Tema.textoForte());
        }
    }

    private final class CartaoObra extends JPanel {
        CartaoObra(Obra obra) {
            super(new BorderLayout(0, 6));
            setOpaque(false);
            JLabel capa = new JLabel();
            // A imagem carrega em segundo plano: quando termina, o mesmo rótulo troca o desenho provisório pela capa.
            Runnable[] carregar = new Runnable[1];
            carregar[0] = () -> capa.setIcon(CapaCache.obter(obra.getCaminhoCapa(), obra.getTitulo(), 150, 214, carregar[0]));
            carregar[0].run();
            capa.setHorizontalAlignment(SwingConstants.LEFT);
            capa.setVerticalAlignment(SwingConstants.TOP);
            JLabel titulo = new JLabel(obra.getTitulo());
            titulo.setFont(titulo.getFont().deriveFont(java.awt.Font.BOLD, 13f));
            titulo.setForeground(Tema.textoForte());
            long disp = obra.getCopias().stream().filter(c -> c.getStatus() == StatusCopia.DISPONIVEL).count();
            Pilula estado = obra.getCopias().isEmpty()
                    ? new Pilula("Sem cópias", Tema.TipoBadge.NEUTRO)
                    : disp > 0 ? new Pilula(disp + (disp == 1 ? " disponível" : " disponíveis"), Tema.TipoBadge.SUCESSO)
                    : new Pilula("Indisponível", Tema.TipoBadge.AVISO);
            JPanel baixo = new JPanel(new BorderLayout(0, 4));
            baixo.setOpaque(false);
            baixo.add(titulo, BorderLayout.NORTH);
            JPanel linhaEstado = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
            linhaEstado.setOpaque(false);
            linhaEstado.add(estado);
            baixo.add(linhaEstado, BorderLayout.CENTER);
            add(capa, BorderLayout.NORTH);
            add(baixo, BorderLayout.CENTER);
            setToolTipText(obra.getTitulo() + " (" + obra.getAutor() + ")");
        }
    }

    /** Distribui os cartões em linhas conforme a largura disponível. */
    private static final class GradeLayout implements LayoutManager {
        private final int larguraCelula;
        private final int alturaCelula;
        private final int espaco;

        GradeLayout(int larguraCelula, int alturaCelula, int espaco) {
            this.larguraCelula = larguraCelula;
            this.alturaCelula = alturaCelula;
            this.espaco = espaco;
        }

        private int colunas(int largura) {
            return Math.max(1, (largura + espaco) / (larguraCelula + espaco));
        }

        @Override
        public Dimension preferredLayoutSize(Container pai) {
            int largura = pai.getWidth() > 0 ? pai.getWidth() : 900;
            int n = pai.getComponentCount();
            int linhas = (int) Math.ceil(n / (double) colunas(largura));
            return new Dimension(largura, Math.max(0, linhas * (alturaCelula + espaco) - espaco));
        }

        @Override
        public Dimension minimumLayoutSize(Container pai) {
            return new Dimension(larguraCelula, alturaCelula);
        }

        @Override
        public void layoutContainer(Container pai) {
            int cols = colunas(pai.getWidth());
            for (int i = 0; i < pai.getComponentCount(); i++) {
                int x = (i % cols) * (larguraCelula + espaco);
                int y = (i / cols) * (alturaCelula + espaco);
                pai.getComponent(i).setBounds(x, y, larguraCelula, alturaCelula);
            }
        }

        @Override
        public void addLayoutComponent(String nome, Component c) {
        }

        @Override
        public void removeLayoutComponent(Component c) {
        }
    }

    /** Painel que acompanha a largura da janela dentro do JScrollPane. */
    private static final class PainelRolavel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientacao, int direcao) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientacao, int direcao) {
            return 200;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
