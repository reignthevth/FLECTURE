package app.zweitversuch.widget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

/** Ayarlar + son başarılı rapor (internet yokken de gün değişimini doğru göstermek için). */
final class Store {
    static final String OWNER = "owner", REPO = "repo", TOKEN = "token", REPORT = "report", AT = "at", ERR = "err";

    private Store() {}

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("zv", Context.MODE_PRIVATE);
    }

    static boolean configured(Context c) {
        SharedPreferences p = p(c);
        return !p.getString(OWNER, "").isEmpty() && !p.getString(REPO, "").isEmpty() && !p.getString(TOKEN, "").isEmpty();
    }

    static String site(Context c) {
        return "https://" + p(c).getString(OWNER, "").toLowerCase(java.util.Locale.ROOT) + ".github.io/FLECTURE/";
    }

    /** GitHub'dan çeker. Ana thread'de çağrılmaz. Başarılıysa null, değilse gösterilecek hata. */
    static String sync(Context c) {
        SharedPreferences p = p(c);
        if (!configured(c)) return "Kurulum gerekli.";
        try {
            String raw = Status.fetch(p.getString(OWNER, ""), p.getString(REPO, ""), p.getString(TOKEN, ""));
            JSONObject rep = new JSONObject(raw).optJSONObject("report");
            if (rep == null) throw new IOException("data.json içinde rapor yok. Siteyi açıp bir kez kaydet.");
            p.edit().putString(REPORT, rep.toString()).putLong(AT, System.currentTimeMillis()).remove(ERR).commit();
            return null;
        } catch (JSONException e) {
            return fail(p, "data.json okunamadı.");
        } catch (IOException e) {
            boolean net = e instanceof java.net.UnknownHostException || e instanceof java.net.SocketTimeoutException
                    || e instanceof java.net.ConnectException || e instanceof javax.net.ssl.SSLException;
            return fail(p, net || e.getMessage() == null ? "İnternet yok." : e.getMessage());
        } catch (RuntimeException e) {
            return fail(p, "Beklenmeyen hata: " + e);
        }
    }

    private static String fail(SharedPreferences p, String msg) {
        p.edit().putString(ERR, msg).commit();
        return msg;
    }
}
