package br.com.biblioteca.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;

/** Base dos formulários em janela: cabeçalho, mensagem de erro na própria janela e botões Cancelar/Confirmar. */
public abstract class Dialogo extends JDialog {
    private final JLabel erro = new JLabel();
    private final JButton botaoConfirmar;
    private boolean confirmado;

    protected Dialogo(Window dono, String titulo, String subtitulo, String textoConfirmar) {
        super(dono, titulo, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel cabecalho = new JPanel(new BorderLayout(0, 4));
        cabecalho.setBorder(BorderFactory.createEmptyBorder(22, 26, 8, 26));
        cabecalho.add(new Rotulo(titulo, Rotulo.Estilo.SECAO), BorderLayout.NORTH);
        if (subtitulo != null) {
            cabecalho.add(new Rotulo(subtitulo, Rotulo.Estilo.SUAVE), BorderLayout.CENTER);
        }

        erro.setForeground(Tema.perigo());
        erro.setVisible(false);
        erro.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JButton cancelar = Componentes.botaoSecundario("Cancelar");
        cancelar.addActionListener(e -> dispose());
        botaoConfirmar = Componentes.botaoPrimario(textoConfirmar);
        botaoConfirmar.addActionListener(e -> confirmar());

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(botaoConfirmar);

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBorder(BorderFactory.createEmptyBorder(8, 26, 20, 26));
        rodape.add(erro, BorderLayout.NORTH);
        rodape.add(botoes, BorderLayout.CENTER);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(cabecalho, BorderLayout.NORTH);
        getContentPane().add(rodape, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(botaoConfirmar);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Define o conteúdo do formulário. Deve ser chamado uma vez pela subclasse. */
    protected void montar(JComponent conteudo) {
        conteudo.setBorder(BorderFactory.createEmptyBorder(8, 26, 8, 26));
        getContentPane().add(conteudo, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Grava os dados. Qualquer exceção vira uma mensagem na própria janela, que continua aberta. */
    protected abstract void salvar() throws Exception;

    private void confirmar() {
        try {
            salvar();
            confirmado = true;
            dispose();
        } catch (Exception ex) {
            mostrarErro(UiHelper.mensagemDe(ex));
        }
    }

    protected void mostrarErro(String mensagem) {
        erro.setText("<html><body style='width:" + Math.max(300, getWidth() - 120) + "px'>" + mensagem + "</body></html>");
        erro.setVisible(true);
        pack();
    }

    /** Mostra a janela e informa se o usuário confirmou (true) ou cancelou (false). */
    public boolean exibir() {
        setVisible(true);
        return confirmado;
    }

    // ---------- ajuda para montar formulários ----------
    protected static JPanel formulario(JComponent... linhas) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < linhas.length; i++) {
            linhas[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(linhas[i]);
            if (i < linhas.length - 1) {
                p.add(Box.createVerticalStrut(12));
            }
        }
        return p;
    }

    protected static JPanel linha(String rotulo, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.add(new Rotulo(rotulo, Rotulo.Estilo.CAMPO), BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        campo.setPreferredSize(new Dimension(Math.max(campo.getPreferredSize().width, 380), 38));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }
}
