package exception;

/**
 * Excecao personalizada da regra de negocio (item A8).
 *
 * E lancada pelo MODELO (construtores, setters e Doacao.adicionarItem)
 * sempre que um dado viola uma regra do banco de alimentos, por exemplo:
 * quantidade zero, doador vazio ou item que ja chegou vencido.
 * A TELA captura e mostra getMessage() em um JOptionPane.
 *
 * E "checked" (estende Exception) para obrigar quem cria objetos do
 * modelo a tratar o caso de dado invalido.
 */
public class DoacaoInvalidaException extends Exception {

    public DoacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
