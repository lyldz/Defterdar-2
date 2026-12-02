# 📒 Defterdar — Kişisel Muhasebe, Kalem Kalem Fiş/PDF ve Altın/Elden Borç Takip Sistemi

**Defterdar**, tüm gelirlerini, banka kesintilerini, kredi kartı ekstrelerini, market fişlerini (25 kuruşluk poşetine kadar kalem kalem) ve **Elden Alınan Borçları (Altın Borcu dahil)** takip eden kişisel muhasebe sistemidir.

## ✨ Özellikler
- **🧾 Kalem Kalem Harcama & Poşet Takibi:** Market fişlerindeki ve PDF ekstrelerdeki her bir ürünü ve alışveriş poşetini ayrı satır olarak kaydeder, poşet sayısını ve toplam maliyetini ayrıca raporlar.
- **📄 PDF & Fiş Ayıklayıcı:** PDF kredi kartı ekstresi, e-Arşiv fatura veya fiş metni yüklendiğinde kalemleri otomatik ayıklar, onayından sonra muhasebe defterine işler.
- **💰 Maaş, Gelir & Banka Kesintileri:** Maaş ve ek gelirleri, banka masraflarını, otomatik kesintileri ve BES/vergi kesintilerini takip eder.
- **💳 Kredi Kartı Borçları:** Dönem borcu, asgari ödeme, son ödeme tarihi ve yapılan ödemeleri kart bazında izler.
- **🤝 Elden Alınan Borçlar & 🥇 Altın Borcu Alt Sekmesi:**
  - **Altın Borcu:** 24 Ayar Gram, 22 Ayar Bilezik, Çeyrek, Yarım, Tam ve Cumhuriyet altını bazında miktar takibi yapar; güncel altın kuru üzerinden otomatik **TL karşılığını** toplam borca yansıtır.
  - **Nakit / Döviz Elden Borçlar:** TL, USD, EUR bazında kişi/alacaklı takibi.
- **➕ Esnek Kategori & Sekme Motoru:** İstediğin an yeni ana sekme veya alt kategori açabilirsin.
- **☁️ Private GitHub Senkronizasyonu:** Tek tıkla veya sohbet üzerinden tüm muhasebe kayıtlarını özel (`private`) GitHub repona yedekler.

## 🚀 Çalıştırma

```bash
cd /root/.gemini/antigravity-cli/scratch/defterdar
.venv/bin/uvicorn app:app --host 0.0.0.0 --port 8765 --reload
```

Sunucu API olarak `http://localhost:8765` (veya Tailscale adresi) üzerinden çalışır ve **Defterdar Android** uygulaması tarafından kullanılır.
