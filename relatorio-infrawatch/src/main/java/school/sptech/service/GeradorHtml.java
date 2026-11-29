package school.sptech.service;

import school.sptech.model.Relatorio;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

// Mesmo padrão do exemplo geracao-pdf-thymeleaf
public class GeradorHtml {

    private final TemplateEngine templateEngine;

    public GeradorHtml() {
        // Procura os templates em src/main/resources/templates/*.html
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        templateEngine = new TemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }

    public String gerarHtmlRelatorio(Relatorio relatorio) {
        Context contexto = new Context();
        contexto.setVariable("relatorio", relatorio);
        return templateEngine.process("relatorio-comportamento", contexto);
    }
}