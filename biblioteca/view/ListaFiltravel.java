package br.com.biblioteca.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Lista com campo de busca, usada nos diálogos para escolher leitor, cópia ou obra. */
public class ListaFiltravel<T> extends JPanel {
    private final JTextField busca;
    private final DefaultListModel<T> modelo = new DefaultListModel<>();
    private final JList<T> lista = new JList<>(modelo);
    private final JLabel contagem = new Rotulo("", Rotulo.Estilo.SUAVE);
    private final Function<T, String> titulo;
    private final Function<T, String> detalhe;
    private List<T> itens = new ArrayList<>();
    private Predicate<T> filtroExtra = t -> true;
    private Consumer<T> aoSelecionar = t -> {
    };

    public ListaFiltravel(String placeholder, Function<T, String> titulo, Function<T, String> detalhe) {
        super(new BorderLayout(0, 8));
        this.titulo = titulo;
        this.detalhe = detalhe;
        setOpaque(false);

        busca = Componentes.campoBusca(placeholder);
        busca.setPreferredSize(new Dimension(100, 38));
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrar();
            }
        });

        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setCellRenderer(new Renderizador());
        lista.setFixedCellHeight(52);
        lista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aoSelecionar.accept(lista.getSelectedValue());
            }
        });

        JScrollPane rolagem = Componentes.rolagem(lista);
        rolagem.setBorder(BorderFactory.createLineBorder(Tema.borda()));
        add(busca, BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);
        add(contagem, BorderLayout.SOUTH);
    }

    public void definirItens(List<T> novos) {
        this.itens = new ArrayList<>(novos);
        filtrar();
    }

    public void setFiltroExtra(Predicate<T> filtro) {
        this.filtroExtra = filtro == null ? t -> true : filtro;
        filtrar();
    }

    public T getSelecionado() {
        return lista.getSelectedValue();
    }

    public void aoSelecionar(Consumer<T> acao) {
        this.aoSelecionar = acao;
    }

    public JTextField campoBusca() {
        return busca;
    }

    private void filtrar() {
        T anterior = lista.getSelectedValue();
        String[] termos = Texto.normalizar(busca.getText()).split("\\s+");
        modelo.clear();
        for (T t : itens) {
            if (!filtroExtra.test(t)) {
                continue;
            }
            String texto = Texto.normalizar(titulo.apply(t) + " " + detalhe.apply(t));
            boolean ok = true;
            for (String termo : termos) {
                if (!termo.isEmpty() && !texto.contains(termo)) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                modelo.addElement(t);
            }
        }
        if (anterior != null && modelo.contains(anterior)) {
            lista.setSelectedValue(anterior, true);
        } else if (anterior != null) {
            aoSelecionar.accept(null);
        }
        contagem.setText(modelo.size() == 1 ? "1 resultado" : modelo.size() + " resultados");
    }

    private final class Renderizador extends JPanel implements ListCellRenderer<T> {
        private final JLabel linha1 = new JLabel();
        private final JLabel linha2 = new JLabel();

        Renderizador() {
            super(new BorderLayout(0, 2));
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            add(linha1, BorderLayout.NORTH);
            add(linha2, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends T> l, T valor, int indice,
                                                      boolean selecionado, boolean foco) {
            linha1.setText(titulo.apply(valor));
            linha2.setText(detalhe.apply(valor));
            linha1.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
            linha2.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
            Color fundo = selecionado ? l.getSelectionBackground() : l.getBackground();
            Color forte = selecionado ? l.getSelectionForeground() : Tema.textoForte();
            Color suave = selecionado ? l.getSelectionForeground() : Tema.textoSuave();
            setBackground(fundo);
            linha1.setForeground(forte);
            linha2.setForeground(suave);
            return this;
        }
    }
}
