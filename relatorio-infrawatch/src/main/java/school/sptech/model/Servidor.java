package school.sptech.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Servidor {

    private final Integer idEmpresa;
    private final String nomeEmpresa;
    private final Integer idEquipamento;
    private final String nome;
    // chave: cpu, ram, disco, rede
    private final Map<String, Limite> limites = new LinkedHashMap<>();

    public Servidor(Integer idEmpresa, String nomeEmpresa, Integer idEquipamento, String nome) {
        this.idEmpresa = idEmpresa;
        this.nomeEmpresa = nomeEmpresa;
        this.idEquipamento = idEquipamento;
        this.nome = nome;
    }

    public void adicionarLimite(String componente, Limite limite) {
        if (limite.configurado()) {
            limites.put(componente, limite);
        }
    }

    public Integer getIdEmpresa() {
        return idEmpresa;
    }

    public String getNomeEmpresa() {
        return nomeEmpresa;
    }

    public Integer getIdEquipamento() {
        return idEquipamento;
    }

    public String getNome() {
        return nome;
    }

    public Map<String, Limite> getLimites() {
        return limites;
    }
}