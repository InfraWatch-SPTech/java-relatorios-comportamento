package school.sptech.model;

import school.sptech.service.Formatador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Resumo de um componente (CPU, RAM, Disco ou Rede) no período do relatório
public class ResumoComponente {

    private final String chave;
    private final String nome;
    private final Limite limite;
    private final ResumoDia total = new ResumoDia();
    private final Map<String, ResumoDia> porDia = new LinkedHashMap<>();
    // Para o "horário mais recorrente": minutos em atenção e dias em que cada hora teve atenção
    private final double[] minutosPorHora = new double[24];
    private final List<List<String>> diasPorHora = new ArrayList<>();

    public ResumoComponente(String chave, String nome, Limite limite) {
        this.chave = chave;
        this.nome = nome;
        this.limite = limite;
        for (int h = 0; h < 24; h++) {
            diasPorHora.add(new ArrayList<>());
        }
    }

    // valorAnterior = valor da coleta imediatamente anterior, sem lacuna (ou null)
    public void registrar(Double valor, Double valorAnterior, double minutos, String dia, int hora) {
        if (valor == null) {
            return;
        }
        boolean atencao = limite.emAtencao(valor);
        boolean critico = limite.emCritico(valor);
        // Leituras seguidas em crítico contam como UMA entrada
        boolean entrou = critico && valorAnterior != null && !limite.emCritico(valorAnterior);

        total.registrar(valor, minutos, atencao, critico, entrou);
        if (!porDia.containsKey(dia)) {
            porDia.put(dia, new ResumoDia());
        }
        porDia.get(dia).registrar(valor, minutos, atencao, critico, entrou);

        if (atencao) {
            minutosPorHora[hora] += minutos;
            if (!diasPorHora.get(hora).contains(dia)) {
                diasPorHora.get(hora).add(dia);
            }
        }
    }

    public boolean temDados() {
        return total.getMinutosObservados() > 0;
    }

    // ---------- Textos usados no PDF ----------

    public String getNome() {
        return nome;
    }

    public String getLimiteAtencaoTexto() {
        return Formatador.limite(limite.getAtencao());
    }

    public String getLimiteCriticoTexto() {
        return Formatador.limite(limite.getCritico());
    }

    public String getMediaTexto() {
        if (!temDados()) {
            return "Sem dados";
        }
        return Formatador.percentual(total.getMedia());
    }

    public String getPicoTexto() {
        if (!temDados()) {
            return "Sem dados";
        }
        return Formatador.percentual(total.getPico());
    }

    public String getTempoAtencaoTexto() {
        return tempoComPercentual(total.getMinutosAtencao());
    }

    public String getTempoCriticoTexto() {
        if (limite.getCritico() == null) {
            return "—";
        }
        return tempoComPercentual(total.getMinutosCritico());
    }

    public String getEntradasTexto() {
        if (!temDados() || limite.getCritico() == null) {
            return "—";
        }
        return String.valueOf(total.getEntradasCritico());
    }

    // Faixa de 1 hora com atenção em mais dias (desempate: mais minutos), igual à dashboard
    public String getHorarioRecorrenteTexto() {
        int melhor = -1;
        for (int h = 0; h < 24; h++) {
            int dias = diasPorHora.get(h).size();
            if (dias == 0) {
                continue;
            }
            if (melhor == -1 || dias > diasPorHora.get(melhor).size()
                    || (dias == diasPorHora.get(melhor).size() && minutosPorHora[h] > minutosPorHora[melhor])) {
                melhor = h;
            }
        }
        if (melhor == -1) {
            return "Sem alertas";
        }
        int dias = diasPorHora.get(melhor).size();
        return String.format("%02dh–%02dh (%d %s)", melhor, (melhor + 1) % 24, dias, dias == 1 ? "dia" : "dias");
    }

    // Entradas em crítico de um dia. "—" = sem coleta ou sem limite crítico (não é zero)
    public String entradasNoDia(String dia) {
        ResumoDia resumo = porDia.get(dia);
        if (resumo == null || limite.getCritico() == null) {
            return "—";
        }
        return String.valueOf(resumo.getEntradasCritico());
    }

    private String tempoComPercentual(double minutos) {
        if (!temDados()) {
            return "Sem dados";
        }
        double percentual = minutos * 100 / total.getMinutosObservados();
        return Formatador.duracao(minutos) + " (" + Formatador.percentual(percentual) + ")";
    }

    // ---------- Dados usados no CSV ----------

    public String getChave() {
        return chave;
    }

    public Limite getLimite() {
        return limite;
    }

    public ResumoDia getTotal() {
        return total;
    }

    public Map<String, ResumoDia> getPorDia() {
        return porDia;
    }
}