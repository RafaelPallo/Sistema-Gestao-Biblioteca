package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Obra {
    private Integer id;
    private String titulo;
    private String autor;
    private String isbn;
    private String edicao;
    private String caminhoCapa = "";
    private final List<Copia> copias = new ArrayList<>();

    public Obra() {
    }

    public Obra(Integer id, String titulo, String autor, String isbn, String edicao) throws RegraNegocioException {
        this.id = id;
        setTitulo(titulo);
        setAutor(autor);
        this.isbn = isbn != null ? isbn.trim() : "";
        this.edicao = edicao != null ? edicao.trim() : "";
    }

    public abstract String getTipoObra();

    public abstract int getPrazoPadraoDias();

    public void adicionarCopia(Copia copia) throws RegraNegocioException {
        if (copia == null) {
            throw new RegraNegocioException("Cópia inválida.");
        }
        copia.setObraId(this.id);
        copias.add(copia);
    }

    public List<Copia> getCopias() {
        return Collections.unmodifiableList(copias);
    }

    public long contarCopiasDisponiveis() {
        return copias.stream().filter(c -> c.getStatus() == StatusCopia.DISPONIVEL).count();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) throws RegraNegocioException {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new RegraNegocioException("O título da obra é obrigatório.");
        }
        this.titulo = titulo.trim();
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) throws RegraNegocioException {
        if (autor == null || autor.trim().isEmpty()) {
            throw new RegraNegocioException("O autor da obra é obrigatório.");
        }
        this.autor = autor.trim();
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn != null ? isbn.trim() : "";
    }

    public String getEdicao() {
        return edicao;
    }

    public void setEdicao(String edicao) {
        this.edicao = edicao != null ? edicao.trim() : "";
    }

    @Override
    public String toString() {
        return titulo + " (" + autor + ")";
    }

    public String getCaminhoCapa() {
        return caminhoCapa;
    }

    public void setCaminhoCapa(String caminhoCapa) {
        this.caminhoCapa = caminhoCapa != null ? caminhoCapa.trim() : "";
    }
}