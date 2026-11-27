package br.com.biblioteca.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Emprestimo {
    private Integer id;
    private Leitor leitor;
    private Copia copia;
    private Funcionario funcionario;
    private LocalDate dataEmprestimo;
    private LocalDate dataPrevista;
    private LocalDate dataDevolucao;
    private double multaPaga;

    public boolean isAtivo() {
        return dataDevolucao == null;
    }

    public long calcularDiasAtraso(LocalDate referencia) {
        LocalDate dataFinal = dataDevolucao != null ? dataDevolucao : referencia;
        if (dataFinal.isAfter(dataPrevista)) {
            return ChronoUnit.DAYS.between(dataPrevista, dataFinal);
        }
        return 0;
    }

    public double calcularMulta(LocalDate referencia) {
        long diasAtraso = calcularDiasAtraso(referencia);
        if (diasAtraso <= 0 || leitor == null) {
            return 0.0;
        }
        return Math.round(diasAtraso * leitor.calcularMultaPorDia() * 100.0) / 100.0;
    }

    /** Em aberto e já passou da data prevista. */
    public boolean isAtrasado(LocalDate referencia) {
        return isAtivo() && dataPrevista != null && referencia.isAfter(dataPrevista);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Leitor getLeitor() { return leitor; }
    public void setLeitor(Leitor leitor) { this.leitor = leitor; }
    public Copia getCopia() { return copia; }
    public void setCopia(Copia copia) { this.copia = copia; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public LocalDate getDataEmprestimo() { return dataEmprestimo; }
    public void setDataEmprestimo(LocalDate dataEmprestimo) { this.dataEmprestimo = dataEmprestimo; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public void setDataPrevista(LocalDate dataPrevista) { this.dataPrevista = dataPrevista; }
    public LocalDate getDataDevolucao() { return dataDevolucao; }
    public void setDataDevolucao(LocalDate dataDevolucao) { this.dataDevolucao = dataDevolucao; }
    public double getMultaPaga() { return multaPaga; }
    public void setMultaPaga(double multaPaga) { this.multaPaga = multaPaga; }
}