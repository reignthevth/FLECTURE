# FLECTURE

**FLECTURE** = follow_lecture. Sadece FUB için çalışma sitesi; plan 17.12.2026'da başlıyor (hedef 16.02.2027, sınav 23.02.2027). Tek dosya (`index.html`), GitHub Pages ile yayında.

- İlerleme bu repoda **durmaz**. Site, private `FLECTURE-data` reposundaki `data.json`'a senin token'ınla yazar (Genel › Senkron).
- Token sadece kullandığın tarayıcıda saklanır, bu repoya hiçbir zaman girmez.

## Work log (`worklog/`)

İş saati kaydı için küçük ayrı bir sayfa (alt çubuktaki `log`). Aynı private `FLECTURE-data` reposuna, ayrı bir dosyaya (`worklog.json`) yazar; FLECTURE'ın bu tarayıcıda kayıtlı bağlantısını kullanır, ayrıca token girmek gerekmez. Testler: `node worklog/test/run.js`.

## Güncelleme

`main`'e push'lanan her değişiklik yaklaşık bir dakika içinde sitede olur (Pages, `main` dalının kökünü yayınlar). Telefonda eski hali görürsen sayfayı yenile.
