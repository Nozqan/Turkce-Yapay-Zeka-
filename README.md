# Türkçe Zekâ

Türkçe Zekâ; Android'de cihaz üzerinde sohbet geçmişi, kullanıcı onaylı hafıza ve belge araması sunan, harici bir sağlayıcıya bağlanması isteğe bağlı bir yapay zekâ asistanıdır. Uygulama Android 8.0 (API 26) ve üzerini hedefler.

## Proje

- `app/`: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Retrofit, Coroutines ve WorkManager kullanan Android uygulaması.
- `backend/`: İsteğe bağlı FastAPI sağlayıcı geçidi. API anahtarını sunucu ortamında tutar; JWT, kullanıcı bazlı kullanım kotası ve basit kalıcı kullanım kaydı sağlar.

## Android'i çalıştırma

Android Studio'da bu klasörü açıp Gradle senkronizasyonunu tamamlayın, ardından `app` yapılandırmasını çalıştırın. Android SDK 35 ve JDK 17 gerekir. Depoya ekli Gradle wrapper, Gradle 8.9'u kullanır; komut satırında `./gradlew` çalıştırın.

Uygulama ilk açılışta **Yerel demo** modundadır. Bu modda sohbet ve belgeler cihazda kalır; internet veya API anahtarı gerekmez. Gerçek model için Ayarlar'da OpenAI uyumlu sağlayıcıyı seçin, HTTPS adresini ve API anahtarını girin. Uygulama anahtarı Keystore ile şifrelenmiş olarak cihazda tutar; üretimde bir backend geçidi kullanılması önerilir.

## Backend'i çalıştırma

`backend/.env.example` dosyasını `.env` olarak kopyalayıp güçlü `JWT_SECRET`, `POSTGRES_PASSWORD` ve `PROVIDER_API_KEY` değerlerini girin. `POSTGRES_PASSWORD` için URL'de güvenle kullanılabilen güçlü alfasayısal bir değer seçin. Sonra:

```sh
cd backend
docker compose up --build
```

`/docs` OpenAPI arayüzü, `/health` sağlık kontrolü sunar. Mobil uygulamada **Backend proxy** sağlayıcısını seçin, HTTPS adresini girin ve e-posta/parola ile hesap oluşturup giriş yapın. Backend erişim belirteci Keystore ile saklanır. Üretimde HTTPS reverse proxy, kalıcı ve şifrelenmiş veritabanı diski, güvenli CORS origin listesi ve anahtar yönetim sistemi yapılandırılmalıdır. Örnek backend kullanıcı kaydı, giriş, sağlayıcı sohbeti, kullanım özeti ve hesap silme endpoint'leri sağlar.

## Gizlilik ve sınırlar

- Sohbetler, belgeler ve hafıza varsayılan olarak yerel Room veritabanındadır. Harici modele istek gönderildiğinde yalnızca gönderilen mesajlar ve seçilen bağlam cihazdan çıkar.
- API anahtarı loglanmaz; cihazdaki şifreleme, cihaz/uygulama yedeklemesi veya root erişimine karşı sunucu kasası yerine geçmez.
- PDF ve DOCX metin çıkarımı cihazda yapılır. İçerik otomatik olarak buluta aktarılmaz.
- Yerel demo yanıtları açıkça demo olarak işaretlenir; gerçek model yanıtı veya doğrulanmış kaynak gibi sunulmaz.
- Token sayısı sağlayıcı kullanım verisi sağlıyorsa gerçektir; sağlanmadığında karakter tabanlı yaklaşık değer olarak etiketlenir. Fiyat listesi yapılandırılmadıkça maliyet bilinmiyor gösterilir.
- Uygulama, model ağırlıklarını eğitmez. Hafıza, RAG, geri bildirim ve sistem talimatı birbirinden ayrı özelliklerdir.

## Test

Android SDK 35 ve JDK 17 yüklü bir ortamda:

```sh
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Debug APK'sı `app/build/outputs/apk/debug/` dizininde oluşturulur. GitHub Actions'taki başarılı CI çalıştırmasının **Artifacts** bölümünden `turkce-zeka-debug-apk` olarak indirilebilir.

Backend testleri (Python 3.12):

```sh
cd backend
python3.12 -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
python -m pytest
```
