package school.sptech.dao;

import school.sptech.model.Limite;
import school.sptech.model.Servidor;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Busca empresas, servidores e limites no MySQL (mesma consulta da dashboard)
public class ServidorDao {

    private final JdbcTemplate conexao;

    public ServidorDao(JdbcTemplate conexao) {
        this.conexao = conexao;
    }

    public List<Servidor> listarServidores() {
        String sql = """
                SELECT e.idEmpresa, e.nome AS nomeEmpresa, eq.idEquipamento, eq.nome,
                    MAX(CASE WHEN UPPER(c.tipo) = 'CPU' THEN pa.limite_atencao END) AS cpuAtencao,
                    MAX(CASE WHEN UPPER(c.tipo) = 'CPU' THEN pa.limite_critico END) AS cpuCritico,
                    MAX(CASE WHEN UPPER(c.tipo) = 'RAM' THEN pa.limite_atencao END) AS ramAtencao,
                    MAX(CASE WHEN UPPER(c.tipo) = 'RAM' THEN pa.limite_critico END) AS ramCritico,
                    MAX(CASE WHEN UPPER(c.tipo) IN ('ARMAZENAMENTO', 'DISCO') THEN pa.limite_atencao END) AS discoAtencao,
                    MAX(CASE WHEN UPPER(c.tipo) IN ('ARMAZENAMENTO', 'DISCO') THEN pa.limite_critico END) AS discoCritico,
                    MAX(CASE WHEN UPPER(c.tipo) = 'REDE' THEN pa.limite_atencao END) AS redeAtencao,
                    MAX(CASE WHEN UPPER(c.tipo) = 'REDE' THEN pa.limite_critico END) AS redeCritico
                FROM equipamento eq
                JOIN empresa e ON e.idEmpresa = eq.fkEmpresa
                LEFT JOIN parametro_alerta pa ON pa.fkEquipamento = eq.idEquipamento AND pa.ativo = 1
                    AND pa.unidade = '%'
                LEFT JOIN componente c ON c.idComponente = pa.fkComponente
                WHERE eq.tipo = 'Servidor'
                GROUP BY e.idEmpresa, e.nome, eq.idEquipamento, eq.nome
                ORDER BY e.idEmpresa, eq.idEquipamento
                """;

        List<Map<String, Object>> linhas = conexao.queryForList(sql);
        List<Servidor> servidores = new ArrayList<>();

        for (int i = 0; i < linhas.size(); i++) {
            Map<String, Object> linha = linhas.get(i);
            Servidor servidor = new Servidor(
                    numeroInteiro(linha.get("idEmpresa")),
                    (String) linha.get("nomeEmpresa"),
                    numeroInteiro(linha.get("idEquipamento")),
                    (String) linha.get("nome"));

            servidor.adicionarLimite("cpu", new Limite(numero(linha.get("cpuAtencao")), numero(linha.get("cpuCritico"))));
            servidor.adicionarLimite("ram", new Limite(numero(linha.get("ramAtencao")), numero(linha.get("ramCritico"))));
            servidor.adicionarLimite("disco", new Limite(numero(linha.get("discoAtencao")), numero(linha.get("discoCritico"))));
            servidor.adicionarLimite("rede", new Limite(numero(linha.get("redeAtencao")), numero(linha.get("redeCritico"))));

            servidores.add(servidor);
        }
        return servidores;
    }

    // O MySQL pode devolver Integer, Long, BigDecimal... por isso convertemos por Number
    private Double numero(Object valor) {
        if (valor == null) {
            return null;
        }
        return ((Number) valor).doubleValue();
    }

    private Integer numeroInteiro(Object valor) {
        return ((Number) valor).intValue();
    }
}