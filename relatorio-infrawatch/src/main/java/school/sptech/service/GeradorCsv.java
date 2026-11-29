package school.sptech.service;

import school.sptech.model.Limite;
import school.sptech.model.Relatorio;
import school.sptech.model.ResumoComponente;
import school.sptech.model.ResumoDia;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

// CSV com uma linha por dia e componente. Separador ";" e vírgula decimal (Excel em português)
public class GeradorCsv {

    public void gerar(Relatorio relatorio, String caminhoArquivo) {
        try (Writer arquivo = new OutputStreamWriter(new FileOutputStream(caminhoArquivo), StandardCharsets.UTF_8)) {
            arquivo.write('\uFEFF'); // BOM: faz o Excel reconhecer os acentos
            arquivo.write("empresa;servidor;data;componente;limite_atencao;limite_critico;"
                    + "minutos_monitorados;media_percentual;pico_percentual;"
                    + "minutos_atencao_ou_critico;minutos_critico;entradas_critico\n");

            for (int d = 0; d < relatorio.getDias().size(); d++) {
                String dia = relatorio.getDias().get(d);
                for (int c = 0; c < relatorio.getComponentes().size(); c++) {
                    ResumoComponente componente = relatorio.getComponentes().get(c);
                    ResumoDia resumo = componente.getPorDia().get(dia);
                    Limite limite = componente.getLimite();

                    String linha = campo(relatorio.getServidor().getNomeEmpresa()) + ";"
                            + campo(relatorio.getServidor().getNome()) + ";"
                            + dia + ";"
                            + componente.getNome() + ";"
                            + Formatador.decimal(limite.getAtencao()) + ";"
                            + Formatador.decimal(limite.getCritico()) + ";";

                    if (resumo == null) {
                        // Dia sem coleta: campos vazios (não é zero)
                        linha += ";;;;;";
                    } else {
                        linha += Formatador.decimal(resumo.getMinutosObservados()) + ";"
                                + Formatador.decimal(resumo.getMedia()) + ";"
                                + Formatador.decimal(resumo.getPico()) + ";"
                                + Formatador.decimal(resumo.getMinutosAtencao()) + ";"
                                + (limite.getCritico() == null ? "" : Formatador.decimal(resumo.getMinutosCritico())) + ";"
                                + (limite.getCritico() == null ? "" : String.valueOf(resumo.getEntradasCritico()));
                    }
                    arquivo.write(linha + "\n");
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar o CSV: " + e.getMessage());
        }
    }

    // Coloca entre aspas se o texto tiver ; ou aspas (padrão CSV)
    private String campo(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}