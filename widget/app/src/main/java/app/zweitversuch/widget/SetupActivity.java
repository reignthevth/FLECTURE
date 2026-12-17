package app.zweitversuch.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import java.time.LocalDate;

public class SetupActivity extends Activity {
    private EditText owner, repo, token;
    private TextView out;
    private Button save;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.setup);
        owner = findViewById(R.id.owner);
        repo = findViewById(R.id.repo);
        token = findViewById(R.id.token);
        out = findViewById(R.id.out);
        save = findViewById(R.id.save);
        ((TextView) findViewById(R.id.intro)).setText("Widget, private veri reposundaki data.json'u okur.\n\n"
                + "En kolayı: telefonda siteyi aç, Genel › Senkron › \"Android widget'ına aktar\". "
                + "İstersen aşağıya elle de girebilirsin. Token sadece bu telefonda saklanır.");

        SharedPreferences p = Store.p(this);
        owner.setText(p.getString(Store.OWNER, ""));
        repo.setText(p.getString(Store.REPO, "FLECTURE-data"));
        if (!p.getString(Store.TOKEN, "").isEmpty()) token.setHint("Token kayıtlı (değiştirmek için yaz)");

        save.setOnClickListener(v -> save());
        Button pin = findViewById(R.id.pin);
        pin.setOnClickListener(v -> {
            AppWidgetManager m = AppWidgetManager.getInstance(this);
            if (m.isRequestPinAppWidgetSupported()) m.requestPinAppWidget(new ComponentName(this, StatusWidget.class), null, null);
            else out.setText("Bu ana ekran otomatik eklemeyi desteklemiyor. Ana ekrana uzun bas › Widget'lar › FLECTURE.");
        });

        if (!fromLink(getIntent()) && Store.configured(this)) test();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        fromLink(i);
    }

    /** zvwidget://setup?o=…&r=…&t=… : sitedeki linkten gelen ayarlar */
    private boolean fromLink(Intent i) {
        Uri u = i != null ? i.getData() : null;
        if (u == null || !"zvwidget".equals(u.getScheme())) return false;
        String o = u.getQueryParameter("o"), r = u.getQueryParameter("r"), t = u.getQueryParameter("t");
        if (o == null || r == null || t == null) return false;
        owner.setText(o);
        repo.setText(r);
        token.setText(t);
        save();
        return true;
    }

    private void save() {
        String o = owner.getText().toString().trim(), r = repo.getText().toString().trim(), t = token.getText().toString().trim();
        SharedPreferences p = Store.p(this);
        if (t.isEmpty()) t = p.getString(Store.TOKEN, "");
        if (!o.matches("[A-Za-z0-9-]{1,39}")) { out.setText("Kullanıcı adını kontrol et."); return; }
        if (!r.matches("[A-Za-z0-9_.-]{1,100}")) { out.setText("Repo adını kontrol et."); return; }
        if (t.isEmpty()) { out.setText("Token gerekli."); return; }
        p.edit().putString(Store.OWNER, o).putString(Store.REPO, r).putString(Store.TOKEN, t)
                .remove(Store.REPORT).remove(Store.AT).remove(Store.ERR).apply();
        token.setText("");
        token.setHint("Token kayıtlı (değiştirmek için yaz)");
        test();
    }

    private void test() {
        out.setText("Kontrol ediliyor…");
        save.setEnabled(false);
        new Thread(() -> {
            final String err = Store.sync(getApplicationContext());
            StatusWidget.render(getApplicationContext(), false);
            runOnUiThread(() -> {
                save.setEnabled(true);
                out.setText(err != null ? "Sorun: " + err : "Bağlandı.\n\n" + summary());
            });
        }).start();
    }

    private String summary() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Status.Row r : Status.rows(new JSONObject(Store.p(this).getString(Store.REPORT, "{}")), LocalDate.now()))
                sb.append(r.name).append("  ").append(r.badge).append(r.sub.isEmpty() ? "" : "  · " + r.sub).append('\n');
            return sb.toString();
        } catch (Exception e) {
            return "Veri okunamadı.";
        }
    }
}
