package cl.asti.agroalerta.util;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Utilidades de formato y cálculo compartidas por los servicios. */
public final class Formato {
    private Formato() {}

    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    public static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZONA);
    public static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZONA);
    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyMMdd").withZone(ZONA);

    private static final Locale CL = Locale.forLanguageTag("es-CL");

    public static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    public static double r1(double v) { return Math.round(v * 10) / 10.0; }
    public static String f1(double v) { return String.format(CL, "%.1f", v); }
    public static String f0(double v) { return String.format(CL, "%.0f", v); }
}
