package br.com.biblioteca.view;

import br.com.biblioteca.dao.ConexaoSQLite;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.prefs.Preferences;

/** Janela principal: menu lateral e as telas do sistema. */
public class BibliotecaApp extends JFrame {
    private static final Preferences PREFS = Preferences.userNodeForPackage(BibliotecaApp.class);

    private final CardLayout cartas = new CardLayout();
    private final JPanel area = new JPanel(cartas);
    private final PainelInicio inicio = new PainelInicio();
    private final PainelAcervo acervo = new PainelAcervo(this::recarregar);
    private final PainelCirculacao circulacao = new PainelCirculacao(this::recarregar);
    private final PainelPessoas pessoas = new PainelPessoas(this::recarregar);
    private final Map<String, ItemMenu> menu = new LinkedHashMap<>();
    private final ItemMenu botaoTema = new ItemMenu("", false);

    public BibliotecaApp() {
        super("Sistema de Biblioteca");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setSize(1360, 820);
        setLocationRelativeTo(null);
        UiHelper.registrarToasts(new Toasts(getRootPane()));

        area.setBorder(BorderFactory.createEmptyBorder(26, 30, 22, 30));
        area.add(inicio, "inicio");
        area.add(acervo, "acervo");
        area.add(circulacao, "circulacao");
        area.add(pessoas, "pessoas");

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(montarBarraLateral(), BorderLayout.WEST);
        raiz.add(area, BorderLayout.CENTER);
        setContentPane(raiz);

        atalhos();
        ir("inicio");
        recarregar();
    }

    /** Recarrega os dados do banco e atualiza todas as telas. */
    public void recarregar() {
        try {
            Dados d = Dados.carregar();
            inicio.atualizar(d);
            acervo.atualizar(d);
            circulacao.atualizar(d);
            pessoas.atualizar(d);
        } catch (Exception ex) {
            UiHelper.tratarExcecao(this, ex);
        }
    }

    private void ir(String pagina) {
        cartas.show(area, pagina);
        ItemMenu item = menu.get(pagina);
        if (item != null) {
            item.setSelected(true);
        }
    }

    private void atalhos() {
        String[] paginas = {"inicio", "acervo", "circulacao", "pessoas"};
        for (int i = 0; i < paginas.length; i++) {
            String pagina = paginas[i];
            JComponent raiz = getRootPane();
            raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK), "ir-" + pagina);
            raiz.getActionMap().put("ir-" + pagina, new javax.swing.AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    ir(pagina);
                }
            });
        }
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "recarregar");
        getRootPane().getActionMap().put("recarregar", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                recarregar();
            }
        });
    }

    // ---------- menu lateral ----------
    private JPanel montarBarraLateral() {
        JPanel barra = new JPanel();
        barra.setLayout(new BoxLayout(barra, BoxLayout.Y_AXIS));
        barra.setBackground(Tema.barraLateral());
        barra.setBorder(BorderFactory.createEmptyBorder(24, 16, 20, 16));
        barra.setPreferredSize(new Dimension(236, 100));

        JPanel marca = new Marca();
        marca.setAlignmentX(0f);
        barra.add(marca);
        barra.add(Box.createVerticalStrut(28));

        ButtonGroup grupo = new ButtonGroup();
        String[][] itens = {{"inicio", "Início"}, {"acervo", "Acervo"}, {"circulacao", "Circulação"}, {"pessoas", "Pessoas"}};
        for (String[] item : itens) {
            ItemMenu b = new ItemMenu(item[1], true);
            b.addActionListener(e -> ir(item[0]));
            grupo.add(b);
            menu.put(item[0], b);
            b.setAlignmentX(0f);
            barra.add(b);
            barra.add(Box.createVerticalStrut(4));
        }

        barra.add(Box.createVerticalGlue());
        atualizarTextoTema();
        botaoTema.addActionListener(e -> alternarTema());
        botaoTema.setAlignmentX(0f);
        barra.add(botaoTema);
        barra.add(Box.createVerticalStrut(10));
        JLabel dica = new JLabel("Ctrl+1 a 4 troca de tela  ·  F5 atualiza");
        dica.setForeground(new Color(0x6B7280));
        dica.setFont(dica.getFont().deriveFont(11f));
        dica.setAlignmentX(0f);
        barra.add(dica);
        return barra;
    }

    private void alternarTema() {
        boolean escuro = !Tema.isEscuro();
        Tema.aplicar(escuro, true);
        PREFS.putBoolean("escuro", escuro);
        atualizarTextoTema();
        SwingUtilities.updateComponentTreeUI(this);
        recarregar();
    }

    private void atualizarTextoTema() {
        botaoTema.setText(Tema.isEscuro() ? "Usar tema claro" : "Usar tema escuro");
    }

    private static final class Marca extends JPanel {
        Marca() {
            setOpaque(false);
            setPreferredSize(new Dimension(200, 48));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font base = getFont() != null ? getFont() : javax.swing.UIManager.getFont("Label.font");
            if (base == null) {
                base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
            }
            g2.setColor(Tema.accent());
            g2.fillRoundRect(0, 4, 40, 40, 12, 12);
            g2.setColor(Color.WHITE);
            g2.setFont(base.deriveFont(Font.BOLD, 22f));
            g2.drawString("B", 12, 33);
            g2.setFont(base.deriveFont(Font.BOLD, 17f));
            g2.drawString("Biblioteca", 52, 22);
            g2.setColor(new Color(0x9CA3AF));
            g2.setFont(base.deriveFont(Font.PLAIN, 12f));
            g2.drawString("Gestão do acervo", 52, 39);
            g2.dispose();
        }
    }

    /** Botão do menu lateral desenhado à mão, igual em qualquer tema. */
    private static final class ItemMenu extends JToggleButton {
        private boolean sobre;
        private final boolean selecionavel;

        ItemMenu(String texto, boolean selecionavel) {
            super(texto);
            this.selecionavel = selecionavel;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setHorizontalAlignment(LEFT);
            setFont(getFont().deriveFont(Font.BOLD, 14f));
            setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 12));
            setPreferredSize(new Dimension(204, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    sobre = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    sobre = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean ativo = selecionavel && isSelected();
            if (ativo) {
                g2.setColor(Tema.accent());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            } else if (sobre) {
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            g2.dispose();
            setForeground(ativo ? Color.WHITE : new Color(0xD1D5DB));
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        // Rede de segurança: erro inesperado em qualquer tela vira uma mensagem, em vez de falhar em silêncio.
        Thread.setDefaultUncaughtExceptionHandler((thread, erro) -> {
            erro.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "Ocorreu um erro inesperado:\n" + erro + "\n\nSe a tela parecer desatualizada, pressione F5.",
                    "Erro inesperado", JOptionPane.ERROR_MESSAGE));
        });
        SwingUtilities.invokeLater(() -> {
            Tema.aplicar(PREFS.getBoolean("escuro", false), false);
            try {
                ConexaoSQLite.inicializarBanco();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "Não foi possível abrir o banco de dados:\n" + ex.getMessage(),
                        "Erro", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new BibliotecaApp().setVisible(true);
        });
    }
}
