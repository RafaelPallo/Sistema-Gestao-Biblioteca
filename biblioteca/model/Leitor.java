package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public class Leitor extends Pessoa {
    private int limiteEmprestimos = 3;

    public Leitor() {
        super();
    }

    public Leitor(Integer id, String nome, String cpf, String email, boolean ativo, int limiteEmprestimos)
            throws RegraNegocioException {
        super(id, nome, cpf, email, ativo);
        setLimiteEmprestimos(limiteEmprestimos);
    }

    @Override
    public int calcularPrazoDias() {
        return 7;
    }

    @Override
    public double calcularMultaPorDia() {
        return 1.50;
    }

    @Override
    public String getTipoPerfil() {
        return "LEITOR";
    }

    public int getLimiteEmprestimos() {
        return limiteEmprestimos;
    }

    public void setLimiteEmprestimos(int limiteEmprestimos) throws RegraNegocioException {
        if (limiteEmprestimos < 1) {
            throw new RegraNegocioException("O limite de empréstimos deve ser no mínimo 1.");
        }
        this.limiteEmprestimos = limiteEmprestimos;
    }
}