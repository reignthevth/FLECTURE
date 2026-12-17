package app.zweitversuch.widget;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * data.json içindeki "report" bloğundan ders başına ileri/geri durumu.
 * Sitedeki status() ile aynı hesap: delta = (bitirdiğin − bugüne kadarki plan) × toplam gün.
 * report.plan[gün] o günün SONUNDAKİ planı tutar; site "bugüne kadar"ı bugün hariç saydığı
 * için burada dünün değeri okunur.
 */
final class Status {
    static final int EQ = 0, AHEAD = 1, BEHIND = 2, WAIT = 3, OVER = 4;

    static final class Row {
        String code, name, badge, sub;
        int kind;
        double delta;
    }

    private Status() {}

    static List<Row> rows(JSONObject report, LocalDate today) throws JSONException {
        JSONArray cs = report.getJSONArray("courses");
        JSONObject names = report.optJSONObject("names");
        JSONObject total = report.getJSONObject("N");
        JSONObject done = report.getJSONObject("done");
        JSONObject plan = report.getJSONObject("plan");
        JSONObject exam = report.getJSONObject("exam");
        LocalDate start = LocalDate.parse(report.getString("start"));
        LocalDate yesterday = today.minusDays(1);

        List<Row> out = new ArrayList<>();
        for (int i = 0; i < cs.length(); i++) {
            String c = cs.getString(i);
            Row r = new Row();
            r.code = c;
            r.name = names != null ? names.optString(c, c) : c;
            LocalDate ex = LocalDate.parse(exam.getString(c));
            long left = ChronoUnit.DAYS.between(today, ex);
            double d = done.optDouble(c, 0);

            if (today.isAfter(ex)) {
                r.kind = OVER;
                r.badge = "sınav bitti";
                r.sub = "";
            } else if (today.isBefore(start)) {
                r.kind = WAIT;
                r.badge = "plan " + dm(start) + " başlıyor";
                r.sub = left + " gün";
            } else {
                double p;
                if (yesterday.isBefore(start)) {
                    p = 0;
                } else {
                    JSONObject day = plan.optJSONObject(yesterday.toString());
                    p = day != null ? day.optDouble(c, 1) : 1;
                }
                double x = (d - p) * total.optDouble(c, 0);
                r.delta = x;
                if (Math.abs(x) < .5) {
                    r.kind = EQ;
                    r.badge = "tam yerinde";
                } else if (x > 0) {
                    r.kind = AHEAD;
                    r.badge = "▲ " + fmtDays(x) + " gün önde";
                } else {
                    r.kind = BEHIND;
                    r.badge = "▼ " + fmtDays(x) + " gün geride";
                }
                r.sub = left == 0 ? "sınav bugün" : left + " gün";
            }
            out.add(r);
        }
        return out;
    }

    /** Sitedeki fmtDays: 10'dan küçükse bir ondalık (virgüllü), değilse tam sayı. */
    static String fmtDays(double x) {
        double a = Math.abs(x);
        if (a >= 10) return String.valueOf(Math.round(a));
        double r = Math.round(a * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.valueOf(r).replace('.', ',');
    }

    static String dm(LocalDate d) {
        return two(d.getDayOfMonth()) + "." + two(d.getMonthValue()) + ".";
    }

    static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    /** Private repodan data.json'un ham içeriği. Hata mesajları kullanıcıya gösterilir. */
    static String fetch(String owner, String repo, String token) throws IOException {
        URL u = new URL("https://api.github.com/repos/" + URLEncoder.encode(owner, "UTF-8") + "/"
                + URLEncoder.encode(repo, "UTF-8") + "/contents/data.json");
        HttpURLConnection c = (HttpURLConnection) u.openConnection();
        try {
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setUseCaches(false);
            c.setRequestProperty("Accept", "application/vnd.github.raw+json");
            c.setRequestProperty("Authorization", "Bearer " + token);
            c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            c.setRequestProperty("User-Agent", "zweitversuch-widget");
            int code = c.getResponseCode();
            if (code == 401) throw new IOException("Token geçersiz ya da süresi dolmuş.");
            if (code == 404) throw new IOException("Repo ya da data.json bulunamadı. Token bu repoyu görüyor mu?");
            if (code != 200) throw new IOException("GitHub hatası: " + code);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n);
                return new String(bo.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }
}
