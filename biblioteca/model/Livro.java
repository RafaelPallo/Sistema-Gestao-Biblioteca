package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public class Livro extends Obra {
    public Livro() {
        super();
    }

    public Livro(Integer id, String titulo, String autor, String isbn, String edicao) throws RegraNegocioException {
        super(id, titulo, autor, isbn, edicao);
    }

    @Override
    public String getTipoObra() {
        return "LIVRO";
    }

    @Override
    public int getPrazoPadraoDias() {
        return 7;
    }
}