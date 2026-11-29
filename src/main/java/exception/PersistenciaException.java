package exception;

/**
 * Erro ao acessar o banco de dados.
 *
 * Os DAOs capturam a SQLException (que e detalhe tecnico do JDBC) e
 * lancam esta excecao com uma mensagem que o usuario entende.
 * Assim a tela nao precisa conhecer nada de SQL.
 */
public class PersistenciaException extends Exception {

    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    public PersistenciaException(String mensagem) {
        super(mensagem);
    }
}
