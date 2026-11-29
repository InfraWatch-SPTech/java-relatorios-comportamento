package school.sptech.model;

// Números de um componente em um único dia
public class ResumoDia {

    private double minutosObservados = 0;
    private double soma = 0;
    private Double pico = null;
    private double minutosAtencao = 0;
    private double minutosCritico = 0;
    private int entradasCritico = 0;

    public void registrar(double valor, double minutos, boolean atencao, boolean critico, boolean entrouEmCritico) {
        minutosObservados += minutos;
        soma += valor * minutos;
        if (pico == null || valor > pico) {
            pico = valor;
        }
        if (atencao) {
            minutosAtencao += minutos;
        }
        if (critico) {
            minutosCritico += minutos;
        }
        if (entrouEmCritico) {
            entradasCritico++;
        }
    }

    public Double getMedia() {
        if (minutosObservados == 0) {
            return null;
        }
        return soma / minutosObservados;
    }

    public double getMinutosObservados() {
        return minutosObservados;
    }

    public Double getPico() {
        return pico;
    }

    public double getMinutosAtencao() {
        return minutosAtencao;
    }

    public double getMinutosCritico() {
        return minutosCritico;
    }

    public int getEntradasCritico() {
        return entradasCritico;
    }
}