package school.sptech.model;

// Limites de atenção e crítico de um componente (vêm do MySQL). null = não configurado.
public class Limite {

    private final Double atencao;
    private final Double critico;

    public Limite(Double atencao, Double critico) {
        this.atencao = atencao;
        this.critico = critico;
    }

    public boolean configurado() {
        return atencao != null || critico != null;
    }

    public boolean emCritico(Double valor) {
        return valor != null && critico != null && valor >= critico;
    }

    public boolean emAtencao(Double valor) {
        if (valor == null) {
            return false;
        }
        return emCritico(valor) || (atencao != null && valor >= atencao);
    }

    public Double getAtencao() {
        return atencao;
    }

    public Double getCritico() {
        return critico;
    }
}