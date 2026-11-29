package school.sptech.service;

import school.sptech.config.Configuracao;
import school.sptech.model.Servidor;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.File;

// Envia os relatórios para relatorios/NOME_DA_EMPRESA/ID_EQUIPAMENTO/
public class EnvioS3 {

    private final S3Client s3;

    public EnvioS3(S3Client s3) {
        this.s3 = s3;
    }

    public String enviar(File arquivo, Servidor servidor, String tipoConteudo) {
        String bucket = Configuracao.get("S3_BUCKET_RELATORIOS", Configuracao.obrigatoria("S3_BUCKET_GOLD"));
        String prefixo = Configuracao.get("S3_PREFIX_RELATORIOS", "relatorios/");
        if (!prefixo.endsWith("/")) {
            prefixo = prefixo + "/";
        }
        String chave = prefixo + servidor.getNomeEmpresa() + "/" + servidor.getIdEquipamento() + "/" + arquivo.getName();

        PutObjectRequest pedido = PutObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .contentType(tipoConteudo)
                .build();
        s3.putObject(pedido, RequestBody.fromFile(arquivo));
        return chave;
    }
}