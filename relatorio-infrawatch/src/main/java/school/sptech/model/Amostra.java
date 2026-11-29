package school.sptech.model;

import java.util.ArrayList;
import java.util.List;

// Uma coleta da Gold (intervalo de até 5 minutos)
public class Amostra implements Comparable<Amostra> {

    private final long inicio; // milissegundos (UTC)
    private final long fim;
    private final Double cpu;
    private final Double ram;
    private final Double disco;
    private final Double rede;
    private final List<Processo> processos = new ArrayList<>();

    public Amostra(long inicio, long fim, Double cpu, Double ram, Double disco, Double rede) {
        this.inicio = inicio;
        this.fim = fim;
        this.cpu = cpu;
        this.ram = ram;
        this.disco = disco;
        this.rede = rede;
    }

    public Double getValor(String componente) {
        if (componente.equals("cpu")) {
            return cpu;
        } else if (componente.equals("ram")) {
            return ram;
        } else if (componente.equals("disco")) {
            return disco;
        } else if (componente.equals("rede")) {
            return rede;
        }
        return null;
    }

    public double getMinutos() {
        return (fim - inicio) / 60000.0;
    }

    public boolean temAlgumValor() {
        return cpu != null || ram != null || disco != null || rede != null;
    }

    // Ordena as amostras pelo horário de início
    @Override
    public int compareTo(Amostra outra) {
        return Long.compare(this.inicio, outra.inicio);
    }

    public long getInicio() {
        return inicio;
    }

    public long getFim() {
        return fim;
    }

    public List<Processo> getProcessos() {
        return processos;
    }
}