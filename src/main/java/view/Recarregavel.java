package view;

/**
 * Contrato das abas da tela: toda aba sabe recarregar seus dados do banco.
 * A TelaPrincipal chama recarregar() na aba que o usuario abriu, sem
 * precisar saber qual aba e (polimorfismo por interface).
 */
public interface Recarregavel {

    void recarregar();
}
