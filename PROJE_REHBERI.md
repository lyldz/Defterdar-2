# Defterdar — Proje Rehberi & Mimari Dokümantasyonu

> **Son Güncelleme:** 2026-12-01 • **Aktif Sürüm:** `v101.11` (`versionCode = 10111`) • **Ana Dal:** `main` • **Yedek Dalı:** `backup/pre-redesign-v100.06`

---

## 1. Proje Ne Yapar? (Gerçek Mimari & Çalışma Mantığı)

**Defterdar**, kişisel ve ortak ev muhasebesini yöneten **saf REST API (Python / FastAPI) + Native Android (Kotlin / Jetpack Compose)** mimarili bir finans takip sistemidir. (Eski `static/` web arayüzü `v101.01` ile kaldırılmıştır; uygulama yalnızca Native Android üzerinden kullanılır.)

### Temel Çalışma Mantığı
1. **Tek Doğruluk Kaynağı (JSON Defteri):** Tüm finansal veriler sunucuda [`data/defterdar.json`](data/defterdar.json) dosyasında atomik yazma (`_atomic_write_json` + `_FILE_LOCK`) ile saklanır. Günlük otomatik yedekler `data/backups/`, dönem kapanış mühürleri `data/closings/`, yüklenen fiş fotoğrafları `uploads/` klasöründe tutulur.
2. **Dönem Hesabı (15'i–14'ü / Özelleştirilebilir 1–31):** `accounting.py` maaş/hesap dönemini `cycle_start_day` (varsayılan `15`, kısa aylarda ay sonuna güvenli uyarlama) bazında hesaplar. Cüzdan nakit dengesi:
   - `Hesapta Kalan Net Para = (Açılış Bakiyesi + Tüm Gelirler) - (Banka Kesintileri + Nakit/Banka Harcamaları + Kart Ödemeleri + Elden Borç Ödemeleri)`
   - Kredi kartı harcamaları ekstre ödenene kadar nakit bakiyeden düşmez; `Kartlarda Biriken` olarak ayrı izlenir.
3. **Otomatik Kural Motoru (`rules.py`):** `enforce_special_rules` açıkken Ev Faturaları ve Bina Aidatı her zaman **Ortak Ev (`ortak`)**, Vodafone Cep Faturası ve Taş Ocağı Yemek Parası her zaman **Şahsi (`sahsi`)** olarak kilitlenir (`lock_scope = true`). Market isimleri `#BİM`, `#A101` vb. etiketlere normalize edilir; alışveriş poşetleri (`is_bag`) ayrıca sayılır.
4. **Fiş / PDF OCR Akışı (`pdf_parser.py`):** Android kamera veya galeriden fotoğraf/PDF yükler (`POST /api/parse-pdf`) → sunucu fotoğrafı `uploads/` altına kaydeder, otomatik kırpar/döndürür, OCR ile kalemleri ayıklar ve `image_filename` ile döner → kullanıcı önizlemede kalemleri/kapsamı düzenleyip kaydeder (`POST /api/receipts/bulk`).
5. **Android İstemci Mimarisi (MVVM + Modern Fintech Aydınlık):**
   - `MainActivity` (`SystemBarStyle.light`) → `DefterdarApp` (`DefterdarViewModel` + `StateFlow<DefterdarUiState>`).
   - Oturum cookie tabanlıdır (`CookieManager` + `/api/auth/login`, `/api/auth/status`, `/api/auth/logout`).
   - `LifecycleEventObserver` arka planda geçen süreyi ölçerek `autoLockMinutes` dolduğunda uygulamayı otomatik kilitler.
   - Sunucu adresi (`server_url`) cihazda `SharedPreferences("defterdar_prefs")` içinde kalıcı tutulur.

---

## 2. Klasör ve Dosya Yapısı

### A. Sunucu & Backend (Python / FastAPI)
| Dosya / Klasör | Görev |
|---|---|
| `app.py` | FastAPI uygulaması ve 26+ REST uç noktası (auth, ledger, expenses CRUD, bulk receipts, uploads, incomes/payroll, deductions, credit cards, hand debts, gold prices, aidat, settlements, categories, settings export/import/reset, parse-pdf, kilitli `github-sync`). |
| `accounting.py` | 15'i–14'ü (1–31) dönem hesabı, canlı cüzdan bakiyesi, ortak/şahsi ayrımı, 2. kullanıcı gizlilik izolasyonu, altın/döviz TL dönüşümü, aylık fatura/aidat/Taş Ocağı özetleri ve otomatik dönem kapanış arşivi. |
| `rules.py` | Kategori grupları (`CATEGORY_GROUPS`), otomatik kategori/poşet tespiti, market etiketi normalizasyonu ve zorunlu Ortak/Şahsi kural motoru. |
| `settings_schema.py` | Merkezi ayar şeması, tip güvenliği/sınır temizleme (`sanitize_settings`), JSON dışa/içe aktarma ve varsayılanlara sıfırlama. |
| `storage.py` | `data/defterdar.json` atomik okuma/yazma, PIN hash (`SHA-256`), günlük otomatik yedekleme ve dönem kapanış kayıtları. |
| `pdf_parser.py` | PDF metin çıkarma ve fiş fotoğrafı ön işleme (otomatik kırpma/döndürme) + OCR kalem ayıklayıcı. |
| `test_settings.py` | Ayarlar şeması, toggle kalıcılığı, 1–31 dönem reaktivitesi ve JSON yedekleme birim testleri (`5/5 OK`). |
| `data/` & `uploads/` | Aktif defter (`defterdar.json`), günlük yedekler (`backups/`), dönem kapanışları (`closings/`) ve fiş görselleri (`uploads/`). |

### B. Android Uygulaması (Kotlin / Jetpack Compose — `android/app/`)
| Dosya / Klasör | Görev |
|---|---|
| `build.gradle.kts` & `proguard-rules.pro` | `applicationId = "com.defterdar.app"`, `minSdk = 24`, `targetSdk = 35`, `compileSdk = 36`, `v101.03`, R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) ve GitHub Secrets kalıcı release imzası. |
| `src/main/AndroidManifest.xml` | `INTERNET`, `CAMERA` izinleri, `FileProvider`, `allowBackup = false` ve `res/xml/network_security_config.xml`. |
| `MainActivity.kt` | Edge-to-edge + `SystemBarStyle.light` (karanlık modlu cihazlarda üst/alt sistem ikon kontrastı) ve `DefterdarTheme`. |
| `data/DefterdarApi.kt` | Tüm backend modelleri (`LedgerSnapshot`, `ExpenseItem`, `AidatItem`, `HandDebtItem`, `CreditCardItem`, `IncomeItem`, `BankDeductionItem`, `TasOcagiRecord`, `MonthlyBillGroup`, `AppSettings` vb.) ve `HttpURLConnection` REST istemcisi. |
| `ui/viewmodel/DefterdarViewModel.kt` | Yaşam döngüsüne dayanıklı MVVM state yönetimi, açılış auth kontrolü, `privacyModeDefault`, `autoLockMinutes`, dönem seçimi ve pull-to-refresh. |
| `ui/DefterdarScreens.kt` | Ana uygulama kabuğu (`DefterdarApp`), sade beyaz `TopAppBar` + Dönem Seçici BottomSheet, merkez vurgulu 5 sekmeli `NavigationBar`, `BackHandler`, ağ hata bandı ve silme sonrası **Geri Al (Undo)** destekli `SnackbarHost`. |
| `ui/screens/PinLockScreen.kt` | Sakin Arduvaz Aydınlık PIN ekranı, animasyonlu PIN noktaları, dairesel tuş takımı, kaydırılabilir yatay mod uyumu ve canlı URL doğrulamalı kalıcı Sunucu Bağlantısı çekmecesi. |
| `ui/screens/OverviewScreen.kt` | Mat arduvaz Hero bakiye kartı (Net Bakiye + Gelir/Gider/Kart üçlüsü), hızlı işlem şeridi (`Gider Ekle`, `Gelir Ekle`, `Fiş Tara`), 2x2 dönem özeti, tıklanabilir kategori dağılımı/günlük harcama grafikleri, açılır-kapanır bütçe/tekrarlayan kartları, tıklanabilir market etiketleri ve son işlemler. |
| `ui/screens/ExpensesScreen.kt` | Fiş bazlı akordeon gruplama, arama, aktif filtre toplamı + *"Filtreleri Temizle"* sıfırlama, Kapsam/Fotoğraflı Fişler/Kategori filtreleri, kapsam değiştirme yükleniyor göstergesi, `EditExpenseBottomSheet` (`DatePickerDialog`, validasyon, çift tıklama koruması), `confirmBeforeDelete` onaylı + **Geri Al** destekli silme ve güvenli `ReceiptPhotoDialog`. |
| `ui/screens/EntryScreen.kt` | 2–3 dokunuşluk Hızlı Harcama varsayılanlı (`mode=0`) 5 modlu veri giriş merkezi: Hızlı Harcama (hızlı tutar/kategori çipleri, `DateField`, form sıfırlama), Fiş/PDF OCR (48dp satır silme, kart/nakit, `image_filename`), Fatura & Aidat (ayrı tekrarlayan durumları), Maaş/Ek Gelir/Kesinti ve Elden/Altın Borcu & Kredi Kartı. |
| `ui/screens/BillsScreen.kt` | Ödenmemiş aidat özeti, yükleniyor korumalı aidat ödeme + onaylı/Geri Al destekli silme, ay ay açılır ve satır bazında düzenlenip silinebilen Ev & Vodafone fatura dökümü. |
| `ui/screens/DebtsScreen.kt` | Canlı 8'li Altın/Döviz kur şeridi & güncelleme çekmecesi, 48dp erişilebilir alt sekme/aksiyon tuşları, `DateField` + canlı doğrulamalı ödeme/mahsuplaşma çekmeceleri ve onaylı/Geri Al destekli silme. |
| `ui/screens/SettingsScreen.kt` | 5 gruplu ayar kartları, yükleniyor göstergeli ve çift tıklama korumalı tüm aksiyon butonları, URL/PIN canlı doğrulama, vektör ok ikonlu kategori sıralama/gizleme, Private GitHub yedekleme, JSON dışa/içe aktarma ve sıfırlama. |
| `ui/components/DefterdarComponents.kt` & `ui/Formatters.kt` | Ortak UI bileşenleri (`DefterdarCard`, `DefterdarPrimaryButton`, `DateField`, `CategoryPickerDialog`, `EditRecordSheet`, `SectionHeader`, `StatusPill`) ve para/tarih/URL doğrulayıcıları. |
| `ui/theme/{Color,Type,Theme}.kt` | Sakin kırık beyaz (`#F7F7F5`) & derin arduvaz (`#142033` / `#1E3A5F`) renk paleti, yerel `Plus Jakarta Sans` + `Inter` fontları (`res/font/`) ve `tabular-nums` para tipografisi. |
| `src/test/.../FormattersTest.kt` | Para birimi, gizli mod maskeleme, ISO tarih, yıl-ay ve sunucu URL doğrulama birim testleri (`7/7`). |

### C. CI/CD
| Dosya | Görev |
|---|---|
| `.github/workflows/android.yml` | `main` push veya `v*` tag geldiğinde Python testleri + Android unit testleri + R8 imzalı Release APK derler ve `v*` tag'de otomatik GitHub Release yayınlar. |

---

## 3. Tamamlanan Özellikler & Yapılacak İşler

### Tamamlananlar
- [x] Modern Fintech Aydınlık tasarım sistemi (`Color`, `Type`, `Theme`, `DefterdarComponents`) ve %100 vektör ikon seti (sıfır emoji).
- [x] `DefterdarViewModel` (ekran döndürme koruması, `lockEnabled`, `privacyModeDefault`, `autoLockMinutes`, dinamik para birimi, `BackHandler`, Pull-to-Refresh, sessiz güncelleme kontrolü).
- [x] Animasyonlu PIN Kilit Ekranı (tuş haptik geri bildirimi, hatalı PIN yatay shake animasyonu, kalıcı Sunucu URL ayarı ve şema doğrulaması).
- [x] Genel Bakiye: Çok katmanlı lacivert-zümrüt Hero kartı + dönem ritmi ilerleme çubuğu, Dönem Seçici (15'i–14'ü), dönem başı kapanış bandı, dikkat şeridi, kategori dağılımı/günlük harcama grafikleri (`Charts.kt`), bütçe limitleri & tekrarlayan işlemler (`Planning.kt`), market ilerleme çubukları, poşet takibi ve kategori rozetli (`CategoryBadge`) son işlemler.
- [x] Harcamalar & Fişler: Fiş bazlı akordeon gruplama, arama, "Fotoğraflı Fişler" filtresi, harcama düzenleme BottomSheet'i, `confirmBeforeDelete` onaylı silme, yüksek çözünürlüklü güvenli fiş fotoğrafı görüntüleyici (`decodeSampledBitmap`).
- [x] Tam CRUD Veri Giriş Merkezi: Fiş/PDF OCR (`image_filename` kalıcı kaydı + satır silme + kart seçimi), Manuel Harcama, Ev Faturası, Vodafone, Aidat (`month_key`), Maaş/KMH, Ek Gelir, Banka Kesintisi, Elden/Altın Borcu (`borrowed_amount`) ve Kredi Kartı.
- [x] Borçlar & Altın: Canlı 8'li kur güncelleme, ödeme ilerleme çubukları, tek tıkla ödeme, Taş Ocağı & Maaş/Kesinti listeleri, tüm kayıtlar için düzenleme (`EditRecordSheet`) ve onaylı silme.
- [x] **v101.07 — Yeni Marka Logosu & Bildirim İkonu:** Kıvrımlı Defter "D" Monogramı (`ic_launcher_*`, `ic_brand_badge.xml`, `mipmap-*/*.webp`) ve 24dp yüksek okunurluklu ayraçlı kalın "D" bildirim ikonu (`ic_stat_defterdar.xml`).
- [x] **v101.07 — Güncelleme Bildirimi & Uygulama İçi Güncelleyici:** Backend `GET /api/app/latest-release` + `GET /api/app/download-apk/{tag}` güvenli proxy, Android `WorkManager` (`UpdateCheckWorker`, 6 saatte bir sessiz kontrol + `NotificationHelper` sistem bildirimi), ana ekran güncelleme bandı, canlı indirme çubuklu `UpdateAvailableSheet`, `FileProvider` tek tıkla APK kurulumu ve Ayarlar → *"Güncellemeleri Denetle"*.
- [x] **v101.07 — Görsel & UX İyileştirmeleri:** Fintech Shimmer Skeleton (`DefterdarLoadingSkeleton`), sekmeler arası `Crossfade` geçişi, Hero gradient + dönem ilerleme çubuğu, kategori rozetleri ve haptik/shake PIN ekranı.
- [x] **v101.08 (Faz 4) — Çevrimdışı Önbellek & Sunucu Bağlantı Testi:** `LedgerCache.kt` ile ağ yokken salt-okunur *"Çevrimdışı Önizleme"* bandı; PIN ekranı ve Ayarlar'da canlı gecikme (ms) gösteren *"Bağlantıyı Test Et"* aracı.
- [x] **v101.08 (Faz 4) — PIN & Kullanıcı Yönetimi, Mahsuplaşma, Kategori Sıralama/Gizleme:** Ayarlar'dan 1./2. kullanıcı PIN & ad güncelleme (`PUT /api/auth/settings`), Borçlar'dan Ortak Ev Mahsuplaşma (`POST /api/settlements`) ve Ayarlar'dan kategori yukarı/aşağı sıralama + gizleme (`PUT /api/categories/reorder`, `POST /api/categories/toggle-hide`).
- [x] **Sakin UI (Calm UI) & Tam Fonksiyonel Denetim:** Kırık beyaz + derin arduvaz tema, yerel `Plus Jakarta Sans` & `Inter` tipografisi, 6 yeni tutarlı vektör ikonu, 2–3 dokunuşluk Hızlı Harcama varsayılan girişi, tüm silme işlemlerinde onay diyaloğu + **Geri Al (Undo)** Snackbar, `EditExpenseBottomSheet` kilitlenen `isSaving` hatasının giderilmesi, ay ay fatura satırlarına düzenle/sil eklenmesi, tıklanabilir grafik/market/son işlem akışları, tüm formlarda canlı validasyon + `DefterdarPrimaryButton` yükleniyor durumu ve tüm dokunma alanlarının `48dp` standardına çıkarılması.
- [x] Kilitli/güvenli Private GitHub yedekleme (`git fetch` + `rebase --autostash`) ve kullanılmayan Web UI (`static/`) temizliği.
- [x] Play Store sertleştirmesi: `SystemBarStyle.light`, `imePadding()`, `48dp` dokunma hedefleri, `network_security_config.xml`, `allowBackup=false`, R8/ProGuard ve ölü şablon kod temizliği.

### Yarım Kalan / Yapılacak İşler (Faz 5)
- [ ] **Akıllı Finansal Hatırlatma Bildirimleri:** Ödenmemiş aidat/fatura hatırlatması ve dönem başı (15'i) kapanış özeti bildirimi.
- [ ] **Biyometrik Kilit (`BiometricPrompt`):** PIN ekranında parmak izi / yüz tanıma ile hızlı giriş.
- [ ] **Dönem Raporu Paylaşımı (CSV / PDF):** Seçili 15'i–14'ü döneminin Android Share Sheet ile paylaşılabilir özeti.
- [ ] **Gerçek Cihaz / Emulator UI Testleri:** Bulut VM'de emulator bulunmadığı için Compose UI testlerinin fiziksel cihaz/emulator üzerinde koşturulması.

---

## 4. İleride Eklenecek Özellikler (Roadmap)
1. **v101.09 (Faz 5) — Akıllı Bildirimler & Biyometrik:** Ödenmemiş aidat/fatura hatırlatma bildirimleri, `BiometricPrompt` parmak izi/yüz tanıma kilidi ve dönem raporu PDF/CSV paylaşımı.

---

## 5. Dikkat Edilmesi Gereken Teknik Kısıtlar
- **Backend Şema Uyumu:** `AidatCreate` `month_key`, `HandDebtCreate` `borrowed_amount` + `asset_label` bekler; `ExpenseItem` ve `Receipt` fotoğraf alanı `image_filename`'dir. Yeni endpoint/alan eklerken `app.py` Pydantic modelleriyle `DefterdarApi.kt` birebir eşleştirilmelidir.
- **Kalıcı Release İmzası & Kaldırmadan Direkt Kurulum (`v101.09`):** `applicationId = "com.defterdar.app"` ve GitHub Secrets (`DEFTERDAR_KEYSTORE_B64`, `PASS`, `ALIAS`) değiştirilmemelidir; aksi halde yeni APK mevcut uygulamanın üzerine silmeden kurulamaz. İndirilen APK `filesDir/updates/` altında `PK\x03\x04` başlığıyla doğrulanır ve `FileProvider` (`<files-path name="updates" path="updates/" />`) üzerinden doğrudan kurulur.
- **Private Repo Güncelleme Proxy'si:** `lyldz/defterdar` private repo olduğundan `app.py` `/api/app/latest-release` ve `/api/app/download-apk/{tag}` uç noktaları sunucuda `DEFTERDAR_GITHUB_TOKEN` / `GITHUB_TOKEN` / `gh auth token` / `git remote` / `git credential fill` sırasıyla otomatik kimlik doğrulayarak APK'yı stream eder; Android APK'ya asla token gömülmez.
- **R8 & ProGuard:** `android/app/proguard-rules.pro` içindeki `data.**` ve `viewmodel.**` koruma kuralları bozulmamalıdır.
- **Özel Ağ / Tailscale:** Sunucu yerel ağ veya Tailscale IP (`http://100.x.x.x:8765`) üzerinden çalışır; `network_security_config.xml` bu erişimi bozmayacak şekilde korunmalıdır.
- **Veri Güvenliği:** `data/defterdar.json` gerçek kullanıcı muhasebe verilerini içerir; testlerde mutlaka geçici dizin (`tempfile.mkdtemp()`) kullanılmalı, canlı veri dosyasına dokunulmamalıdır.
