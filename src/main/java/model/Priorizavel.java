package model;

/**
 * Interface (item A6): contrato de "algo que pode entrar na fila de
 * distribuicao".
 *
 * Quem implementa promete saber calcular a propria prioridade de 0 a 100
 * (quanto maior, mais urgente distribuir). Implementada por Perecivel,
 * NaoPerecivel e Higiene (via a classe abstrata Item).
 */
public interface Priorizavel {

    int PRIORIDADE_MAXIMA = 100;

    int calcularPrioridade();
}
