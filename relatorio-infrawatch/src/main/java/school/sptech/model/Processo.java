package school.sptech.model;

public class Processo {

    private final String nome;
    private final Double cpu;
    private final Double ram;

    public Processo(String nome, Double cpu, Double ram) {
        this.nome = nome;
        this.cpu = cpu;
        this.ram = ram;
    }

    public String getNome() {
        return nome;
    }

    public Double getCpu() {
        return cpu;
    }

    public Double getRam() {
        return ram;
    }
}