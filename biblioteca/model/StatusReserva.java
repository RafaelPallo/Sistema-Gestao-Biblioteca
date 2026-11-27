package br.com.biblioteca.model;

public enum StatusReserva {
    /** Na fila, esperando uma cópia ser devolvida. */
    ATIVA("Na fila"),
    /** Uma cópia foi separada para o leitor e aguarda a retirada. */
    PRONTA("Pronta para retirar"),
    ATENDIDA("Atendida"),
    CANCELADA("Cancelada");

    private final String rotulo;

    StatusReserva(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    public boolean isAberta() {
        return this == ATIVA || this == PRONTA;
    }
}
