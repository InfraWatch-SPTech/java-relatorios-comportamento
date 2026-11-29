package school.sptech.config;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

// Igual ao exemplo, mas aceitando as credenciais do .env (Learner Lab)
public class S3Provider {

    private final AwsCredentialsProvider credentials;

    public S3Provider() {
        String chave = Configuracao.get("AWS_ACCESS_KEY_ID", null);
        String segredo = Configuracao.get("AWS_SECRET_ACCESS_KEY", null);
        String token = Configuracao.get("AWS_SESSION_TOKEN", null);

        if (chave != null && segredo != null && token != null) {
            this.credentials = StaticCredentialsProvider.create(AwsSessionCredentials.create(chave, segredo, token));
        } else if (chave != null && segredo != null) {
            this.credentials = StaticCredentialsProvider.create(AwsBasicCredentials.create(chave, segredo));
        } else {
            // Sem chaves no .env: usa ~/.aws/credentials ou a role da EC2
            this.credentials = DefaultCredentialsProvider.create();
        }
    }

    public S3Client getS3Client() {
        return S3Client.builder()
                .region(Region.of(Configuracao.get("AWS_REGION", "us-east-1")))
                .credentialsProvider(credentials)
                .build();
    }
}