package app.zweitversuch.widget;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;

/**
 * Widget hesabı siteyle aynı kalsın diye: fixture'lar sitenin kendi buildReport() çıktısı,
 * beklenen değerler sitenin o gün gösterdiği rozetler. CI'da APK derlenmeden önce çalışır.
 * Çalıştırma: javac -cp json.jar -d out app/src/main/java/app/zweitversuch/widget/Status.java test/StatusTest.java
 *             java -cp out:json.jar app.zweitversuch.widget.StatusTest test
 */
public class StatusTest {
    static int fails = 0;

    public static void main(String[] a) throws Exception {
        String dir = a.length > 0 ? a[0] : "test";
        JSONObject on = load(dir + "/report.json"), off = load(dir + "/report-emfw-off.json");

        eq(line(on, "2026-12-01"), "FUB [plan 07.12. başlıyor] 84 gün | GDÜ [plan 07.12. başlıyor] 114 gün | EMFW [plan 07.12. başlıyor] 100 gün");
        eq(line(on, "2026-12-07"), "FUB [▲ 2,7 gün önde] 78 gün | GDÜ [tam yerinde] 108 gün | EMFW [tam yerinde] 94 gün");
        eq(line(on, "2026-12-12"), "FUB [tam yerinde] 73 gün | GDÜ [▼ 1 gün geride] 103 gün | EMFW [▼ 1 gün geride] 89 gün");
        eq(line(on, "2027-01-15"), "FUB [▼ 15 gün geride] 39 gün | GDÜ [▼ 5,8 gün geride] 69 gün | EMFW [▼ 5,8 gün geride] 55 gün");
        eq(line(on, "2027-02-23"), "FUB [▼ 28 gün geride] sınav bugün | GDÜ [▼ 11 gün geride] 30 gün | EMFW [▼ 11 gün geride] 16 gün");
        eq(line(on, "2027-02-24"), "FUB [sınav bitti]  | GDÜ [▼ 11 gün geride] 29 gün | EMFW [▼ 12 gün geride] 15 gün");
        eq(line(on, "2027-03-26"), "FUB [sınav bitti]  | GDÜ [sınav bitti]  | EMFW [sınav bitti] ");

        /* EMFW kapalı: satır yok, günleri FUB ve GDÜ'ye dağılmış */
        eq(line(off, "2026-12-12"), "FUB [▼ 3 gün geride] 73 gün | GDÜ [▼ 1 gün geride] 103 gün");
        eq(line(off, "2027-01-15"), "FUB [▼ 20 gün geride] 39 gün | GDÜ [▼ 8,2 gün geride] 69 gün");

        eq(Status.fmtDays(3), "3");
        eq(Status.fmtDays(-2.54), "2,5");
        eq(Status.fmtDays(9.96), "10");
        eq(Status.fmtDays(12.5), "13");

        if (fails > 0) { System.out.println(fails + " test başarısız"); System.exit(1); }
        System.out.println("Hepsi geçti.");
    }

    static JSONObject load(String f) throws Exception {
        return new JSONObject(new String(Files.readAllBytes(Paths.get(f)), StandardCharsets.UTF_8));
    }

    static String line(JSONObject rep, String day) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (Status.Row r : Status.rows(rep, LocalDate.parse(day))) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(r.name).append(" [").append(r.badge).append("] ").append(r.sub);
        }
        return sb.toString();
    }

    static void eq(String got, String want) {
        if (got.equals(want)) return;
        fails++;
        System.out.println("BEKLENEN: " + want + "\nGELEN:    " + got + "\n");
    }
}
