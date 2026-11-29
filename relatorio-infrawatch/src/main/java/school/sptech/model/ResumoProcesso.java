package school.sptech.model;

import school.sptech.service.Formatador;

// Consumo médio de CPU de um processo em dias úteis e no fim de semana
public class ResumoProcesso implements Comparable<ResumoProcesso> {

    private final String nome;
    private double somaUtil = 0;
    private double minutosUtil = 0;
    private double somaFimSemana = 0;
    private double minutosFimSemana = 0;

    public ResumoProcesso(String nome) {
        this.nome = nome;
    }

    public void registrar(double cpu, double minutos, boolean diaUtil) {
        if (diaUtil) {
            somaUtil += cpu * minutos;
            minutosUtil += minutos;
        } else {
            somaFimSemana += cpu * minutos;
            minutosFimSemana += minutos;
        }
    }

    public Double getMediaUtil() {
        return minutosUtil == 0 ? null : somaUtil / minutosUtil;
    }

    public Double getMediaFimSemana() {
        return minutosFimSemana == 0 ? null : somaFimSemana / minutosFimSemana;
    }

    // Maior média entre os dois grupos (mesma ordenação da dashboard)
    public double maiorMedia() {
        double util = getMediaUtil() == null ? 0 : getMediaUtil();
        double fimSemana = getMediaFimSemana() == null ? 0 : getMediaFimSemana();
        return Math.max(util, fimSemana);
    }

    @Override
    public int compareTo(ResumoProcesso outro) {
        return Double.compare(outro.maiorMedia(), this.maiorMedia()); // maior primeiro
    }

    public String getNome() {
        return nome;
    }

    public String getMediaUtilTexto() {
        return getMediaUtil() == null ? "Sem dados" : Formatador.percentual(getMediaUtil());
    }

    public String getMediaFimSemanaTexto() {
        return getMediaFimSemana() == null ? "Sem dados" : Formatador.percentual(getMediaFimSemana());
    }
}