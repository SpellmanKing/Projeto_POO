package dao;

import exception.PersistenciaException;

import java.util.List;

/**
 * Interface generica de DAO: o contrato de CRUD que todo DAO cumpre.
 * <T> e o tipo da entidade (Doacao, Item...). Implementada por
 * DoacaoDAO e ItemDAO.
 *
 * A tela depende so destes metodos, nunca de SQL.
 */
public interface Dao<T> {

    void salvar(T entidade) throws PersistenciaException;

    void atualizar(T entidade) throws PersistenciaException;

    void excluir(int id) throws PersistenciaException;

    List<T> listar() throws PersistenciaException;
}
