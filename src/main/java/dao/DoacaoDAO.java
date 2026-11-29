package dao;

import exception.DoacaoInvalidaException;
import exception.PersistenciaException;
import model.Doacao;
import model.Item;
import model.RankingDoador;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Todo o SQL da tabela doacao fica aqui. */
public class DoacaoDAO implements Dao<Doacao> {

    private static final String SQL_INSERIR =
            "INSERT INTO doacao (doador, data_recebimento) VALUES (?, ?) RETURNING id";

    private static final String SQL_ATUALIZAR = "UPDATE doacao SET doador = ? WHERE id = ?";

    private static final String SQL_EXCLUIR = "DELETE FROM doacao WHERE id = ?";

    /** LEFT JOIN: traz a doacao mesmo que ela ainda nao tenha itens. */
    private static final String SQL_LISTAR =
            "SELECT d.id AS d_id, d.doador, d.data_recebimento, "
            + "       i.id, i.doacao_id, i.tipo, i.descricao, i.quantidade, i.validade, i.refrigerado "
            + "FROM doacao d "
            + "LEFT JOIN item i ON i.doacao_id = d.id "
            + "%s "
            + "ORDER BY d.id DESC, i.id";

    /** Agrupa por doador e soma as unidades (GROUP BY + funcoes de agregacao). */
    private static final String SQL_RANKING =
            "SELECT d.doador, COUNT(DISTINCT d.id) AS doacoes, COALESCE(SUM(i.quantidade), 0) AS unidades "
            + "FROM doacao d "
            + "LEFT JOIN item i ON i.doacao_id = d.id "
            + "GROUP BY d.doador "
            + "ORDER BY unidades DESC, d.doador "
            + "LIMIT ?";

    private final ItemDAO itemDAO = new ItemDAO();

    /**
     * Grava a doacao E todos os itens em uma TRANSACAO (ponto extra E5).
     *
     * 1. setAutoCommit(false): nada e confirmado sozinho.
     * 2. INSERT da doacao, depois INSERT de cada item.
     * 3. Deu tudo certo -> commit(). Algum INSERT falhou -> rollback(),
     *    e a doacao gravada no passo 2 e desfeita tambem.
     */
    @Override
    public void salvar(Doacao doacao) throws PersistenciaException {
        if (doacao.getItens().isEmpty()) {
            throw new PersistenciaException("Adicione pelo menos um item antes de salvar a doacao.");
        }
        Connection c = Conexao.abrir();
        try {
            c.setAutoCommit(false);

            try (PreparedStatement ps = c.prepareStatement(SQL_INSERIR)) {
                ps.setString(1, doacao.getDoador());
                ps.setDate(2, Date.valueOf(doacao.getDataRecebimento()));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    doacao.setId(rs.getInt(1)); // tambem atualiza o doacaoId dos itens
                }
            }

            for (Item item : doacao.getItens()) {
                itemDAO.inserir(c, item);
            }

            c.commit();
        } catch (SQLException | DoacaoInvalidaException | PersistenciaException e) {
            desfazer(c);
            if (e instanceof SQLException sql) {
                throw Conexao.traduzir(sql, "salvar a doacao (nada foi gravado)");
            }
            throw new PersistenciaException("Nao foi possivel salvar a doacao (nada foi gravado): " + e.getMessage(), e);
        } finally {
            fechar(c);
        }
    }

    /** Altera o doador. A data de recebimento nao tem setter, entao nao muda. */
    @Override
    public void atualizar(Doacao doacao) throws PersistenciaException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_ATUALIZAR)) {
            ps.setString(1, doacao.getDoador());
            ps.setInt(2, doacao.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Doacao #" + doacao.getId() + " nao encontrada.");
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "alterar a doacao");
        }
    }

    /** Os itens sao apagados junto pelo ON DELETE CASCADE do banco. */
    @Override
    public void excluir(int id) throws PersistenciaException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_EXCLUIR)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "excluir a doacao");
        }
    }

    @Override
    public List<Doacao> listar() throws PersistenciaException {
        return consultar(String.format(SQL_LISTAR, ""), null);
    }

    public Doacao buscarPorId(int id) throws PersistenciaException {
        List<Doacao> resultado = consultar(String.format(SQL_LISTAR, "WHERE d.id = ?"), id);
        if (resultado.isEmpty()) {
            throw new PersistenciaException("Doacao #" + id + " nao encontrada.");
        }
        return resultado.get(0);
    }

    /** Os doadores que mais doaram unidades (usado na aba Inicio). */
    public List<RankingDoador> rankingDoadores(int limite) throws PersistenciaException {
        List<RankingDoador> ranking = new ArrayList<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_RANKING)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ranking.add(new RankingDoador(rs.getString("doador"), rs.getInt("doacoes"), rs.getInt("unidades")));
                }
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "montar o ranking de doadores");
        }
        return ranking;
    }

    /** Monta as doacoes com seus itens a partir do LEFT JOIN. */
    private List<Doacao> consultar(String sql, Integer id) throws PersistenciaException {
        Map<Integer, Doacao> doacoes = new LinkedHashMap<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (id != null) {
                ps.setInt(1, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int doacaoId = rs.getInt("d_id");
                    Doacao doacao = doacoes.get(doacaoId);
                    if (doacao == null) {
                        doacao = new Doacao(doacaoId, rs.getString("doador"),
                                rs.getDate("data_recebimento").toLocalDate());
                        doacoes.put(doacaoId, doacao);
                    }
                    rs.getInt("id");
                    if (!rs.wasNull()) { // LEFT JOIN: doacao sem item vem com colunas do item nulas
                        doacao.adicionarItem(ItemDAO.criarItem(rs));
                    }
                }
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "listar as doacoes");
        } catch (DoacaoInvalidaException e) {
            throw new PersistenciaException("Ha uma doacao com dados invalidos no banco: " + e.getMessage(), e);
        }
        return new ArrayList<>(doacoes.values());
    }

    private static void desfazer(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignorada) {
            // a conexao ja caiu: o banco descarta a transacao sozinho
        }
    }

    private static void fechar(Connection c) {
        try {
            c.close();
        } catch (SQLException ignorada) {
            // nada a fazer
        }
    }
}
