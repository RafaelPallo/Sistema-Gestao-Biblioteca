package br.com.biblioteca.view;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;

import javax.swing.JOptionPane;
import java.awt.Component;

/** Mensagens ao usuário: confirmações discretas (toast) e diálogos para avisos e erros. */
public final class UiHelper {
    private static Toasts toasts;

    private UiHelper() {
    }

    static void registrarToasts(Toasts t) {
        toasts = t;
    }

    /** Confirmação de sucesso: aparece por alguns segundos no rodapé, sem exigir clique. */
    public static void mostrarInfo(Component pai, String mensagem) {
        if (toasts != null) {
            try {
                toasts.mostrar(mensagem, Tema.TipoBadge.SUCESSO);
            } catch (RuntimeException ex) {
                // O aviso é só um complemento: se falhar, a operação já concluída não pode parecer com erro.
                System.err.println("Não foi possível exibir o aviso: " + ex);
            }
        } else {
            JOptionPane.showMessageDialog(pai, mensagem, "Informação", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public static void mostrarAviso(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    public static void mostrarErro(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }

    public static void tratarExcecao(Component pai, Exception ex) {
        if (ex instanceof RegraNegocioException) {
            mostrarAviso(pai, ex.getMessage());
        } else if (ex instanceof PersistenciaException) {
            mostrarErro(pai, ex.getMessage());
        } else {
            mostrarErro(pai, "Erro inesperado: " + ex.getMessage());
        }
    }

    /** Pergunta de confirmação com o botão de segurança (Cancelar) como padrão. */
    public static boolean confirmar(Component pai, String titulo, String mensagem, String textoConfirmar) {
        Object[] opcoes = {"Cancelar", textoConfirmar};
        int r = JOptionPane.showOptionDialog(pai, mensagem, titulo, JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]);
        return r == 1;
    }

    /** Mensagem que o usuário deve ler com calma e reconhecer. */
    public static String mensagemDe(Exception ex) {
        if (ex instanceof RegraNegocioException) {
            return ex.getMessage();
        }
        if (ex instanceof PersistenciaException) {
            return ex.getMessage();
        }
        return "Erro inesperado: " + ex.getMessage();
    }
}
