package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public class Funcionario extends Pessoa {
    private String matricula;
    private String cargo;

    public Funcionario() {
        super();
    }

    public Funcionario(Integer id, String nome, String cpf, String email, boolean ativo,
                       String matricula, String cargo) throws RegraNegocioException {
        super(id, nome, cpf, email, ativo);
        setMatricula(matricula);
        setCargo(cargo);
    }

    @Override
    public int calcularPrazoDias() {
        return 15;
    }

    @Override
    public double calcularMultaPorDia() {
        return 0.50;
    }

    @Override
    public String getTipoPerfil() {
        return "FUNCIONARIO";
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) throws RegraNegocioException {
        if (matricula == null || matricula.trim().isEmpty()) {
            throw new RegraNegocioException("A matrícula do funcionário é obrigatória.");
        }
        this.matricula = matricula.trim();
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) throws RegraNegocioException {
        if (cargo == null || cargo.trim().isEmpty()) {
            throw new RegraNegocioException("O cargo do funcionário é obrigatório.");
        }
        this.cargo = cargo.trim();
    }
}