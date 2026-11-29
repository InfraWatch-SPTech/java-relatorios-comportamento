package school.sptech.service;

import school.sptech.model.Amostra;
import school.sptech.model.Limite;
import school.sptech.model.Processo;
import school.sptech.model.Relatorio;
import school.sptech.model.ResumoComponente;
import school.sptech.model.ResumoProcesso;
import school.sptech.model.Servidor;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Calcula os números do relatório com as mesmas regras da dashboard
public class CalculadoraRelatorio {

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
    private static final String[] COMPONENTES = {"cpu", "ram", "disco", "rede"};
    private static final String[] NOMES = {"CPU", "RAM", "Disco", "Rede"};
    private static final long CINCO_MINUTOS = 5 * 60 * 1000;

    // Retorna null quando o servidor não tem coleta válida
    public Relatorio calcular(Servidor servidor, List<Amostra> amostrasGold, int quantidadeDias) {
        List<Amostra> amostras = limpar(amostrasGold);
        if (amostras.isEmpty()) {
            return null;
        }

        // Janela = N dias completos (horário de Brasília) terminando no dia da ÚLTIMA coleta
        Amostra ultima = amostras.get(amostras.size() - 1);
        LocalDate ultimoDia = Instant.ofEpochMilli(ultima.getFim() - 1).atZone(BRASILIA).toLocalDate();
        LocalDate primeiroDia = ultimoDia.minusDays(quantidadeDias - 1);
        long inicioJanela = primeiroDia.atStartOfDay(BRASILIA).toInstant().toEpochMilli();
        long fimJanela = ultimoDia.plusDays(1).atStartOfDay(BRASILIA).toInstant().toEpochMilli();

        String geradoEm = ZonedDateTime.now(BRASILIA).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        Relatorio relatorio = new Relatorio(servidor, primeiroDia, ultimoDia, geradoEm);
        for (LocalDate dia = primeiroDia; !dia.isAfter(ultimoDia); dia = dia.plusDays(1)) {
            relatorio.getDias().add(dia.toString());
        }

        // Um resumo por componente que tem limite configurado no banco
        List<ResumoComponente> resumos = new ArrayList<>();
        for (int i = 0; i < COMPONENTES.length; i++) {
            Limite limite = servidor.getLimites().get(COMPONENTES[i]);
            if (limite != null) {
                resumos.add(new ResumoComponente(COMPONENTES[i], NOMES[i], limite));
            }
        }

        Map<String, ResumoProcesso> processos = new LinkedHashMap<>();
        List<String> diasComColeta = new ArrayList<>();
        Amostra anterior = null;

        for (int i = 0; i < amostras.size(); i++) {
            Amostra amostra = amostras.get(i);
            // Só considera a anterior se não houver lacuna entre as duas coletas
            Amostra seguida = (anterior != null && anterior.getFim() == amostra.getInicio()) ? anterior : null;
            anterior = amostra;

            if (amostra.getInicio() < inicioJanela || amostra.getInicio() >= fimJanela) {
                continue;
            }

            ZonedDateTime horario = Instant.ofEpochMilli(amostra.getInicio()).atZone(BRASILIA);
            String dia = horario.toLocalDate().toString();
            int hora = horario.getHour();
            double minutos = amostra.getMinutos();

            relatorio.adicionarMinutos(minutos);
            if (!diasComColeta.contains(dia)) {
                diasComColeta.add(dia);
            }

            for (int c = 0; c < resumos.size(); c++) {
                ResumoComponente resumo = resumos.get(c);
                Double valorAnterior = seguida == null ? null : seguida.getValor(resumo.getChave());
                resumo.registrar(amostra.getValor(resumo.getChave()), valorAnterior, minutos, dia, hora);
            }

            registrarProcessos(processos, amostra, minutos, diaUtilParaProcessos(horario.toLocalDate()));
        }

        relatorio.setDiasComColeta(diasComColeta.size());
        relatorio.getComponentes().addAll(resumos);

        // Top 5 processos por CPU média
        List<ResumoProcesso> listaProcessos = new ArrayList<>(processos.values());
        Collections.sort(listaProcessos);
        for (int i = 0; i < listaProcessos.size() && i < 5; i++) {
            relatorio.getProcessos().add(listaProcessos.get(i));
        }
        return relatorio;
    }

    // Ordena, descarta intervalos inválidos (> 5 min), linhas sem dados e sobreposições
    private List<Amostra> limpar(List<Amostra> amostrasGold) {
        List<Amostra> ordenadas = new ArrayList<>(amostrasGold);
        Collections.sort(ordenadas);

        List<Amostra> validas = new ArrayList<>();
        long fimAnterior = Long.MIN_VALUE;
        for (int i = 0; i < ordenadas.size(); i++) {
            Amostra a = ordenadas.get(i);
            long duracao = a.getFim() - a.getInicio();
            if (duracao <= 0 || duracao > CINCO_MINUTOS || !a.temAlgumValor()) {
                continue;
            }
            if (a.getInicio() < fimAnterior) {
                continue; // sobreposta a uma coleta já contada: não conta o mesmo tempo duas vezes
            }
            validas.add(a);
            fimAnterior = a.getFim();
        }
        return validas;
    }

    private void registrarProcessos(Map<String, ResumoProcesso> processos, Amostra amostra, double minutos, boolean diaUtil) {
        // Se o mesmo nome aparece duas vezes na coleta, vale a última leitura (não soma)
        Map<String, Double> vistos = new LinkedHashMap<>();
        for (int i = 0; i < amostra.getProcessos().size(); i++) {
            Processo p = amostra.getProcessos().get(i);
            if (p.getCpu() != null) {
                vistos.put(p.getNome(), p.getCpu());
            }
        }
        for (String nome : vistos.keySet()) {
            if (!processos.containsKey(nome)) {
                processos.put(nome, new ResumoProcesso(nome));
            }
            processos.get(nome).registrar(vistos.get(nome), minutos, diaUtil);
        }
    }

    // Igual à KPI da dashboard: segunda a sexta = dia útil; sábado e domingo = fim de semana
    private boolean diaUtilParaProcessos(LocalDate dia) {
        return dia.getDayOfWeek() != DayOfWeek.SATURDAY && dia.getDayOfWeek() != DayOfWeek.SUNDAY;
    }
}