package cl.jscarrera.taller.common;

public final class RutUtil {
    private RutUtil() {}

    /** Normaliza a formato "12345678-5" (sin puntos, DV en mayúscula). Retorna null si es inválido. */
    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String clean = input.replace(".", "").replace("-", "").replace(" ", "").toUpperCase();
        if (!clean.matches("\\d{7,8}[0-9K]")) {
            return null;
        }
        String body = clean.substring(0, clean.length() - 1);
        char dv = clean.charAt(clean.length() - 1);
        return dv == computeDv(body) ? body + "-" + dv : null;
    }

    private static char computeDv(String body) {
        int sum = 0;
        int factor = 2;
        for (int i = body.length() - 1; i >= 0; i--) {
            sum += (body.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int r = 11 - (sum % 11);
        return r == 11 ? '0' : r == 10 ? 'K' : (char) ('0' + r);
    }
}
