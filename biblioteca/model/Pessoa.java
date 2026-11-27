package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public abstract class Pessoa {
    private Integer id;
    private String nome;
    private String cpf;
    private String email;
    private boolean ativo = true;

    public Pessoa() {
    }

    public Pessoa(Integer id, String nome, String cpf, String email, boolean ativo) throws RegraNegocioException {
        this.id = id;
        setNome(nome);
        setCpf(cpf);
        setEmail(email);
        this.ativo = ativo;
    }

    public abstract int calcularPrazoDias();

    public abstract double calcularMultaPorDia();

    public abstract String getTipoPerfil();

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) throws RegraNegocioException {
        if (nome == null || nome.trim().length() < 2) {
            throw new RegraNegocioException("O nome deve ter pelo menos 2 caracteres.");
        }
        this.nome = nome.trim();
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) throws RegraNegocioException {
        if (cpf == null || cpf.trim().isEmpty()) {
            throw new RegraNegocioException("O CPF é obrigatório.");
        }
        this.cpf = cpf.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) throws RegraNegocioException {
        String limpo = email == null ? "" : email.trim();
        if (!limpo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new RegraNegocioException("Informe um e-mail válido (exemplo: nome@dominio.com).");
        }
        this.email = limpo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    @Override
    public String toString() {
        return nome + " (" + cpf + ")";
    }
}