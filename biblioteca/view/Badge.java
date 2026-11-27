package br.com.biblioteca.view;

/** Valor de célula exibido como uma "pílula" colorida (status). Ordena e filtra pelo texto. */
public record Badge(String texto, Tema.TipoBadge tipo) implements Comparable<Badge> {
    @Override
    public String toString() {
        return texto;
    }

    @Override
    public int compareTo(Badge outro) {
        return texto.compareToIgnoreCase(outro.texto);
    }
}
