package br.com.biblioteca.view;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.CardLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tabela com busca, filtro extra, ordenação por coluna e mensagem de "nada por aqui".
 * A coluna 0 do modelo guarda o ID do registro e fica oculta.
 */
public class TabelaDados {
    private final DefaultTableModel modelo;
    private final Tabela tabela;
    private final TableRowSorter<DefaultTableModel> ordenador;
    private final JPanel raiz = new JPanel(new CardLayout());
    private final JLabel vazio = new JLabel("", SwingConstants.CENTER);
    private String busca = "";
    private Predicate<Object[]> filtroExtra = linha -> true;
    private String mensagemSemDados = "Nada cadastrado ainda.";

    /** @param colunas nomes das colunas visíveis; @param tipos classes das colunas visíveis (Badge.class para pílulas) */
    public TabelaDados(String[] colunas, Class<?>[] tipos) {
        String[] todas = new String[colunas.length + 1];
        todas[0] = "id";
        System.arraycopy(colunas, 0, todas, 1, colunas.length);
        modelo = new DefaultTableModel(todas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coluna) {
                return coluna == 0 ? Integer.class : tipos[coluna - 1];
            }
        };
        tabela = new Tabela(modelo);
        tabela.setDefaultRenderer(Badge.class, new BadgeRenderer());
        tabela.setDefaultRenderer(LocalDate.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setText(valor instanceof LocalDate d ? Texto.data(d) : "");
            }
        });
        tabela.setDefaultRenderer(Double.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setText(valor instanceof Double d && d > 0 ? Texto.moeda(d) : "-");
                setHorizontalAlignment(SwingConstants.RIGHT);
            }
        });
        tabela.removeColumn(tabela.getColumnModel().getColumn(0));
        ordenador = new TableRowSorter<>(modelo);
        tabela.setRowSorter(ordenador);

        JScrollPane rolagem = Componentes.rolagem(tabela);
        vazio.setForeground(Tema.textoSuave());
        raiz.setOpaque(false);
        raiz.add(rolagem, "tabela");
        raiz.add(vazio, "vazio");
    }

    public JComponent componente() {
        return raiz;
    }

    public Tabela tabela() {
        return tabela;
    }

    public void definirLarguras(int... larguras) {
        for (int i = 0; i < larguras.length && i < tabela.getColumnModel().getColumnCount(); i++) {
            if (larguras[i] > 0) {
                tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
            }
        }
    }

    public void setMensagemSemDados(String mensagem) {
        this.mensagemSemDados = mensagem;
        atualizarVazio();
    }

    /** Substitui as linhas mantendo a seleção (pelo ID). Cada linha começa pelo ID do registro. */
    public void definirLinhas(List<Object[]> linhas) {
        Integer selecionado = idSelecionado();
        modelo.setRowCount(0);
        for (Object[] l : linhas) {
            modelo.addRow(l);
        }
        reaplicarFiltro();
        if (selecionado != null) {
            selecionar(selecionado);
        }
    }

    public void setBusca(String texto) {
        this.busca = Texto.normalizar(texto);
        reaplicarFiltro();
    }

    /** Filtro adicional (por exemplo, "só atrasados"). Recebe a linha completa, com o ID na posição 0. */
    public void setFiltroExtra(Predicate<Object[]> filtro) {
        this.filtroExtra = filtro == null ? l -> true : filtro;
        reaplicarFiltro();
    }

    public Integer idSelecionado() {
        int visual = tabela.getSelectedRow();
        if (visual < 0) {
            return null;
        }
        return (Integer) modelo.getValueAt(tabela.convertRowIndexToModel(visual), 0);
    }

    public void selecionar(int id) {
        for (int i = 0; i < tabela.getRowCount(); i++) {
            if ((Integer) modelo.getValueAt(tabela.convertRowIndexToModel(i), 0) == id) {
                tabela.setRowSelectionInterval(i, i);
                tabela.scrollRectToVisible(tabela.getCellRect(i, 0, true));
                return;
            }
        }
        tabela.clearSelection();
    }

    public void aoSelecionar(Runnable acao) {
        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                acao.run();
            }
        });
    }

    public void aoDuploClique(Runnable acao) {
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.rowAtPoint(e.getPoint()) >= 0) {
                    acao.run();
                }
            }
        });
    }

    private void reaplicarFiltro() {
        String[] termos = busca.isEmpty() ? new String[0] : busca.split("\\s+");
        ordenador.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entrada) {
                Object[] valores = new Object[entrada.getValueCount()];
                StringBuilder texto = new StringBuilder();
                for (int i = 0; i < valores.length; i++) {
                    valores[i] = entrada.getValue(i);
                    if (i > 0 && valores[i] != null) {
                        texto.append(' ').append(valores[i]);
                    }
                }
                if (!filtroExtra.test(valores)) {
                    return false;
                }
                String normalizado = Texto.normalizar(texto.toString());
                for (String termo : termos) {
                    if (!normalizado.contains(termo)) {
                        return false;
                    }
                }
                return true;
            }
        });
        atualizarVazio();
    }

    private void atualizarVazio() {
        boolean semLinhas = tabela.getRowCount() == 0;
        if (semLinhas) {
            vazio.setText(modelo.getRowCount() == 0 ? mensagemSemDados : "Nenhum resultado para os filtros aplicados.");
        }
        ((CardLayout) raiz.getLayout()).show(raiz, semLinhas ? "vazio" : "tabela");
    }
}
