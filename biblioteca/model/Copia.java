package br.com.biblioteca.model;

import br.com.biblioteca.exception.RegraNegocioException;

public class Copia {
    private Integer id;
    private Integer obraId;
    private String codigoTombamento;
    private StatusCopia status = StatusCopia.DISPONIVEL;

    public Copia() {
    }

    public Copia(Integer id, Integer obraId, String codigoTombamento, StatusCopia status) throws RegraNegocioException {
        this.id = id;
        this.obraId = obraId;
        setCodigoTombamento(codigoTombamento);
        this.status = status != null ? status : StatusCopia.DISPONIVEL;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getObraId() {
        return obraId;
    }

    public void setObraId(Integer obraId) {
        this.obraId = obraId;
    }

    public String getCodigoTombamento() {
        return codigoTombamento;
    }

    public void setCodigoTombamento(String codigoTombamento) throws RegraNegocioException {
        if (codigoTombamento == null || codigoTombamento.trim().isEmpty()) {
            throw new RegraNegocioException("O código de tombamento da cópia é obrigatório.");
        }
        this.codigoTombamento = codigoTombamento.trim();
    }

    public StatusCopia getStatus() {
        return status;
    }

    public void setStatus(StatusCopia status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return codigoTombamento + " [" + status + "]";
    }
}