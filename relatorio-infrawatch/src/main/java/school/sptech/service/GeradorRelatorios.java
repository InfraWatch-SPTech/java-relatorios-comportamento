package school.sptech.service;

import school.sptech.config.Configuracao;
import school.sptech.config.DBConnectionProvider;
import school.sptech.config.S3Provider;
import school.sptech.dao.ServidorDao;
import school.sptech.model.Amostra;
import school.sptech.model.Relatorio;
import school.sptech.model.Servidor;

import software.amazon.awssdk.services.s3.S3Client;

import java.io.File;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

// Junta tudo: banco -> Gold no S3 -> cálculo -> PDF + CSV -> S3
public class GeradorRelatorios {

    public void gerarTodos() {
        System.out.println("Iniciando a geração dos relatórios...");
        int dias = Integer.parseInt(Configuracao.get("RELATORIO_DIAS", "7"));
        String pastaLocal = Configuracao.get("PASTA_RELATORIOS_LOCAL", "relatorios-gerados");
        String dataHoje = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

        // Os clientes são criados a cada execução: pega credenciais atualizadas do .env
        ServidorDao servidorDao = new ServidorDao(new DBConnectionProvider().getConnection());
        S3Client s3 = new S3Provider().getS3Client();
        LeitorGold leitorGold = new LeitorGold(s3);
        EnvioS3 envioS3 = new EnvioS3(s3);
        CalculadoraRelatorio calculadora = new CalculadoraRelatorio();
        GeradorHtml geradorHtml = new GeradorHtml();
        ConversorPdf conversorPdf = new ConversorPdf();
        GeradorCsv geradorCsv = new GeradorCsv();
        AnaliseIa analiseIa = new AnaliseIa();

        List<Servidor> servidores = servidorDao.listarServidores();
        int gerados = 0;

        for (int i = 0; i < servidores.size(); i++) {
            Servidor servidor = servidores.get(i);
            String descricao = servidor.getNomeEmpresa() + " / " + servidor.getNome() + " (ID " + servidor.getIdEquipamento() + ")";

            // Um erro em um servidor não impede os outros
            try {
                List<Amostra> amostras = leitorGold.lerAmostras(servidor);
                Relatorio relatorio = calculadora.calcular(servidor, amostras, dias);
                if (relatorio == null) {
                    System.out.println("Sem Gold/coletas válidas, ignorado: " + descricao);
                    continue;
                }
                // Análise por IA: se falhar, o relatório sai sem essa seção
                try {
                    relatorio.setAnaliseIa(analiseIa.analisar(relatorio));
                } catch (RuntimeException e) {
                    System.out.println("Análise por IA ignorada em " + descricao + ": " + e.getClass().getSimpleName());
                }

                File pasta = new File(pastaLocal + File.separator + servidor.getNomeEmpresa()
                        + File.separator + servidor.getIdEquipamento());
                pasta.mkdirs();
                String nomeBase = "relatorio_comportamento_" + dataHoje;
                File pdf = new File(pasta, nomeBase + ".pdf");
                File csv = new File(pasta, nomeBase + ".csv");

                conversorPdf.converterHtmlParaPdf(geradorHtml.gerarHtmlRelatorio(relatorio), pdf.getPath());
                geradorCsv.gerar(relatorio, csv.getPath());

                System.out.println("Enviado: " + envioS3.enviar(pdf, servidor, "application/pdf"));
                System.out.println("Enviado: " + envioS3.enviar(csv, servidor, "text/csv; charset=utf-8"));
                gerados++;
            } catch (RuntimeException e) {
                System.err.println("Falha no relatório de " + descricao + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        s3.close();
        System.out.println("Relatórios gerados: " + gerados + " de " + servidores.size() + " servidores.");
    }
}