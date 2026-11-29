package school.sptech.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import school.sptech.config.Configuracao;
import school.sptech.model.Relatorio;
import school.sptech.model.ResumoComponente;
import school.sptech.model.ResumoDia;
import school.sptech.model.ResumoProcesso;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

// Pede ao Gemini uma análise em texto dos indicadores já calculados pelo relatório.
// Se a IA falhar, devolve null e o relatório sai sem essa seção.
public class AnaliseIa {

    private static final String URL_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int TENTATIVAS_POR_MODELO = 2;
    private static final int ESPERA_ENTRE_TENTATIVAS_MS = 5000;

    private final String chave;
    private final String modelo;
    private final String modeloReserva;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public AnaliseIa() {
        // A chave é opcional: sem ela, o relatório só não terá a análise por IA
        this.chave = Configuracao.get("GEMINI_API_KEY", null);
        this.modelo = Configuracao.get("GEMINI_MODELO", "gemini-3.5-flash");
        this.modeloReserva = Configuracao.get("GEMINI_MODELO_RESERVA", null);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    }

    public boolean estaConfigurada() {
        return chave != null;
    }

    // Devolve o texto da análise ou null se não foi possível gerar
    public String analisar(Relatorio relatorio) {
        if (!estaConfigurada()) {
            System.out.println("GEMINI_API_KEY não configurada: relatório sem análise por IA.");
            return null;
        }
        String pedido = montarPedido(relatorio);

        String texto = chamarModelo(modelo, pedido);
        if (texto == null && modeloReserva != null) {
            System.out.println("Tentando o modelo reserva: " + modeloReserva);
            texto = chamarModelo(modeloReserva, pedido);
        }
        return texto;
    }

    // ---------- Texto enviado para a IA (somente indicadores calculados) ----------

    private String montarPedido(Relatorio relatorio) {
        StringBuilder sb = new StringBuilder();
        sb.append("Você é um analista de infraestrutura. Analise os indicadores de um servidor monitorado.\n");
        sb.append("Regras:\n");
        sb.append("- Use SOMENTE os números abaixo. Não invente valores, causas ou eventos.\n");
        sb.append("- \"Sem dados\" ou \"—\" significa ausência de coleta, NUNCA zero.\n");
        sb.append("- Responda em português do Brasil, em texto simples, sem markdown, sem asteriscos.\n");
        sb.append("- Use exatamente 3 seções, cada uma iniciando com o título na própria linha:\n");
        sb.append("Comportamento:\nEvolução:\nSugestões:\n");
        sb.append("- Máximo de 3 frases por seção e no máximo 3 sugestões, cada uma em uma linha começando com \"- \".\n\n");

        sb.append("Período: ").append(relatorio.getPeriodoTexto()).append("\n");
        sb.append("Cobertura: ").append(relatorio.getCoberturaTexto()).append("\n\n");

        List<ResumoComponente> componentes = relatorio.getComponentes();
        for (int i = 0; i < componentes.size(); i++) {
            ResumoComponente c = componentes.get(i);
            sb.append("Componente: ").append(c.getNome()).append("\n");
            sb.append("  Limite atenção: ").append(c.getLimiteAtencaoTexto())
                    .append(" | Limite crítico: ").append(c.getLimiteCriticoTexto()).append("\n");
            sb.append("  Média: ").append(c.getMediaTexto())
                    .append(" | Pico: ").append(c.getPicoTexto()).append("\n");
            sb.append("  Tempo em atenção: ").append(c.getTempoAtencaoTexto())
                    .append(" | Tempo em crítico: ").append(c.getTempoCriticoTexto())
                    .append(" | Entradas em crítico: ").append(c.getEntradasTexto()).append("\n");
            sb.append("  Horário mais recorrente em atenção: ").append(c.getHorarioRecorrenteTexto()).append("\n");

            // Evolução dia a dia (dias sem coleta aparecem como "Sem dados")
            sb.append("  Por dia (data: média | tempo em atenção | entradas em crítico):\n");
            List<String> dias = relatorio.getDias();
            for (int d = 0; d < dias.size(); d++) {
                String dia = dias.get(d);
                ResumoDia resumo = c.getPorDia().get(dia);
                sb.append("    ").append(relatorio.formatarDia(dia)).append(": ");
                if (resumo == null || resumo.getMedia() == null) {
                    sb.append("Sem dados\n");
                } else {
                    sb.append(Formatador.percentual(resumo.getMedia()))
                            .append(" | ").append(Formatador.duracao(resumo.getMinutosAtencao()))
                            .append(" | ").append(c.entradasNoDia(dia)).append("\n");
                }
            }
            sb.append("\n");
        }

        List<ResumoProcesso> processos = relatorio.getProcessos();
        if (!processos.isEmpty()) {
            sb.append("Processos com maior uso médio de CPU (dias úteis | fim de semana):\n");
            int limite = Math.min(5, processos.size());
            for (int i = 0; i < limite; i++) {
                ResumoProcesso p = processos.get(i);
                sb.append("  ").append(p.getNome()).append(": ")
                        .append(p.getMediaUtilTexto()).append(" | ")
                        .append(p.getMediaFimSemanaTexto()).append("\n");
            }
        }
        return sb.toString();
    }

    // ---------- Chamada HTTP ao Gemini ----------

    private String chamarModelo(String nomeModelo, String pedido) {
        for (int tentativa = 1; tentativa <= TENTATIVAS_POR_MODELO; tentativa++) {
            try {
                HttpRequest requisicao = HttpRequest.newBuilder()
                        .uri(URI.create(URL_BASE + nomeModelo + ":generateContent"))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json")
                        .header("x-goog-api-key", chave) // a chave vai no cabeçalho, nunca na URL ou no log
                        .POST(HttpRequest.BodyPublishers.ofString(montarCorpo(pedido)))
                        .build();

                HttpResponse<String> resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofString());
                int status = resposta.statusCode();

                if (status == 200) {
                    String texto = extrairTexto(resposta.body());
                    if (texto == null) {
                        System.out.println("IA (" + nomeModelo + ") respondeu sem texto.");
                    }
                    return texto;
                }

                System.out.println("IA (" + nomeModelo + ") respondeu HTTP " + status
                        + " (tentativa " + tentativa + " de " + TENTATIVAS_POR_MODELO + ").");

                // 429 = limite estourado; 500/503 = instabilidade. Vale esperar e tentar de novo.
                // Outros códigos (400, 403, 404) não melhoram tentando de novo.
                if (status != 429 && status != 500 && status != 503) {
                    return null;
                }
            } catch (java.io.IOException e) {
                System.out.println("IA (" + nomeModelo + ") sem resposta: " + e.getClass().getSimpleName());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }

            if (tentativa < TENTATIVAS_POR_MODELO) {
                try {
                    Thread.sleep(ESPERA_ENTRE_TENTATIVAS_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return null;
    }

    // Monta o JSON: {"contents":[{"parts":[{"text":"..."}]}]}
    private String montarCorpo(String pedido) throws java.io.IOException {
        ObjectNode corpo = mapper.createObjectNode();
        ObjectNode parte = corpo.putArray("contents").addObject().putArray("parts").addObject();
        parte.put("text", pedido);
        return mapper.writeValueAsString(corpo);
    }

    // Lê candidates[0].content.parts[*].text
    private String extrairTexto(String json) throws java.io.IOException {
        JsonNode partes = mapper.readTree(json).path("candidates").path(0).path("content").path("parts");
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < partes.size(); i++) {
            texto.append(partes.get(i).path("text").asText(""));
        }
        String resultado = texto.toString().trim();
        return resultado.isEmpty() ? null : resultado;
    }
}