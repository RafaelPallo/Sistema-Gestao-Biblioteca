package br.com.biblioteca.view;

import br.com.biblioteca.dao.CopiaDAO;
import br.com.biblioteca.dao.ObraDAO;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.StatusCopia;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** Acervo: lista de obras à esquerda, detalhes e cópias da obra selecionada à direita. */
public class PainelAcervo extends JPanel implements Recarregavel {
    private final Runnable aoMudar;
    private final ObraDAO obraDAO = new ObraDAO();
    private final CopiaDAO copiaDAO = new CopiaDAO();
    private Dados dados;

    private final TabelaDados tabelaObras = new TabelaDados(
            new String[]{"Título", "Autor", "Tipo", "Disponíveis"},
            new Class<?>[]{String.class, String.class, String.class, Badge.class});
    private final TabelaDados tabelaCopias = new TabelaDados(
            new String[]{"Tombamento", "Situação"}, new Class<?>[]{String.class, Badge.class});
    private final JComboBox<String> filtroTipo = new JComboBox<>(new String[]{"Todos os tipos", "Livros", "Periódicos"});

    private final JPanel detalhe = new JPanel(new CardLayout());
    private final JLabel capa = new JLabel();
    private final Rotulo tituloObra = new Rotulo(" ", Rotulo.Estilo.SECAO);
    private final Rotulo autorObra = new Rotulo(" ", Rotulo.Estilo.SUBTITULO);
    private final Rotulo metaObra = new Rotulo(" ", Rotulo.Estilo.SUAVE);
    private final JButton editarObra = Componentes.botaoSecundario("Editar obra");
    private final JButton excluirObra = Componentes.botaoPerigo("Excluir");
    private final JButton novaCopia = Componentes.botaoSecundario("+ Cópia");
    private final JButton editarCopia = Componentes.botaoSecundario("Editar");
    private final JButton excluirCopia = Componentes.botaoPerigo("Excluir");

    public PainelAcervo(Runnable aoMudar) {
        super(new BorderLayout());
        this.aoMudar = aoMudar;
        setOpaque(false);

        JButton nova = Componentes.botaoPrimario("+ Nova obra");
        nova.addActionListener(e -> abrirFormularioObra(null));
        add(Componentes.cabecalho("Acervo", "Obras cadastradas e suas cópias", nova), BorderLayout.NORTH);

        // ---- esquerda: busca + tabela de obras
        JTextField busca = Componentes.campoBusca("Buscar por título, autor ou tipo");
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                tabelaObras.setBusca(busca.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                tabelaObras.setBusca(busca.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                tabelaObras.setBusca(busca.getText());
            }
        });
        filtroTipo.addActionListener(e -> aplicarFiltroTipo());
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barra.setOpaque(false);
        barra.add(busca);
        barra.add(filtroTipo);

        tabelaObras.setMensagemSemDados("Nenhuma obra cadastrada ainda. Use \"+ Nova obra\".");
        tabelaObras.definirLarguras(220, 150, 90, 100);
        Cartao cartaoTabela = new Cartao(new BorderLayout(), 6);
        cartaoTabela.add(tabelaObras.componente(), BorderLayout.CENTER);
        JPanel esquerda = new JPanel(new BorderLayout(0, 14));
        esquerda.setOpaque(false);
        esquerda.add(barra, BorderLayout.NORTH);
        esquerda.add(cartaoTabela, BorderLayout.CENTER);

        // ---- direita: detalhes
        Cartao cartaoDetalhe = new Cartao(new BorderLayout(), 20);
        cartaoDetalhe.setPreferredSize(new Dimension(440, 100));
        JLabel vazio = new Rotulo("Selecione uma obra para ver os detalhes e as cópias.", Rotulo.Estilo.SUAVE);
        vazio.setHorizontalAlignment(SwingConstants.CENTER);
        detalhe.setOpaque(false);
        detalhe.add(vazio, "vazio");
        detalhe.add(montarDetalhe(), "obra");
        cartaoDetalhe.add(detalhe, BorderLayout.CENTER);

        JPanel centro = new JPanel(new BorderLayout(16, 0));
        centro.setOpaque(false);
        centro.add(esquerda, BorderLayout.CENTER);
        centro.add(cartaoDetalhe, BorderLayout.EAST);
        add(centro, BorderLayout.CENTER);

        tabelaObras.aoSelecionar(this::mostrarDetalhe);
        tabelaObras.aoDuploClique(() -> {
            Obra o = obraSelecionada();
            if (o != null) {
                abrirFormularioObra(o);
            }
        });
        tabelaCopias.aoSelecionar(this::atualizarBotoesCopia);
        tabelaCopias.aoDuploClique(this::editarCopia);
        aplicarFiltroTipo();
    }

    private JPanel montarDetalhe() {
        JPanel textos = new JPanel(new BorderLayout(0, 4));
        textos.setOpaque(false);
        JPanel topo = new JPanel(new BorderLayout(0, 2));
        topo.setOpaque(false);
        topo.add(tituloObra, BorderLayout.NORTH);
        topo.add(autorObra, BorderLayout.CENTER);
        topo.add(metaObra, BorderLayout.SOUTH);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acoes.setOpaque(false);
        acoes.add(editarObra);
        acoes.add(excluirObra);
        textos.add(topo, BorderLayout.NORTH);

        capa.setVerticalAlignment(SwingConstants.TOP);
        JPanel cabecalho = new JPanel(new BorderLayout(18, 0));
        cabecalho.setOpaque(false);
        cabecalho.add(capa, BorderLayout.WEST);
        cabecalho.add(textos, BorderLayout.CENTER);

        JPanel tituloCopias = new JPanel(new BorderLayout());
        tituloCopias.setOpaque(false);
        tituloCopias.add(new Rotulo("Cópias", Rotulo.Estilo.SECAO), BorderLayout.WEST);
        JPanel acoesCopia = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acoesCopia.setOpaque(false);
        acoesCopia.add(excluirCopia);
        acoesCopia.add(editarCopia);
        acoesCopia.add(novaCopia);
        tituloCopias.add(acoesCopia, BorderLayout.EAST);

        tabelaCopias.setMensagemSemDados("Esta obra ainda não tem cópias.");
        JPanel copias = new JPanel(new BorderLayout(0, 10));
        copias.setOpaque(false);
        copias.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        copias.add(tituloCopias, BorderLayout.NORTH);
        copias.add(tabelaCopias.componente(), BorderLayout.CENTER);

        JPanel norte = new JPanel(new BorderLayout(0, 12));
        norte.setOpaque(false);
        norte.add(cabecalho, BorderLayout.NORTH);
        norte.add(acoes, BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(norte, BorderLayout.NORTH);
        p.add(copias, BorderLayout.CENTER);

        editarObra.addActionListener(e -> {
            Obra o = obraSelecionada();
            if (o != null) {
                abrirFormularioObra(o);
            }
        });
        excluirObra.addActionListener(e -> excluirObra());
        novaCopia.addActionListener(e -> novaCopia());
        editarCopia.addActionListener(e -> editarCopia());
        excluirCopia.addActionListener(e -> excluirCopia());
        return p;
    }

    private void aplicarFiltroTipo() {
        String escolha = (String) filtroTipo.getSelectedItem();
        tabelaObras.setFiltroExtra(linha -> {
            String tipo = String.valueOf(linha[3]);
            return escolha == null || escolha.startsWith("Todos")
                    || ("Livros".equals(escolha) && tipo.equals("Livro"))
                    || ("Periódicos".equals(escolha) && tipo.equals("Periódico"));
        });
    }

    @Override
    public void atualizar(Dados d) {
        this.dados = d;
        List<Object[]> linhas = new ArrayList<>();
        for (Obra o : d.obras) {
            long disp = o.getCopias().stream().filter(c -> c.getStatus() == StatusCopia.DISPONIVEL).count();
            int total = o.getCopias().size();
            Badge disponibilidade = total == 0 ? new Badge("Sem cópias", Tema.TipoBadge.NEUTRO)
                    : new Badge(disp + " de " + total, disp > 0 ? Tema.TipoBadge.SUCESSO : Tema.TipoBadge.AVISO);
            linhas.add(new Object[]{o.getId(), o.getTitulo(), o.getAutor(),
                    "PERIODICO".equals(o.getTipoObra()) ? "Periódico" : "Livro", disponibilidade});
        }
        tabelaObras.definirLinhas(linhas);
        mostrarDetalhe();
    }

    private Obra obraSelecionada() {
        Integer id = tabelaObras.idSelecionado();
        if (id == null || dados == null) {
            return null;
        }
        return dados.obras.stream().filter(o -> o.getId().equals(id)).findFirst().orElse(null);
    }

    private Copia copiaSelecionada() {
        Obra o = obraSelecionada();
        Integer id = tabelaCopias.idSelecionado();
        if (o == null || id == null) {
            return null;
        }
        return o.getCopias().stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null);
    }

    private void mostrarDetalhe() {
        Obra o = obraSelecionada();
        CardLayout cartas = (CardLayout) detalhe.getLayout();
        if (o == null) {
            cartas.show(detalhe, "vazio");
            return;
        }
        tituloObra.setText("<html><body style='width:180px'>" + escapar(o.getTitulo()) + "</body></html>");
        autorObra.setText(o.getAutor());
        String tipo = "PERIODICO".equals(o.getTipoObra()) ? "Periódico" : "Livro";
        StringBuilder meta = new StringBuilder(tipo);
        if (o.getEdicao() != null && !o.getEdicao().isBlank()) {
            meta.append("  ·  ").append(o.getEdicao());
        }
        if (o.getIsbn() != null && !o.getIsbn().isBlank()) {
            meta.append("  ·  ISBN ").append(o.getIsbn());
        }
        metaObra.setText(meta.toString());
        capa.setIcon(CapaCache.obter(o.getCaminhoCapa(), o.getTitulo(), 130, 190, this::mostrarDetalhe));

        List<Object[]> linhas = new ArrayList<>();
        for (Copia c : o.getCopias()) {
            linhas.add(new Object[]{c.getId(), c.getCodigoTombamento(), badgeStatus(c.getStatus())});
        }
        tabelaCopias.definirLinhas(linhas);
        atualizarBotoesCopia();
        cartas.show(detalhe, "obra");
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static Badge badgeStatus(StatusCopia s) {
        return switch (s) {
            case DISPONIVEL -> new Badge(s.getRotulo(), Tema.TipoBadge.SUCESSO);
            case EMPRESTADA -> new Badge(s.getRotulo(), Tema.TipoBadge.AVISO);
            case RESERVADA -> new Badge(s.getRotulo(), Tema.TipoBadge.INFO);
            case DANIFICADA -> new Badge(s.getRotulo(), Tema.TipoBadge.PERIGO);
        };
    }

    private void atualizarBotoesCopia() {
        boolean tem = copiaSelecionada() != null;
        editarCopia.setEnabled(tem);
        excluirCopia.setEnabled(tem);
    }

    // ---------- ações ----------
    private void abrirFormularioObra(Obra existente) {
        ObraDialogo dialogo = new ObraDialogo(SwingUtilities.getWindowAncestor(this), existente);
        if (dialogo.exibir()) {
            UiHelper.mostrarInfo(this, existente == null ? "Obra cadastrada. Agora adicione as cópias." : "Alterações salvas.");
            aoMudar.run();
            if (dialogo.getObraSalva() != null && dialogo.getObraSalva().getId() != null) {
                tabelaObras.selecionar(dialogo.getObraSalva().getId());
            }
        }
    }

    private void excluirObra() {
        Obra o = obraSelecionada();
        if (o == null) {
            return;
        }
        if (!UiHelper.confirmar(this, "Excluir obra", "Excluir \"" + o.getTitulo()
                + "\" e todas as suas cópias? Esta ação não pode ser desfeita.", "Excluir")) {
            return;
        }
        try {
            obraDAO.excluir(o.getId());
            UiHelper.mostrarInfo(this, "Obra excluída.");
            aoMudar.run();
        } catch (Exception ex) {
            UiHelper.tratarExcecao(this, ex);
        }
    }

    private void novaCopia() {
        Obra o = obraSelecionada();
        if (o != null && new CopiaDialogo(SwingUtilities.getWindowAncestor(this), o, null).exibir()) {
            UiHelper.mostrarInfo(this, "Cópia cadastrada.");
            aoMudar.run();
        }
    }

    private void editarCopia() {
        Obra o = obraSelecionada();
        Copia c = copiaSelecionada();
        if (o != null && c != null && new CopiaDialogo(SwingUtilities.getWindowAncestor(this), o, c).exibir()) {
            UiHelper.mostrarInfo(this, "Cópia atualizada.");
            aoMudar.run();
        }
    }

    private void excluirCopia() {
        Copia c = copiaSelecionada();
        if (c == null) {
            return;
        }
        if (!UiHelper.confirmar(this, "Excluir cópia", "Excluir a cópia " + c.getCodigoTombamento() + "?", "Excluir")) {
            return;
        }
        try {
            copiaDAO.excluir(c.getId());
            UiHelper.mostrarInfo(this, "Cópia excluída.");
            aoMudar.run();
        } catch (Exception ex) {
            UiHelper.tratarExcecao(this, ex);
        }
    }
}
