package br.com.biblioteca.dao;

import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.exception.RegraNegocioException;

import java.util.List;

public interface GenericDAO<T> {
    T salvar(T entidade) throws PersistenciaException, RegraNegocioException;

    void atualizar(T entidade) throws PersistenciaException, RegraNegocioException;

    void excluir(int id) throws PersistenciaException, RegraNegocioException;

    T buscarPorId(int id) throws PersistenciaException;

    List<T> listarTodos() throws PersistenciaException;
}
