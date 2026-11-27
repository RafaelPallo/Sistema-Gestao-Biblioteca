package br.com.biblioteca.view;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Painel com fundo de "cartão" (cantos arredondados e borda sutil) que acompanha o tema. */
public class Cartao extends JPanel {
    public Cartao(LayoutManager layout, int margem) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(margem, margem, margem, margem));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.superficie());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g2.setColor(Tema.borda());
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g2.dispose();
        super.paintComponent(g);
    }
}
