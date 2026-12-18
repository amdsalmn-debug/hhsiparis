# Hal&Hill.Co Sipariş

Android sipariş hazırlama ve 58 mm Bluetooth yazdırma uygulaması.

## Tasarım
- Giriş ekranı yok; açılışta Siparişler
- Koyu yeşil (#164B35), açık zemin (#F6F8F5), beyaz kartlar
- Alt gezinme: Siparişler, Geçmiş, Yazıcı, Ayarlar
- Durumlar: Yeni, Hazırlanıyor, Hazır, Teslim Edildi
- Sipariş detayında müşteri, telefon, adres, ürünler, konum ve Yazdır
- Harita QR kodu yalnızca doğrulanmış konum bağlantısı veya adres ile
- Eksik alanları belirt; tahmini adres/telefon üretme

## Entegrasyon
WhatsApp Business uygulaması tek başına otomatik mesaj erişimi sağlamaz. Resmi WhatsApp Business Platform/webhook erişimi ayrı yapılandırılmalıdır. Bağlantı kurulana kadar manuel sipariş ekleme desteklenecek. API kimlik bilgileri depoya konulmayacak.

## Baskı
58 mm ESC/POS yazıcı, önizleme ile aynı düzen, yeniden yazdırma, bağlantı kontrolü. Bu belge tasarım başlangıcıdır; çalışan APK henüz oluşturulmadı.
