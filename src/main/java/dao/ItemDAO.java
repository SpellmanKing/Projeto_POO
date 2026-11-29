package dao;

import exception.DoacaoInvalidaException;
import exception.PersistenciaException;
import model.Higiene;
import model.Item;
import model.LinhaEstoque;
import model.NaoPerecivel;
import model.Perecivel;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Todo o SQL da tabela item fica aqui. */
public class ItemDAO implements Dao<Item> {

    private static final String SQL_INSERIR =
            "INSERT INTO item (doacao_id, tipo, descricao, quantidade, validade, refrigerado) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_ATUALIZAR =
            "UPDATE item SET tipo = ?, descricao = ?, quantidade = ?, validade = ?, refrigerado = ? WHERE id = ?";

    private static final String SQL_EXCLUIR = "DELETE FROM item WHERE id = ?";

    private static final String SQL_BAIXA = "UPDATE item SET quantidade = ? WHERE id = ?";

    private static final String SQL_EXCLUIR_VENCIDOS = "DELETE FROM item WHERE validade < ?";

    private static final String SQL_LISTAR =
            "SELECT id, doacao_id, tipo, descricao, quantidade, validade, refrigerado FROM item ORDER BY id";

    /** Consulta com JOIN entre as 2 tabelas (ponto extra E4). */
    private static final String SQL_ESTOQUE =
            "SELECT i.id, i.doacao_id, i.tipo, i.descricao, i.quantidade, i.validade, i.refrigerado, "
            + "       d.doador, d.data_recebimento "
            + "FROM item i "
            + "INNER JOIN doacao d ON d.id = i.doacao_id "
            + "ORDER BY i.validade NULLS LAST, i.descricao";

    @Override
    public void salvar(Item item) throws PersistenciaException {
        try (Connection c = Conexao.abrir()) {
            inserir(c, item);
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "salvar o item");
        }
    }

    /**
     * INSERT usando uma conexao recebida. O DoacaoDAO usa este metodo
     * dentro da TRANSACAO (mesma conexao para a doacao e os itens).
     */
    void inserir(Connection c, Item item) throws SQLException, PersistenciaException {
        try (PreparedStatement ps = c.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getDoacaoId());
            ps.setString(2, item.getTipo());
            ps.setString(3, item.getDescricao());
            ps.setInt(4, item.getQuantidade());
            preencherValidade(ps, 5, item.getValidade());
            ps.setBoolean(6, item instanceof Perecivel p && p.isRefrigerado());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    item.setId(rs.getInt(1));
                }
            }
        } catch (DoacaoInvalidaException e) {
            throw new PersistenciaException("O banco devolveu um id invalido para o item.", e);
        }
    }

    @Override
    public void atualizar(Item item) throws PersistenciaException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_ATUALIZAR)) {
            ps.setString(1, item.getTipo());
            ps.setString(2, item.getDescricao());
            ps.setInt(3, item.getQuantidade());
            preencherValidade(ps, 4, item.getValidade());
            ps.setBoolean(5, item instanceof Perecivel p && p.isRefrigerado());
            ps.setInt(6, item.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Item #" + item.getId() + " nao encontrado (pode ter sido excluido).");
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "alterar o item");
        }
    }

    /**
     * Grava a saida feita por Item.retirar(): se o item esgotou, apaga a
     * linha (o banco nao aceita quantidade 0); senao, atualiza a quantidade.
     */
    public void registrarDistribuicao(Item item) throws PersistenciaException {
        if (item.isEsgotado()) {
            excluir(item.getId());
            return;
        }
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_BAIXA)) {
            ps.setInt(1, item.getQuantidade());
            ps.setInt(2, item.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Item #" + item.getId() + " nao encontrado (pode ter sido excluido).");
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "registrar a distribuicao");
        }
    }

    /** Apaga todos os itens vencidos. A data vem do Java para nao depender do fuso do servidor. */
    public int excluirVencidos() throws PersistenciaException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_EXCLUIR_VENCIDOS)) {
            ps.setDate(1, Date.valueOf(LocalDate.now()));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "descartar os itens vencidos");
        }
    }

    @Override
    public void excluir(int id) throws PersistenciaException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_EXCLUIR)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "excluir o item");
        }
    }

    @Override
    public List<Item> listar() throws PersistenciaException {
        List<Item> itens = new ArrayList<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                itens.add(criarItem(rs));
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "listar os itens");
        }
        return itens;
    }

    /** Lista os itens com o doador de cada um (JOIN). */
    public List<LinhaEstoque> listarEstoque() throws PersistenciaException {
        List<LinhaEstoque> linhas = new ArrayList<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SQL_ESTOQUE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                linhas.add(new LinhaEstoque(
                        criarItem(rs),
                        rs.getString("doador"),
                        rs.getDate("data_recebimento").toLocalDate()));
            }
        } catch (SQLException e) {
            throw Conexao.traduzir(e, "consultar o estoque");
        }
        return linhas;
    }

    /**
     * Transforma uma linha do ResultSet no objeto da SUBCLASSE certa,
     * de acordo com a coluna "tipo". Usado tambem pelo DoacaoDAO.
     */
    static Item criarItem(ResultSet rs) throws SQLException, PersistenciaException {
        int id = rs.getInt("id");
        int doacaoId = rs.getInt("doacao_id");
        String tipo = rs.getString("tipo");
        String descricao = rs.getString("descricao");
        int quantidade = rs.getInt("quantidade");
        Date data = rs.getDate("validade");
        LocalDate validade = data == null ? null : data.toLocalDate();
        boolean refrigerado = rs.getBoolean("refrigerado");
        try {
            return switch (tipo) {
                case Perecivel.TIPO -> new Perecivel(id, doacaoId, descricao, quantidade, validade, refrigerado);
                case NaoPerecivel.TIPO -> new NaoPerecivel(id, doacaoId, descricao, quantidade, validade);
                case Higiene.TIPO -> new Higiene(id, doacaoId, descricao, quantidade);
                default -> throw new PersistenciaException("Tipo de item desconhecido no banco: " + tipo);
            };
        } catch (DoacaoInvalidaException e) {
            throw new PersistenciaException("Item #" + id + " no banco esta com dados invalidos: " + e.getMessage(), e);
        }
    }

    private static void preencherValidade(PreparedStatement ps, int posicao, LocalDate validade) throws SQLException {
        if (validade == null) {
            ps.setNull(posicao, Types.DATE);
        } else {
            ps.setDate(posicao, Date.valueOf(validade));
        }
    }
}
