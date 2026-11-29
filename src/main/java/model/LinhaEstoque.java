package model;

import java.time.LocalDate;

/**
 * Uma linha do resultado do JOIN item + doacao (ponto extra E4).
 * Junta o item com o nome do doador e a data em que a doacao chegou.
 * "record" (Java 16+) gera construtor, getters, equals e toString.
 */
public record LinhaEstoque(Item item, String doador, LocalDate dataRecebimento) {
}
