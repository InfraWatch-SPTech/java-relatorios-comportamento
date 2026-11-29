package school.sptech;

import school.sptech.config.Configuracao;
import school.sptech.service.GeradorRelatorios;
import school.sptech.service.TarefaRelatorioDiario;

import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class Main {

    public static void main(String[] args) {
        GeradorRelatorios gerador = new GeradorRelatorios();

        // "java -jar relatorio-infrawatch.jar --agora" gera uma vez e encerra (para testar)
        if (args.length > 0 && args[0].equals("--agora")) {
            gerador.gerarTodos();
            return;
        }

        // Sem argumento: fica rodando e gera todo dia no horário configurado
        LocalTime horario = LocalTime.parse(Configuracao.get("RELATORIO_HORARIO", "08:00"));
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        new TarefaRelatorioDiario(scheduler, horario, gerador).agendarProxima();
    }
}