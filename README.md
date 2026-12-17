# FLECTURE

**FLECTURE** = follow_lecture. FUB (Festkörperelektronik und Bauelemente, KIT) için çalışma sitesi: Ü1'den Ü13'e sıralı videolar ve Aufgabe'ler, her birinin altında konu anlatımı, üstünde de plana göre ne kadar önde ya da geride olduğun. Tek dosya (`index.html`), GitHub Pages ile yayınlanır.

Site: <https://reignthevth.github.io/FLECTURE/>

## Plan

- Başlangıç 17.12.2026 · hedef 16.02.2027 · sınav 23.02.2027, 11:00.
- Haftada 20 saat üç sınava bölünür. FUB'un payı %60: haftada 12 saat, önerilen düzen Pzt–Çar 4'er saat. Per–Cum Olasılık (WT) ve Mat 3 (HM3) içindir; onlar bu sitede tutulmaz.
- Hafta sonu ve Genel › Tatil'e eklenen günler sayılmaz.

## İlk kurulum (bir kez)

1. **Pages'i aç:** repo › Settings › Pages › Source: *Deploy from a branch* › Branch: `main`, klasör `/ (root)` › Save. Bir iki dakika sonra site yukarıdaki adreste açılır.
2. **Token al:** GitHub › Settings › Developer settings › [Fine-grained tokens](https://github.com/settings/personal-access-tokens/new) › Generate new token. Repository access: *Only select repositories* › `FLECTURE`. Permissions › Repository permissions › **Contents: Read and write**.
3. **Bağlan:** sitede Genel › Senkron › token'ı yapıştır › Bağlan. Telefonda da aynısını bir kez yap.

## İlerleme nereye kaydediliyor

- Doğrudan bu herkese açık repoya: `data` dalındaki `data.json`. Sadece ilerleme yazılır: işaretlediğin aşamalar, süreler, denemeler, notlar.
- Ayrı dal olduğu için `main` temiz kalır ve site her kayıtta yeniden yayınlanmaz. Dal silinirse site ilk kayıtta kendisi yeniden açar.
- Token yalnızca kullandığın tarayıcıda saklanır, repoya hiçbir zaman girmez. Bağlanmazsan ilerleme sadece o tarayıcıda durur; Genel › Yedek ile dışarı alabilirsin.

## Anlatımlar ve kaynaklar

- Konu videoları (İngilizce): Jordan Edmunds, [Quantum Mechanics](https://www.youtube.com/playlist?list=PLQms29D1RqeKKqbvpJVWhS_U3nPj18HPe) ve [Electronics I: Semiconductor Physics and Devices](https://www.youtube.com/playlist?list=PLQms29D1RqeKGBEW8La2a7YuN5_4pSV4k).
- Aufgabe çözüm anlatımları, Ü1–Ü7 (Almanca): BrainGain, [Übung Optik- und Festkörperelektronik](https://www.youtube.com/playlist?list=PLw4ovrnDAaquSvhmWuIBh_l6JOD-UPh1k).
- Tek tek videolar: BrainGain [Festkörperphysik](https://www.youtube.com/playlist?list=PLw4ovrnDAaquSHruM9wS6tAOgBLUcm4jO), Bruh-Ket [Festkörperphysik](https://www.youtube.com/playlist?list=PLKTFuXB49kSymUVL2HWXvE-h4QH8Foqdl).
- Yazılı anlatımlar WS 25/26 Übungsblätter'ına ve Musterlösung'larına göre yazıldı. Bu yılın Blatt'ları farklıysa başlıkları sitede kalemle düzeltebilir, FUB sekmesinin altından yeni Aufgabe ekleyebilirsin.
- Metinler `index.html` içinde: `FUBX` (Übung başına konu anlatımı), `AUFX` (Aufgabe), `VIDX` (video), `WALK` (çözüm anlatımı videoları).

## Güncelleme

`main`'e push'lanan her değişiklik yaklaşık bir dakika içinde sitede olur. Telefonda eski hali görürsen sayfayı yenile.
