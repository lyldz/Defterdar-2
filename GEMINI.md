# Antigravity Proje Talimatları & Kalıcı Hafıza (Defterdar)

- Her oturum başında ilk olarak `PROJE_REHBERI.md` dosyasını oku ve projenin mevcut durumunu buradan öğren.
- Yeni bir özellik eklendiğinde, sürüm yükseltildiğinde veya mimari değiştiğinde `PROJE_REHBERI.md` dosyasını güncel tut.
- Defterdar artık yalnızca **Python FastAPI API + Native Android (Jetpack Compose)** mimarisiyle çalışır; kaldırılmış olan web arayüzünü yeniden ekleme.
- Backend `app.py` Pydantic modelleri ile `DefterdarApi.kt` JSON alan adlarının birebir uyumlu olduğunu her değişiklikte doğrula.
- Test çalıştırırken canlı `data/defterdar.json` dosyasına dokunma; her zaman izole geçici dizin kullan.

## Uygulama İçi Güncelleyici & Kaldırmadan Direkt Kurulum Kuralları (Kalıcı Hafıza)
- **Kaldırmadan Üzerine Kurulum:** `applicationId = "com.defterdar.app"` ve GitHub Secrets kalıcı imzalama anahtarı (`DEFTERDAR_KEYSTORE_B64`, `DEFTERDAR_KEYSTORE_PASS`, `DEFTERDAR_KEY_ALIAS`, `DEFTERDAR_KEY_PASS`) kesinlikle değiştirilmez; her yeni sürümde `versionCode` kesinlikle büyütülür (`v101.10` = `10110`).
- **Arka Plan Sürüm Kontrolü (R8 Güvenli):** `WorkManager/Room` yerine Android'in yerleşik `JobScheduler` (`UpdateCheckJobService`) servisi kullanılır; `MainActivity.onCreate()` içinde `runCatching` ile güvenli başlatılır.
- **Doğrudan APK Kurulum Yolu:** İndirilen APK dosyaları `context.filesDir/updates/` klasörüne yazılır, `PK\x03\x04` (ZIP) başlığı doğrulanır ve `res/xml/file_paths.xml` içindeki `<files-path name="updates" path="updates/" />` + `REQUEST_INSTALL_PACKAGES` izniyle `FileProvider` üzerinden doğrudan sistem paket kurucusuna (`ACTION_VIEW`) iletilir.
- **Private Repo Proxy (Token APK'ya Gömülmez):** `lyldz/defterdar` private repodur. Android hiçbir zaman GitHub token taşımaz; `app.py` içindeki `/api/app/latest-release` ve `/api/app/download-apk/{tag}` uç noktaları sunucu tarafında `DEFTERDAR_GITHUB_TOKEN` / `GITHUB_TOKEN` / `GH_TOKEN` / `gh auth token` / `git remote` / `git credential fill` sırasıyla otomatik kimlik doğrulayarak APK'yı stream eder.
- **Bildirim & Marka Kimliği:** Uygulama logosu **Konsept A** (Kıvrımlı Defter "D" Monogramı), bildirim durum çubuğu ikonu **Bildirim A** (`ic_stat_defterdar.xml` — 24dp beyaz ayraçlı kalın "D") olarak standartlaştırılmıştır.
