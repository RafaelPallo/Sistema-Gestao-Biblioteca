package br.com.biblioteca.view;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Etiqueta arredondada colorida (status). */
public class Pilula extends JLabel {
    private Tema.TipoBadge tipo = Tema.TipoBadge.NEUTRO;

    public Pilula() {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
    }

    public Pilula(String texto, Tema.TipoBadge tipo) {
        this();
        definir(texto, tipo);
    }

    public void definir(String texto, Tema.TipoBadge tipo) {
        this.tipo = tipo;
        setText(texto);
        setFont(getFont().deriveFont(Font.BOLD, 12f));
        setForeground(Tema.badgeTexto(tipo));
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (tipo != null) {
            setForeground(Tema.badgeTexto(tipo));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.badgeFundo(tipo));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
