package school.sptech.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Formatação usada no PDF e no CSV
public class Formatador {

    private static final Locale BRASIL = Locale.of("pt", "BR");

    public static String duracao(double minutos) {
        long total = Math.round(minutos);
        long horas = total / 60;
        long resto = total % 60;
        if (horas == 0) {
            return resto + "min";
        }
        return horas + "h " + String.format("%02d", resto) + "min";
    }

    public static String percentual(double valor) {
        return String.format(BRASIL, "%.1f%%", valor);
    }

    // Número com vírgula, para o CSV abrir certo no Excel em português
    public static String decimal(Double valor) {
        if (valor == null) {
            return "";
        }
        return String.format(BRASIL, "%.2f", valor);
    }

    public static String limite(Double valor) {
        if (valor == null) {
            return "—";
        }
        return String.format(BRASIL, "%.0f%%", valor);
    }

    public static String data(LocalDate data) {
        return data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public static String diaCurto(String diaIso) {
        LocalDate data = LocalDate.parse(diaIso);
        String semana = data.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, BRASIL);
        return data.format(DateTimeFormatter.ofPattern("dd/MM")) + " (" + semana.replace(".", "") + ")";
    }
}