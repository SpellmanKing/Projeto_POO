package dao;

import exception.PersistenciaException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Abre conexoes com o PostgreSQL usando os dados do config.properties
 * (que fica fora do Git). Tambem traduz erros do banco para mensagens
 * que o usuario entende.
 */
public final class Conexao {

    private static final Path ARQUIVO_CONFIG = Path.of("config.properties");

    private static Properties config;

    private Conexao() {
        // classe utilitaria: so metodos estaticos
    }

    public static Connection abrir() throws PersistenciaException {
        Properties p = carregarConfig();
        try {
            DriverManager.setLoginTimeout(15); // Neon pode levar alguns segundos para "acordar"
            return DriverManager.getConnection(
                    p.getProperty("db.url"), p.getProperty("db.usuario"), p.getProperty("db.senha"));
        } catch (SQLException e) {
            throw traduzir(e, "conectar ao banco");
        }
    }

    /** Usado pelo botao "Testar conexao" da tela. */
    public static void testar() throws PersistenciaException {
        try (Connection c = abrir()) {
            if (!c.isValid(10)) {
                throw new PersistenciaException("A conexao abriu, mas o banco nao respondeu.");
            }
        } catch (SQLException e) {
            throw traduzir(e, "testar a conexao");
        }
    }

    /** "host/banco" do db.url, sem usuario nem senha. Mostrado na barra de status. */
    public static String descricaoServidor() {
        try {
            String url = carregarConfig().getProperty("db.url").replaceFirst("^jdbc:postgresql://", "");
            int parametros = url.indexOf('?');
            return parametros >= 0 ? url.substring(0, parametros) : url;
        } catch (PersistenciaException e) {
            return "(config.properties ausente)";
        }
    }

    private static synchronized Properties carregarConfig() throws PersistenciaException {
        if (config != null) {
            return config;
        }
        if (!Files.exists(ARQUIVO_CONFIG)) {
            throw new PersistenciaException("Arquivo config.properties nao encontrado em "
                    + ARQUIVO_CONFIG.toAbsolutePath().getParent()
                    + ". Copie o config.exemplo.properties e preencha usuario e senha.");
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(ARQUIVO_CONFIG)) {
            p.load(in);
        } catch (IOException e) {
            throw new PersistenciaException("Nao foi possivel ler o config.properties.", e);
        }
        for (String chave : new String[]{"db.url", "db.usuario", "db.senha"}) {
            if (p.getProperty(chave) == null || p.getProperty(chave).isBlank()) {
                throw new PersistenciaException("Falta a chave \"" + chave + "\" no config.properties.");
            }
        }
        config = p;
        return config;
    }

    /**
     * Converte a SQLException (tecnica) em PersistenciaException (legivel).
     * O SQLState e um codigo padrao: 23505 = valor repetido em indice unico,
     * 23503 = chave estrangeira, 08xxx = falha de conexao.
     */
    static PersistenciaException traduzir(SQLException e, String acao) {
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        String mensagem;
        if (estado.equals("23505")) {
            mensagem = "Produto repetido na mesma doacao. Some as quantidades em um unico item.";
        } else if (estado.equals("23503")) {
            mensagem = "A doacao informada nao existe mais no banco.";
        } else if (estado.startsWith("23")) {
            mensagem = "O banco recusou os dados (restricao violada).";
        } else if (estado.startsWith("08") || estado.isEmpty()) {
            mensagem = "Banco de dados indisponivel. Verifique a internet e o config.properties.";
        } else if (estado.equals("28P01")) {
            mensagem = "Usuario ou senha do banco incorretos (config.properties).";
        } else if (estado.equals("42P01")) {
            mensagem = "Tabelas nao encontradas. Rode o banco.sql no Neon antes de usar o sistema.";
        } else {
            mensagem = "Erro no banco de dados.";
        }
        return new PersistenciaException("Nao foi possivel " + acao + ": " + mensagem
                + "\n\nDetalhe tecnico: " + e.getMessage(), e);
    }
}
