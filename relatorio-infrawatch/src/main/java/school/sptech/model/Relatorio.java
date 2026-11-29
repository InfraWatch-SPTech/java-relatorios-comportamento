package school.sptech.model;

import school.sptech.service.Formatador;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Tudo o que vai para o PDF e para o CSV de um servidor
public class Relatorio {

    private final Servidor servidor;
    private final LocalDate inicio;
    private final LocalDate fim;
    private final String geradoEm;
    private final List<String> dias = new ArrayList<>();
    private final List<ResumoComponente> componentes = new ArrayList<>();
    private final List<ResumoProcesso> processos = new ArrayList<>();
    private double minutosMonitorados = 0;
    private int diasComColeta = 0;

    public Relatorio(Servidor servidor, LocalDate inicio, LocalDate fim, String geradoEm) {
        this.servidor = servidor;
        this.inicio = inicio;
        this.fim = fim;
        this.geradoEm = geradoEm;
    }

    public void adicionarMinutos(double minutos) {
        minutosMonitorados += minutos;
    }

    public void setDiasComColeta(int diasComColeta) {
        this.diasComColeta = diasComColeta;
    }

    public String getPeriodoTexto() {
        return Formatador.data(inicio) + " a " + Formatador.data(fim);
    }

    public String getCoberturaTexto() {
        double minutosPeriodo = dias.size() * 1440.0;
        return Formatador.duracao(minutosMonitorados) + " de " + dias.size() + " dias ("
                + Formatador.percentual(minutosMonitorados * 100 / minutosPeriodo) + ") · "
                + diasComColeta + " de " + dias.size() + " dias com coleta";
    }

    public String formatarDia(String dia) {
        return Formatador.diaCurto(dia);
    }

    public Servidor getServidor() {
        return servidor;
    }

    public LocalDate getInicio() {
        return inicio;
    }

    public LocalDate getFim() {
        return fim;
    }

    public String getGeradoEm() {
        return geradoEm;
    }

    public List<String> getDias() {
        return dias;
    }

    public List<ResumoComponente> getComponentes() {
        return componentes;
    }

    public List<ResumoProcesso> getProcessos() {
        return processos;
    }

    public double getMinutosMonitorados() {
        return minutosMonitorados;
    }
}