# İlaçLens — Barkod Destekli İlaç Bilgi Asistanı

**İlaçLens**, ilaç kutularının üzerindeki barkodu veya `(01)` GS1 ürün kodunu (GTIN) fotoğraftan okuyarak ya da ilaç adı, etken madde veya barkod numarası ile arama yaparak güncel prospektüs bilgilerine ulaşmayı sağlayan bir Android uygulamasıdır.

Bu proje, OSTİM Teknik Üniversitesi Bilgisayar Mühendisliği Bölümü **BİL 403 Mobil Sistemlerde Uygulama Geliştirme** dersi kapsamında geliştirilmiştir.

**Geliştiriciler:** Berkan Ceylan, Berkay Demirci

---

## Temel Özellikler

* **Fotoğraftan Barkod ve GTIN Okuma:** Kamera veya galeri üzerinden alınan kutu fotoğrafında öncelikle çizgili barkod (EAN-13, Code 128) taranır; okunamayan durumlarda `(01)` ile başlayan GS1 ürün kodu OCR ile ayrıştırılır.
* **Esnek Arama:** Barkod numarası, ilaç adı veya etken madde ile arama yapılabilir; birden fazla form/doz eşleştiğinde seçim listesi sunulur.
* **Düzenlenmiş İlaç Detayı:** Bilgiler üç sekmede sunulur:
  * **Özet:** Etken madde, form, üretici, ATC kodu, kullanım amacı ve kullanım şekli.
  * **Prospektüs:** Kimler kullanmamalı, uyarılar ve önlemler, olası yan etkiler.
  * **Muadiller:** Aynı etken maddeyi içeren muadil ilaçlar, diğer form/doz seçenekleri ve fiyat farkı karşılaştırması.
* **Çevrimdışı Geçmiş:** Görüntülenen son 30 ilaç yerel Room veritabanında (`ilac.db`) saklanır ve internet bağlantısı olmadan tekrar açılabilir.
* **Tema Desteği:** Sistem ayarı, Açık ve Koyu tema seçenekleri sunulur.

---

## Kullanılan Teknolojiler ve Mimari

Uygulama, tek yönlü veri akışına sahip **MVVM** mimarisi ile geliştirilmiştir. Bağımlılıklar `AppContainer` üzerinden yönetilir.

| Teknoloji / Kütüphane | Kullanım Amacı |
| --- | --- |
| Kotlin & Jetpack Compose (Material 3) | Kullanıcı arayüzü, sekmeli detay ekranları ve açık/koyu tema |
| ViewModel & StateFlow | Ekran durumu, aktif sekme, geçmiş ve tema yönetiminin tek merkezden takibi |
| Kotlin Coroutines | Ağ, görüntü işleme ve veritabanı işlemlerinin arka planda yürütülmesi |
| ZXing 3.5.3 | Fotoğraftan çizgili barkod (EAN-13, Code 128) çözümleme |
| ML Kit Text Recognition 16.0.1 | Çizgili barkod okunamadığında kutu üzerindeki `(01)` GTIN satırını OCR ile okuma |
| HttpURLConnection & Jsoup 1.18.3 | Kaynak sayfadan (`ilacprospektusu.com`) veri çekme ve HTML ayrıştırma |
| Room (KSP) | Son bakılan 30 ilacın yerel SQLite veritabanında saklanması ve `Flow` ile izlenmesi |
| SharedPreferences | Tema tercihinin kalıcı olarak saklanması |
| JUnit & Coroutines Test | Ayrıştırıcı, barkod/GTIN yardımcıları, repository ve ViewModel birim testleri |

---

## Kurulum ve Çalıştırma

### Gereksinimler

* Android Studio (JDK 11 destekli güncel sürüm)
* Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`)
* Minimum Android 8.0 (`minSdk = 26`) çalıştıran bir emülatör veya fiziksel cihaz
* Yeni ilaç sorguları için aktif internet bağlantısı

### Adımlar

1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/Berkancylan/Barkod_Destekli_Ilac_Bilgi_Asistani.git
   cd Barkod_Destekli_Ilac_Bilgi_Asistani
   ```
2. Projeyi **Android Studio** ile açın ve Gradle senkronizasyonunun tamamlanmasını bekleyin.
3. Bir emülatör veya USB hata ayıklaması açık Android cihaz seçip **Run** (`app`) ile uygulamayı başlatın.

### Komut Satırından Derleme ve Test

```bash
# Birim testlerini çalıştırma
./gradlew testDebugUnitTest

# Debug APK oluşturma
./gradlew assembleDebug
```

Windows PowerShell üzerinde `./gradlew` yerine `.\gradlew.bat` kullanabilirsiniz.

---

## Bilgilendirme

Bu uygulama bir ders projesi olarak geliştirilmiştir. Sunulan ilaç bilgileri yalnızca bilgilendirme amaçlıdır; tanı, doz veya tedavi kararları için doktora ya da eczacıya danışılmalıdır.
