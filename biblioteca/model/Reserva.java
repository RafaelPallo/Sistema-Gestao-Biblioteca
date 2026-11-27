package br.com.biblioteca.model;

import java.time.LocalDate;

public class Reserva {
    private Integer id;
    private Leitor leitor;
    private Obra obra;
    private Copia copia; // cópia separada para o leitor (só quando PRONTA)
    private LocalDate dataReserva;
    private StatusReserva status = StatusReserva.ATIVA;
    private int posicaoFila; // 1 = próximo da fila; 0 quando não está na fila

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Leitor getLeitor() { return leitor; }
    public void setLeitor(Leitor leitor) { this.leitor = leitor; }
    public Obra getObra() { return obra; }
    public void setObra(Obra obra) { this.obra = obra; }
    public Copia getCopia() { return copia; }
    public void setCopia(Copia copia) { this.copia = copia; }
    public LocalDate getDataReserva() { return dataReserva; }
    public void setDataReserva(LocalDate dataReserva) { this.dataReserva = dataReserva; }
    public StatusReserva getStatus() { return status; }
    public void setStatus(StatusReserva status) { this.status = status; }
    public int getPosicaoFila() { return posicaoFila; }
    public void setPosicaoFila(int posicaoFila) { this.posicaoFila = posicaoFila; }
}
