package school.sptech.config;

import io.github.cdimascio.dotenv.Dotenv;

// Lê as configurações do arquivo .env (ou das variáveis de ambiente do sistema)
public class Configuracao {

    private static final Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

    public static String get(String nome, String valorPadrao) {
        String valor = dotenv.get(nome);
        if (valor == null || valor.isBlank()) {
            return valorPadrao;
        }
        return valor.trim();
    }

    public static String obrigatoria(String nome) {
        String valor = get(nome, null);
        if (valor == null) {
            throw new IllegalStateException("Configure " + nome + " no arquivo .env");
        }
        return valor;
    }
}