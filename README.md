# HEY TELEFON — Android başlanğıc layihəsi

Hədəf cihaz: Samsung Galaxy S20 Ultra SM-G988B/DS, Android 13, 12 GB RAM.

## Bu ilkin versiyada
- Premium tünd interfeys, mavi/firuzəyi rəng palitrası
- Mikrofon düyməsi və animasiyalı səs orb-u
- Android SpeechRecognizer ilə Azərbaycan dili (`az-AZ`) üçün nitq tanıma sorğusu
- Android TextToSpeech ilə Azərbaycan dilində cavab cəhdi
- Lokal, sadə əmr emalı üçün başlanğıc skeleti

## Vacib məhdudiyyət
Bu, ilk işlək interfeys və səs prototipidir. “Hey Telefon” deyərək ekran sönülü halda daimi oyandırma hələ daxil edilməyib. Bunun üçün ayrıca lokal wake-word mühərriki, mikrofon foreground service-i, bildiriş və Samsung batareya optimizasiyası ilə uyğunlaşdırma tələb olunur. Android SpeechRecognizer-in Azərbaycan dili dəstəyi və oflayn işləməsi cihazdakı Google nitq xidmətindən asılıdır; ilk prototip tam offline nitq tanımanı zəmanət etmir.

## Açmaq və APK yığmaq
1. ZIP-i aç.
2. Android Studio-da `HeyTelefon` qovluğunu aç.
3. JDK 17 və Android SDK 35 quraşdırılmış olsun.
4. Gradle Sync et.
5. `Build > Build Bundle(s) / APK(s) > Build APK(s)` seç.
6. APK-nı Samsung S20 Ultra-ya quraşdır və mikrofon icazəsi ver.

## Növbəti mərhələ
- Lokal wake-word (`Hey Telefon`) modeli
- Azərbaycan dili üçün offline ASR/TTS alternativlərinin cihazda yoxlanması
- Real Android əmrləri və istifadəçi təsdiqləri
- Bulud AI bağlantısı (API açarı tətbiqə açıq şəkildə yazılmamalıdır)
- Batareya və istilik optimizasiyası


## GitHub vasitəsilə APK yığmaq (Android Studio olmadan)

1. Bu ZIP-i kompüterində aç.
2. GitHub-da yeni repository yarat.
3. ZIP-in içindəki bütün fayl və qovluqları repository-yə yüklə. ZIP faylının özünü yükləmək kifayət deyil.
4. `Commit changes` ilə saxla.
5. Repository-də `Actions` bölməsinə keç.
6. `Build HEY TELEFON APK` workflow-unu seç və `Run workflow` düyməsini bas. İlk push zamanı da avtomatik başlaya bilər.
7. Build uğurlu olduqda run səhifəsinin aşağısında `hey-telefon-debug-apk` adlı Artifact görünəcək. Onu yüklə, ZIP-dən `app-debug.apk` faylını çıxar və telefona quraşdır.

Qeyd: Bu debug APK test üçündür. GitHub Actions xətası çıxarsa, xəta mətnini göndər, düzəldək. Daimi yayım üçün sonradan imzalanmış release APK hazırlamaq lazımdır.
