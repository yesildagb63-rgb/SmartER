# SmartER 5.0 Final candidate — personel doğrulama

Eğitim simülasyonu. Gerçek kimlik, hasta veya meslek sicili kullanmayın. Bakanlık entegrasyonu yoktur. Mevcut admin hesap oluşturma yolu korunur. Yeni başvurular ayrı tabloda tutulur; onay öncesi hospital_users kaydı yoktur.

## Kurulum
Uygulamayı ve sunucuyu durdurun. Proje ve PostgreSQL yedeğini alın. ZIP'i proje köküne açın. `mvn clean test` ve `mvn clean compile` çalıştırın. `Launch-SmartER.cmd` ile yeniden başlatın. Sunucu staff_enrollment tablosunu ve indeksini otomatik oluşturur; mevcut tabloları silmez. DB kullanıcısı CREATE yetkisine sahip olmalıdır. Mevcut sürüm etiketleri değiştirilmedi.

## Kullanım
Admin > Personel sicili ve başvurular: sentetik kimlik, ad, rol, hastane, branş/görev ve sicil kodu girin. Davet oluşturun. 24 saat geçerli 192 bit rastgele anahtar bir kez gösterilir; güvenli şekilde iletin. Kimlik ve rol davete bağlıdır. Giriş ekranında Personel hesabı oluştur seçeneğinden aynı kimlik ve rol, anahtar ve kendi şifrenizi girin. Admin ekranında Yenile > başvuruyu seç > Onayla. Artık giriş yapılabilir. Reddet / iptal bekleyen başvuruyu veya kullanılmamış daveti kapatır; süresi dolmuş daveti iptal edip yenisini oluşturun. Hastane/branş/sicil bilgileri admin tarafından belirlenir, başvuran değiştiremez. Sicil kodu tek başına kimlik kanıtı değildir. E-posta gönderimi veya harici sicil sorgusu yoktur.

## Kontrol senaryoları (yerel test, henüz yürütülmedi)
- Doğru davet: PENDING; onay öncesi giriş başarısız.
- Yanlış anahtar, kimlik veya rol: 409; kayıt yok.
- ADMIN rolü: 400. Admin olmayan kullanıcı admin endpointlerine erişemez.
- Aynı anahtarı iki kez veya eşzamanlı kullanma: yalnızca bir başvuru.
- Süresi dolmuş davet: 409. İptal sonrası yeniden davet mümkün.
- Onay sonrası giriş ve rol yetkileri; tekrar onay: 409.
- Reddedilen başvuru: giriş yok; parola özeti silinir.
- Mevcut kimlikle davet: 409. Eşzamanlı manuel hesap oluşturma durumunda benzersiz kimlik kısıtı ikinci hesabı engeller.
- Eski hesaplar, hasta kaydı, çağrı, tema, bildirim, sevk ve dil regresyonu.

JUnit StaffEnrollmentRulesTest rol, SHA-256 ve alan doğrulama kurallarını kapsar; PostgreSQL/HTTP entegrasyon testi değildir. SQL satır kilidi ve transaction, davet tüketimini ve onayı atomik tutar. Başarılı işlemler audit_logs tablosuna aynı transaction içinde yazılır. Başarısız istekler için ayrı denetim ve rate limit bu pakette yoktur. Yerel loopback demo içindir; internet erişimine açmayın. Tam Maven/JavaFX/DB testi üretim ortamı olmadan yapılmadı.
