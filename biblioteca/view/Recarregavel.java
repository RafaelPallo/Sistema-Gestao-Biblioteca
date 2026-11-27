package br.com.biblioteca.view;

/** Tela que sabe se atualizar quando os dados mudam. */
public interface Recarregavel {
    void atualizar(Dados dados);
}
