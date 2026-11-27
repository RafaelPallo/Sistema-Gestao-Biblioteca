package br.com.biblioteca.view;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.UIManager;
import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Aviso temporário no rodapé da janela. */
final class Toasts {
    private final JRootPane raiz;
    private Pilula atual;
    private Timer relogio;

    Toasts(JRootPane raiz) {
        this.raiz = raiz;
    }

    void mostrar(String mensagem, Tema.TipoBadge tipo) {
        remover();
        atual = new Pilula(mensagem, tipo);
        Dimension d = atual.getPreferredSize();
        JLayeredPane camadas = raiz.getLayeredPane();
        atual.setBounds((camadas.getWidth() - d.width) / 2, camadas.getHeight() - d.height - 28, d.width, d.height);
        camadas.add(atual, JLayeredPane.POPUP_LAYER);
        camadas.repaint();
        relogio = new Timer(3200, e -> remover());
        relogio.setRepeats(false);
        relogio.start();
    }

    private void remover() {
        if (relogio != null) {
            relogio.stop();
        }
        if (atual != null) {
            JLayeredPane camadas = raiz.getLayeredPane();
            camadas.remove(atual);
            camadas.repaint();
            atual = null;
        }
    }

    private static final class Pilula extends JComponent {
        private final String texto;
        private final Tema.TipoBadge tipo;

        Pilula(String texto, Tema.TipoBadge tipo) {
            this.texto = texto;
            this.tipo = tipo;
            // Este componente ainda não tem pai nem UI, então getFont() seria nulo: parte da fonte padrão dos rótulos.
            Font base = UIManager.getFont("Label.font");
            if (base == null) {
                base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
            }
            setFont(base.deriveFont(Font.BOLD, 14f));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(texto) + 48, 44);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Tema.badgeFundo(tipo));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(Tema.badgeTexto(tipo));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(texto, 24, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
