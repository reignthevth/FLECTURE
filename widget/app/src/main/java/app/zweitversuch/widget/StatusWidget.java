package app.zweitversuch.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

public class StatusWidget extends AppWidgetProvider {
    static final String REFRESH = "app.zweitversuch.widget.REFRESH";

    private static final int FG = 0xFFD2CFC7, MUTED = 0xFF979BA2, OK = 0xFF9CCF8F, BAD = 0xFFE8877C;
    private static final int[] ROW = {R.id.row1, R.id.row2, R.id.row3};
    private static final int[] NAME = {R.id.n1, R.id.n2, R.id.n3};
    private static final int[] BADGE = {R.id.b1, R.id.b2, R.id.b3};
    private static final int[] SUB = {R.id.s1, R.id.s2, R.id.s3};

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (REFRESH.equals(intent.getAction())) refresh(ctx);
        else super.onReceive(ctx, intent);
    }

    /** Sistem bunu widget eklenince ve her 30 dakikada bir çağırır. */
    @Override
    public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) {
        refresh(ctx);
    }

    /** Önce eldeki veriyle çizer (gün değiştiyse bile doğru), sonra arka planda GitHub'dan tazeler. */
    private void refresh(Context context) {
        final Context ctx = context.getApplicationContext();
        render(ctx, true);
        if (!Store.configured(ctx)) return;
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                Store.sync(ctx);
            } finally {
                try {
                    render(ctx, false);
                } finally {
                    pr.finish();
                }
            }
        }).start();
    }

    static void render(Context ctx, boolean busy) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        int[] ids = m.getAppWidgetIds(new ComponentName(ctx, StatusWidget.class));
        if (ids.length > 0) m.updateAppWidget(ids, build(ctx, busy));
    }

    private static RemoteViews build(Context ctx, boolean busy) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget);
        SharedPreferences p = Store.p(ctx);
        boolean configured = Store.configured(ctx);
        String rep = p.getString(Store.REPORT, null), err = p.getString(Store.ERR, null);
        long at = p.getLong(Store.AT, 0);

        for (int id : ROW) rv.setViewVisibility(id, View.GONE);
        String msg = null;
        if (!configured) {
            msg = "Kurmak için dokun.";
        } else if (rep == null) {
            msg = err != null ? err : "Yükleniyor…";
        } else {
            try {
                List<Status.Row> rows = Status.rows(new JSONObject(rep), LocalDate.now());
                for (int i = 0; i < rows.size() && i < ROW.length; i++) {
                    Status.Row r = rows.get(i);
                    rv.setViewVisibility(ROW[i], View.VISIBLE);
                    rv.setTextViewText(NAME[i], r.name);
                    rv.setTextColor(NAME[i], courseColor(r.code));
                    rv.setTextViewText(BADGE[i], r.badge);
                    rv.setTextColor(BADGE[i], r.kind == Status.AHEAD ? OK : r.kind == Status.BEHIND ? BAD : r.kind == Status.EQ ? FG : MUTED);
                    rv.setTextViewText(SUB[i], r.sub);
                }
                if (rows.isEmpty()) msg = "Planda ders yok.";
            } catch (Exception e) {
                msg = "Veri okunamadı. Siteyi açıp bir kez kaydet.";
            }
        }
        rv.setViewVisibility(R.id.msg, msg != null ? View.VISIBLE : View.GONE);
        if (msg != null) rv.setTextViewText(R.id.msg, msg);

        /* sağ üst: son başarılı okuma; "!" = son deneme başarısız, eldeki veri gösteriliyor */
        String upd = busy && configured ? "…" : (err != null && rep != null ? "! " : "") + "↻" + (at > 0 ? " " + stamp(at) : "");
        rv.setTextViewText(R.id.upd, upd);
        rv.setTextColor(R.id.upd, err != null && rep != null && !busy ? BAD : MUTED);

        int fl = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent open = configured
                ? new Intent(Intent.ACTION_VIEW, Uri.parse(Store.site(ctx)))
                : new Intent(ctx, SetupActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(ctx, 0, open, fl));
        rv.setOnClickPendingIntent(R.id.upd, PendingIntent.getBroadcast(ctx, 1, new Intent(ctx, StatusWidget.class).setAction(REFRESH), fl));
        return rv;
    }

    private static int courseColor(String c) {
        switch (c) {
            case "F": return 0xFFA3C98A;
            case "G": return 0xFF86ACDC;
            case "E": return 0xFFBB9DDB;
            default: return FG;
        }
    }

    private static String stamp(long ms) {
        ZonedDateTime t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault());
        String hm = Status.two(t.getHour()) + ":" + Status.two(t.getMinute());
        return t.toLocalDate().equals(LocalDate.now()) ? hm : Status.dm(t.toLocalDate()) + " " + hm;
    }
}
