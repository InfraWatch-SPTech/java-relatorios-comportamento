package school.sptech.config;

import org.apache.commons.dbcp2.BasicDataSource;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

// Mesmo padrão do exemplo, trocando o H2 pelo MySQL do projeto
public class DBConnectionProvider {

    private final DataSource dataSource;

    public DBConnectionProvider() {
        String host = Configuracao.get("DB_HOST", "localhost");
        String porta = Configuracao.get("DB_PORT", "3306");
        String banco = Configuracao.get("DB_NAME", Configuracao.get("DB_DATABASE", null));
        if (banco == null) {
            throw new IllegalStateException("Configure DB_NAME no arquivo .env");
        }

        BasicDataSource basicDataSource = new BasicDataSource();
        basicDataSource.setUrl("jdbc:mysql://" + host + ":" + porta + "/" + banco
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        basicDataSource.setUsername(Configuracao.obrigatoria("DB_USER"));
        basicDataSource.setPassword(Configuracao.get("DB_PASSWORD", ""));

        this.dataSource = basicDataSource;
    }

    public JdbcTemplate getConnection() {
        return new JdbcTemplate(dataSource);
    }
}