package model;

/**
 * Uma linha do ranking de doadores (consulta com GROUP BY no DoacaoDAO):
 * nome do doador, quantas doacoes fez e quantas unidades doou.
 */
public record RankingDoador(String doador, int doacoes, int unidades) {
}
