package school.sptech.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

// Mesmo padrão do exemplo, mas avisando quem chamou se der erro
public class ConversorPdf {

    public void converterHtmlParaPdf(String html, String caminhoArquivo) {
        try (OutputStream arquivo = new FileOutputStream(caminhoArquivo)) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(arquivo);
            builder.run();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar o PDF: " + e.getMessage());
        }
    }
}