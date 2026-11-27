package br.com.biblioteca.view;

import javax.swing.JLabel;
import java.awt.Font;

/** Rótulo com estilos de tipografia que se adaptam ao tema claro e escuro. */
public class Rotulo extends JLabel {
    public enum Estilo { TITULO, SUBTITULO, SECAO, CAMPO, SUAVE, VALOR }

    private Estilo estilo;

    public Rotulo(String texto, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        aplicar();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (estilo != null) {
            aplicar();
        }
    }

    private void aplicar() {
        Font base = new JLabel().getFont();
        switch (estilo) {
            case TITULO -> {
                setFont(base.deriveFont(Font.BOLD, 26f));
                setForeground(Tema.textoForte());
            }
            case VALOR -> {
                setFont(base.deriveFont(Font.BOLD, 30f));
                setForeground(Tema.textoForte());
            }
            case SECAO -> {
                setFont(base.deriveFont(Font.BOLD, 16f));
                setForeground(Tema.textoForte());
            }
            case SUBTITULO -> {
                setFont(base.deriveFont(Font.PLAIN, 14f));
                setForeground(Tema.textoSuave());
            }
            case CAMPO -> {
                setFont(base.deriveFont(Font.BOLD, 12f));
                setForeground(Tema.textoSuave());
            }
            case SUAVE -> {
                setFont(base.deriveFont(Font.PLAIN, 13f));
                setForeground(Tema.textoSuave());
            }
        }
    }
}
