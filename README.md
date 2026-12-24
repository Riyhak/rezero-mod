# Re:Zero Magic — Fabric modu (Minecraft 26.3)

## Neler var?
**Ölümden Dönüş (Return by Death)**
- `Cadı Faktörü` (Witch Factor) sağ tıklanınca yetenek uyanır (tek kullanımlık).
- Uyanık oyuncu öldüğünde ölüm iptal edilir; oyuncu son **kayıt noktasına** (dimension dahil) ışınlanır,
  canı/açlığı yenilenir, mide bulantısı + karanlık + yavaşlık "travması" yaşar. Ölüm sayacı tutulur.
- Kayıt noktasını oyun belirler: yetenek uyanınca ve sonra her 3 dakikada bir (canın ≥ %50, 16 blok
  içinde düşman yoksa, yerdeyken). Test için `/rezero save` komutu var (istersen `ReZeroCommands.java`'dan sil).

**Od (mana)** — 100 üzerinden, saniyede 4 yenilenir. `Od Kristali` 50 Od verir.

**Büyüler** (kitap elde sağ tık; **Shift basılı = "Ul" güçlendirilmiş hali**)
| Kitap | Büyü | Ul hali |
|---|---|---|
| Shamak Kitabı | Karanlık küre: içindekileri kör eder (sen hariç) | Daha geniş ve uzun |
| Minya Kitabı | Tek hedefe buz mızrağı + donma | Etrafındaki düşmanları dondurur |
| Fula Kitabı | İleri rüzgâr bıçağı + savurma | Daha uzun, geniş, güçlü |
| Goa Kitabı | Baktığın noktada ateş patlaması | Daha geniş, daha yakıcı |

**Tarifler**
- Cadı Faktörü: dikey/yatay `Obsidyen–Ametist–Obsidyen / Ametist–Nether Yıldızı–Ametist / Obsidyen–Ametist–Obsidyen`
- Od Kristali: lapis + ametist parçası + parlaktaş tozu (şekilsiz)
- Shamak: kitap + mürekkep kesesi + obsidyen + ametist parçası
- Minya: kitap + sıkıştırılmış buz + ametist parçası
- Fula: kitap + tüy + ametist parçası
- Goa: kitap + alev tozu + ametist parçası

**Yeni (v1.1)**
- **Görünmez El Kitabı:** hedefi kendine çeker; Shift ile havaya fırlatıp zayıflatır.
- **Hoom Kitabı:** kendini ve yakındaki oyuncuları iyileştirir (Ul Hoom: daha güçlü + yenilenme). Canı dolu olanlara etki etmez.
- **Cadı Kokusu:** Ölümden Dönüş tetiklenince 5 dakika boyunca 32 blok içindeki canavarlar seni hedef alır.
- Tarifler: Görünmez El = kitap + ender incisi + mürekkep kesesi + ametist parçası; Hoom = kitap + parıltılı kavun dilimi + ametist parçası.

**Boss: Petelgeuse Romanée-Conti**
- `Cadı Tarikatı Mührü` (tarif: ortada Cadı Faktörü, çevresinde dönüşümlü obsidyen ve ruh kumu) sağ tıklanınca boss çağrılır.
- 300 can. Şimdilik görünümü vanilla bir büyücü (Evoker), özel model sonra.
- Yetenekleri: **Görünmez Eller** (uzaktaki hedefi çeker ve yaralar), canı %50'nin altında **yer sarsıntısı + Shamak karanlığı**, %25'in altında **delirme** (hız ve güç).
- Ödül: Görünmez El Kitabı, 6 Od Kristali, Cadı Faktörü.

Komutlar: `/rezero status`, `/rezero save`. Hepsi yaratıcı sekmesinde "Re:Zero Büyüleri" altında.
Oyuncu verisi `config/rezero_state.json` dosyasına kaydedilir.

## Derleme
Gereken: **JDK 25**, Gradle 9.6+ (Loom 1.17).
1. Bu klasöre `gradlew`, `gradlew.bat` ve `gradle/` klasörünü koy
   (en kolayı: https://github.com/FabricMC/fabric-example-mod içinden kopyala; ya da `gradle wrapper`).
2. `./gradlew build`
3. `build/libs/rezero-1.0.0.jar` dosyasını `mods` klasörüne at. Fabric API gerekli.
Sürümler `gradle.properties` içinde (Loader 0.19.5, Fabric API 0.160.5+26.3). Güncel değerleri
https://fabricmc.net/develop adresinden kontrol et.
