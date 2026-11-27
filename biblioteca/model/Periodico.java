package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public class Periodico extends Obra {
    public Periodico() {
        super();
    }

    public Periodico(Integer id, String titulo, String autor, String isbn, String edicao) throws RegraNegocioException {
        super(id, titulo, autor, isbn, edicao);
    }

    @Override
    public String getTipoObra() {
        return "PERIODICO";
    }

    @Override
    public int getPrazoPadraoDias() {
        return 3;
    }
}