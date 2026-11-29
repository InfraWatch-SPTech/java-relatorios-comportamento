package school.sptech.service;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// Mesmo padrão do exemplo TarefaDiaria (passo07 do agendamento)
public class TarefaRelatorioDiario implements Runnable {

    private final ScheduledExecutorService scheduler;
    private final LocalTime horario;
    private final GeradorRelatorios gerador;

    public TarefaRelatorioDiario(ScheduledExecutorService scheduler, LocalTime horario, GeradorRelatorios gerador) {
        this.scheduler = scheduler;
        this.horario = horario;
        this.gerador = gerador;
    }

    public void agendarProxima() {
        // Usa o horário de Brasília mesmo se a EC2 estiver em UTC
        ZonedDateTime agora = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));
        ZonedDateTime proximaExecucao = agora.with(horario).withSecond(0).withNano(0);

        if (!proximaExecucao.isAfter(agora)) {
            proximaExecucao = proximaExecucao.plusDays(1);
        }

        Duration espera = Duration.between(agora, proximaExecucao);
        System.out.println("Próxima geração de relatórios: " + proximaExecucao.toLocalDateTime());

        scheduler.schedule(this, espera.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public void run() {
        try {
            gerador.gerarTodos();
        } catch (RuntimeException e) {
            System.err.println("Erro na geração dos relatórios: " + e.getMessage());
        } finally {
            if (!scheduler.isShutdown()) {
                agendarProxima();
            }
        }
    }
}