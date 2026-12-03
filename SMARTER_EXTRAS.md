# SmartER 4.1 — dört yeni modül
4.1 Login Overview Design üzerine uygulanır. Sunucu ve veritabanı şeması değişmez.
- Ayarlar: yerel Java Preferences, tema, temel yazı boyutu, çağrı sesi, dil (yeniden giriş), profil görüntüleme.
- Bildirimler: oturum içi en fazla 200 kayıt; snapshot sayım farkları ve bu istemcide başarılı akıllı sevk. Kalıcı audit log değildir.
- Bekleme: sıralı sayfalı heap sonucu üzerinden floor((page*50+index)/hizmet noktası)*dakika. Varsayılan 10 dakika, 1 nokta. Aktif tedavi süresi ve gelecekteki hastalar bilinmez. Eğitim simülasyonu.
- Çağrı: ayrı tam ekran pencere, manuel çağrı, yalnızca sıra ID, yerel bip; tedavi veya sıra silme işlemi yapmaz. Sıradaki değiştiğinde çağrı temizlenir. Bağlantı kaybı ve çıkışta temizlenir. Başka bilgisayarlara çağrı yayını yok.
- Koyu tema JavaFX ana panel için; harita ve bazı özel inline stiller değişmeyebilir.
Test: javac QueueEstimate.java && java QueueEstimate (başarılı). Tam Maven/JavaFX testi yerel bilgisayarda gerekli.
