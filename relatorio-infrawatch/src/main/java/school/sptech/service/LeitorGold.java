package school.sptech.service;

import school.sptech.config.Configuracao;
import school.sptech.model.Amostra;
import school.sptech.model.Processo;
import school.sptech.model.Servidor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Lê a Gold mais recente do servidor: gold/NOME_DA_EMPRESA/ID_EQUIPAMENTO/dashboard_*.json
public class LeitorGold {

    private final S3Client s3;
    private final ObjectMapper mapper = new ObjectMapper();

    public LeitorGold(S3Client s3) {
        this.s3 = s3;
    }

    public List<Amostra> lerAmostras(Servidor servidor) {
        String bucket = Configuracao.obrigatoria("S3_BUCKET_GOLD");
        String prefixoGold = Configuracao.get("S3_PREFIX_GOLD", "gold/");
        if (!prefixoGold.endsWith("/")) {
            prefixoGold = prefixoGold + "/";
        }
        String pasta = prefixoGold + servidor.getNomeEmpresa() + "/" + servidor.getIdEquipamento() + "/";

        String chave = buscarArquivoMaisRecente(bucket, pasta);
        if (chave == null) {
            return new ArrayList<>(); // servidor ainda sem Gold
        }

        GetObjectRequest pedido = GetObjectRequest.builder().bucket(bucket).key(chave).build();
        ResponseBytes<GetObjectResponse> arquivo = s3.getObjectAsBytes(pedido);
        try {
            return converter(mapper.readTree(arquivo.asByteArray()), servidor.getIdEquipamento());
        } catch (IOException e) {
            throw new RuntimeException("Gold inválida em " + chave + ": " + e.getMessage());
        }
    }

    // Mesmo critério do site: o dashboard_*.json modificado por último
    private String buscarArquivoMaisRecente(String bucket, String pasta) {
        String maisRecente = null;
        long dataMaisRecente = 0;
        String token = null;

        do {
            ListObjectsV2Request pedido = ListObjectsV2Request.builder()
                    .bucket(bucket).prefix(pasta).continuationToken(token).build();
            ListObjectsV2Response resposta = s3.listObjectsV2(pedido);

            for (S3Object objeto : resposta.contents()) {
                String nome = objeto.key().substring(pasta.length());
                if (!nome.matches("dashboard_\\d{4}[-_]\\d{2}[-_]\\d{2}_\\d{2}-\\d{2}-\\d{2}\\.json")) {
                    continue;
                }
                long modificado = objeto.lastModified().toEpochMilli();
                if (maisRecente == null || modificado > dataMaisRecente) {
                    maisRecente = objeto.key();
                    dataMaisRecente = modificado;
                }
            }
            token = resposta.isTruncated() ? resposta.nextContinuationToken() : null;
        } while (token != null);

        return maisRecente;
    }

    // Público para poder testar com um arquivo local
    public List<Amostra> converter(JsonNode gold, Integer idEquipamento) {
        List<Amostra> amostras = new ArrayList<>();
        JsonNode lista = gold.get("amostras");
        if (lista == null || !lista.isArray()) {
            return amostras;
        }

        for (JsonNode item : lista) {
            if (!item.path("servidor_id").asText().equals(String.valueOf(idEquipamento))) {
                continue;
            }
            try {
                long inicio = OffsetDateTime.parse(item.get("inicio").asText()).toInstant().toEpochMilli();
                long fim = OffsetDateTime.parse(item.get("fim").asText()).toInstant().toEpochMilli();
                Amostra amostra = new Amostra(inicio, fim,
                        percentual(item.get("cpu")), percentual(item.get("ram")),
                        percentual(item.get("disco")), percentual(item.get("rede")));

                JsonNode processos = item.get("processos");
                if (processos != null && processos.isArray()) {
                    for (JsonNode p : processos) {
                        String nome = p.path("nome").asText("").trim();
                        if (!nome.isEmpty()) {
                            amostra.getProcessos().add(new Processo(nome,
                                    consumoProcesso(p.get("cpu")), consumoProcesso(p.get("ram"))));
                        }
                    }
                }
                amostras.add(amostra);
            } catch (RuntimeException e) {
                // Linha com data inválida: ignora e segue
            }
        }
        return amostras;
    }

    // Aceita só números de 0 a 100. null significa "sem dado", não zero.
    private Double percentual(JsonNode valor) {
        if (valor == null || !valor.isNumber()) {
            return null;
        }
        double numero = valor.asDouble();
        if (numero < 0 || numero > 100) {
            return null;
        }
        return numero;
    }

    // CPU de processo pode passar de 100% (vários núcleos): só não aceita negativo
    private Double consumoProcesso(JsonNode valor) {
        if (valor == null || !valor.isNumber() || valor.asDouble() < 0) {
            return null;
        }
        return valor.asDouble();
    }
}