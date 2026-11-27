package br.com.biblioteca.view;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Fábrica dos componentes com o visual padrão do sistema. */
public final class Componentes {
    private Componentes() {
    }

    // ---------- botões ----------
    private static class Botao extends JButton {
        private final boolean primario;
        private final boolean perigo;

        Botao(String texto, boolean primario, boolean perigo) {
            super(texto);
            this.primario = primario;
            this.perigo = perigo;
            setFocusPainted(false);
            setMargin(new Insets(8, 18, 8, 18));
            setFont(getFont().deriveFont(Font.BOLD, 13f));
            aplicarCores();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setFocusPainted(false);
            aplicarCores();
        }

        private void aplicarCores() {
            if (primario) {
                setBackground(Tema.accent());
                setForeground(Color.WHITE);
            } else if (perigo) {
                setForeground(Tema.perigo());
            }
        }
    }

    public static JButton botaoPrimario(String texto) {
        return new Botao(texto, true, false);
    }

    public static JButton botaoSecundario(String texto) {
        return new Botao(texto, false, false);
    }

    public static JButton botaoPerigo(String texto) {
        return new Botao(texto, false, true);
    }

    // ---------- campos ----------
    public static JTextField campoBusca(String placeholder) {
        JTextField campo = new JTextField(22);
        campo.putClientProperty("JTextField.placeholderText", placeholder);
        campo.putClientProperty("JTextField.showClearButton", true);
        campo.putClientProperty("JTextField.leadingIcon", new IconeLupa());
        campo.setPreferredSize(new Dimension(300, 38));
        return campo;
    }

    public static JTextField campo(String placeholder) {
        JTextField campo = new JTextField(24);
        if (placeholder != null) {
            campo.putClientProperty("JTextField.placeholderText", placeholder);
        }
        campo.setPreferredSize(new Dimension(260, 36));
        return campo;
    }

    // ---------- estrutura ----------
    public static JPanel cabecalho(String titulo, String subtitulo, JComponent direita) {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        JPanel textos = new JPanel(new BorderLayout(0, 2));
        textos.setOpaque(false);
        textos.add(new Rotulo(titulo, Rotulo.Estilo.TITULO), BorderLayout.NORTH);
        if (subtitulo != null) {
            textos.add(new Rotulo(subtitulo, Rotulo.Estilo.SUBTITULO), BorderLayout.CENTER);
        }
        p.add(textos, BorderLayout.CENTER);
        if (direita != null) {
            p.add(direita, BorderLayout.EAST);
        }
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        return p;
    }

    public static JScrollPane rolagem(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    // ---------- ícone de busca desenhado em código ----------
    private static final class IconeLupa implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Tema.textoSuave());
            g2.setStroke(new java.awt.BasicStroke(1.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Double(x + 2, y + 2, 8, 8));
            g2.draw(new Line2D.Double(x + 9, y + 9, x + 13, y + 13));
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}
