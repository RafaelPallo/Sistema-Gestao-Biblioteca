package br.com.biblioteca.model;

public enum StatusCopia {
    DISPONIVEL("Disponível"),
    EMPRESTADA("Emprestada"),
    RESERVADA("Reservada"),
    DANIFICADA("Danificada");

    private final String rotulo;

    StatusCopia(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Status que só o sistema define (empréstimo e reserva); o usuário não escolhe à mão. */
    public boolean isControladoPeloSistema() {
        return this == EMPRESTADA || this == RESERVADA;
    }
}
