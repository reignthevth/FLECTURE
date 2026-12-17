# FLECTURE

**FLECTURE** = follow_lecture. Sadece FUB için çalışma sitesi; plan 17.12.2026'da başlıyor (hedef 16.02.2027, sınav 23.02.2027). Tek dosya (`index.html`), GitHub Pages ile yayında.

- İlerleme bu repoda **durmaz**. Site, private `FLECTURE-data` reposundaki `data.json`'a senin token'ınla yazar (Genel › Senkron).
- Token sadece kullandığın tarayıcıda saklanır, bu repoya hiçbir zaman girmez.

## Work log (`worklog/`)

İş saati kaydı için küçük ayrı bir sayfa (alt çubuktaki `log`). Aynı private `FLECTURE-data` reposuna, ayrı bir dosyaya (`worklog.json`) yazar; FLECTURE'ın bu tarayıcıda kayıtlı bağlantısını kullanır, ayrıca token girmek gerekmez. Testler: `node worklog/test/run.js`.

## Güncelleme

`main`'e push'lanan her değişiklik yaklaşık bir dakika içinde sitede olur (Pages, `main` dalının kökünü yayınlar). Telefonda eski hali görürsen sayfayı yenile.

## Android widget (`widget/`)

Ana ekranda FUB'da plana göre kaç gün önde / geride olduğunu gösteren küçük bir uygulama. Sitedeki "Durum" rozetleriyle aynı hesabı yapar; veriyi yine private `data.json`'dan okur.

- **Kurulum:** telefonda [zweitversuch-widget.apk](../../releases/download/widget/zweitversuch-widget.apk) dosyasını indirip kur (tarayıcıya "bilinmeyen uygulama yükleme" izni gerekir).
- **Bağlama:** telefonda siteyi aç › Genel › Senkron › **Android widget'ına aktar**. Repo ve token uygulamaya geçer; elle yazmak gerekmez.
- **Ekleme:** uygulamada "Ana ekrana widget ekle" ya da ana ekrana uzun bas › Widget'lar › FLECTURE.
- Widget 30 dakikada bir kendini yeniler (Android'in izin verdiği en kısa aralık). Sağ üstteki `↻`'ye dokununca hemen yeniler, başka bir yerine dokununca siteyi açar.
- `widget/` altında bir şey değişince `.github/workflows/widget.yml` APK'yı yeniden derler ve aynı linke koyar. İmza anahtarı repoda değil, `WIDGET_KS_B64` / `WIDGET_KS_PASS` secret'larında durur.
