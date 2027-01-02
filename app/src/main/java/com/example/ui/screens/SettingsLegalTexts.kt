package com.example.ui.screens

enum class LegalDocType(val title: String, val subtitle: String) {
    KVKK_NOTICE(
        title = "KVKK Aydınlatma Metni",
        subtitle = "6698 sayılı Kanun kapsamında veri işleme bilgilendirmesi"
    ),
    PRIVACY_POLICY(
        title = "Gizlilik Politikası",
        subtitle = "Toplanan veriler, güvenlik ve rol bazlı gizlilik esasları"
    ),
    USER_AGREEMENT(
        title = "Kullanıcı Sözleşmesi",
        subtitle = "Platform üyeliği, tarafların hak ve yükümlülükleri"
    ),
    TERMS_OF_USE(
        title = "Kullanım Koşulları",
        subtitle = "Uygulama kullanımı, roller ve sorumluluk sınırları"
    ),
    EXPLICIT_CONSENT_TEXT(
        title = "Açık Rıza Metni",
        subtitle = "Aydınlatma metninden ayrı olarak isteğe bağlı izin kapsamı"
    ),
    RETENTION_POLICY(
        title = "Veri Saklama ve İmha Politikası",
        subtitle = "Verilerin saklama süreleri, silme ve imha süreçleri"
    ),
    DATA_SUBJECT_APPLICATION(
        title = "Veri Sahibi Başvuru Sayfası",
        subtitle = "KVKK m.11 kapsamında başvuru ve yanıt süreci"
    ),
    SUBSCRIPTION_CANCELLATION(
        title = "Abonelik ve İptal Koşulları",
        subtitle = "Planlanan kurumsal paketler, yenileme ve iptal ilkeleri"
    )
}

object LegalDocsContent {

    const val VERSION_LABEL = "Taslak Sürüm: 2027-01-v2 (Uzman hukuk incelemesi gerektirir)"

    fun bodyFor(type: LegalDocType): String = when (type) {
        LegalDocType.KVKK_NOTICE -> """
            $VERSION_LABEL

            ÖNEMLİ UYARI: Bu belge, Fikirden Mentör uygulamasının mevcut teknik veri akışları dikkate alınarak hazırlanmış bilgilendirme taslağıdır. Yayımlanmadan önce uzman bir hukukçu tarafından gözden geçirilmeli ve [EKLENECEK] alanları gerçek bilgilerle tamamlanmalıdır.

            1. Veri Sorumlusu Bilgileri
            • Resmi Unvan / Ad Soyad: [EKLENECEK: Şirket veya kurum resmi unvanı]
            • Tebligat Adresi: [EKLENECEK: Açık adres]
            • MERSİS / Vergi No: [EKLENECEK]
            • KEP / KVKK İletişim E-postası: [EKLENECEK: kvkk@...]

            2. İşlenen Kişisel Veriler
            • Kimlik ve hesap bilgileri: Google ile girişten alınan ad soyad, e-posta ve kullanıcı kimliği (UID).
            • Eğitim verileri: Sınıf seviyesi, deneme sınavı özetleri, kaynak ilerlemeleri, ders/ödev/yoklama kayıtları.
            • Soru ve analiz içerikleri: Öğrencinin isteğe bağlı olarak gönderdiği soru metinleri, görseller/PDF ekleri, hata türü tahminleri ve tekrar geçmişi (yalnızca ilgili öğrenciye özeldir).
            • İletişim ve destek kayıtları: Uygulama içi destek talepleri ve bildirim belirteçleri.
            • Gizlilik tercihleri: Açık rıza kayıtları ve KVKK başvuru kayıtları.

            3. İşleme Amaçları ve Hukuki Sebepler
            Her veri işleme faaliyeti açık rıza gerektirmez; işlemenin niteliğine göre ilgili hukuki sebep uygulanır:
            • Hesap oluşturma, kimlik doğrulama ve rol bazlı yetkilendirme (sözleşmenin kurulması/ifası).
            • Eğitim takibi, kurum içi takip ve veli bilgilendirme (ilgili hukuki yükümlülük ve sözleşme kapsamı).
            • Güvenlik kayıtları ve kötüye kullanımın önlenmesi (meşru menfaat).
            • Yapay zekâ destekli soru analizi ve yurt dışı bulut hizmeti kullanımı için ayrıca açık rıza / KVKK m.9 aktarım mekanizması değerlendirilir.

            4. Üçüncü Taraf Hizmet Sağlayıcılar ve Yurt Dışı Aktarım
            Uygulamanın kimlik doğrulama, veritabanı, bildirim, uygulama bütünlüğü ve yapay zekâ servisleri bulut altyapısı kullanır. Yurt dışı veri aktarımının KVKK m.9 kapsamındaki hukuki dayanağı (standart sözleşme veya açık rıza vb.) yayından önce tamamlanmalıdır: [EKLENECEK: KVKK m.9 aktarım dayanağı].

            5. Çocuk ve Öğrenci Verilerinin Korunması
            Ortaokul ve lise öğrencilerinin özel soru görselleri ve AI sohbetleri diğer kullanıcılarla paylaşılmaz. Uygulamada reklam SDK'sı veya davranışsal profilleme yoktur. 18 yaş altı kullanıcılar için veli/vasi bilgilendirme süreci: [EKLENECEK].

            6. Başvuru Hakkınız
            KVKK Madde 11 kapsamındaki haklarınızı Ayarlar > Gizlilik ve Güvenlik > Kişisel Veri Talepleri bölümünden iletebilirsiniz.
        """.trimIndent()

        LegalDocType.PRIVACY_POLICY -> """
            $VERSION_LABEL

            Fikirden Mentör veri minimizasyonu ilkesini benimser ve yalnızca eğitim ve rehberlik hizmetinin çalışması için gerekli verileri işler.

            1. Kullanılan Altyapı Servisleri
            • Google Firebase Authentication (Google Credential Manager ile güvenli giriş)
            • Google Cloud Firestore (rol bazlı güvenlik kurallarıyla korunan veritabanı)
            • Google Firebase Cloud Messaging (isteğe bağlı anlık ve güncelleme bildirimleri)
            • Google Firebase App Check (uygulama bütünlüğü ve kötüye kullanım önleme)
            • Firebase AI Logic / Gemini (yalnızca öğrenci soru analizi veya sohbet başlattığında)
            • Bulut tabanlı sürüm güncelleme servisi (uygulama sürüm kontrolü ve doğrulamalı dosya teslimi)

            2. Uygulama İzinleri
            • INTERNET: Bulut senkronizasyonu, soru analizi ve sürüm kontrolü için.
            • POST_NOTIFICATIONS: Hatırlatıcı ve duyuru bildirimleri için (isteğe bağlı).
            • Geniş depolama, rehber, konum, SMS veya doğrudan paket yükleme izni istenmez.

            3. Rol Bazlı Gizlilik
            • Öğrenci yalnızca kendi özel soru ve analiz içeriklerine erişebilir.
            • Veli yalnızca bağlantı koduyla eşleştiği öğrencinin izin verilen gelişim özetlerini görebilir.
            • Öğretmen yalnızca yetkilendirildiği sınıf ve öğrencileri görüntüleyebilir.
            • Kurum yöneticisi yalnızca kendi kurumunun verilerine erişebilir; başka kurumların kayıtlarını göremez.

            4. Hesap Silme ve İletişim
            Ayarlar > Hesap > Hesabı Kalıcı Olarak Sil bölümünden hesabınızı ve size ait kayıtları kalıcı olarak silebilirsiniz.
            Veri sorumlusu iletişim bilgisi: [EKLENECEK].
        """.trimIndent()

        LegalDocType.USER_AGREEMENT -> """
            $VERSION_LABEL

            1. Taraflar ve Konu
            Bu sözleşme taslağı, Fikirden Mentör dijital eğitim ve rehberlik platformu ile platformu kullanan öğrenci, veli, öğretmen ve kurum kullanıcıları arasındaki temel kuralları düzenler.
            • Hizmet Sağlayıcı / Veri Sorumlusu: [EKLENECEK]
            • Adres ve İletişim: [EKLENECEK]

            2. Hesap ve Yetki Kuralları
            • Her kullanıcı kendi Google hesabı üzerinden güvenli giriş yapar.
            • Veli, öğretmen ve kurum bağlantı kodları yalnızca yetkili kişilerle paylaşılmalıdır.
            • Hesap paylaşımı veya yetkisiz veri erişim girişimi kısıtlama nedenidir.

            3. İçerik ve Yapay Zekâ Çıktıları
            Kullanıcının yüklediği soru görselleri ve metinler kendisine aittir. Yapay zekâ destekli hata analizleri olasılığa dayalı yardımcı önerilerdir; kesin teşhis veya resmî sınav değerlendirmesi yerine geçmez.

            4. Fesih ve Hesap Silme
            Kullanıcı dilediği zaman uygulamadaki Hesap bölümünden hesabını sonlandırabilir.
            Uyuşmazlık çözümü ve yetkili merci: [EKLENECEK].
        """.trimIndent()

        LegalDocType.TERMS_OF_USE -> """
            $VERSION_LABEL

            1. Hizmetin Amacı
            Fikirden Mentör; çalışma süreçlerini analiz etme, eksikleri belirleme, gelişim takibi ve kişiselleştirilmiş rehberlik amacıyla sunulmaktadır.

            2. Kabul Edilebilir Kullanım
            • Platform yalnızca yasal eğitim ve rehberlik amaçlarıyla kullanılabilir.
            • Sisteme zarar veren, başkasına ait kişisel verileri izinsiz paylaşan veya otomatik kötüye kullanım oluşturan eylemler yasaktır.
            • Yapay zekâ sohbetine kimlik numarası, sağlık raporu veya hassas özel belgeler yüklenmemelidir.

            3. Hizmet Sürekliliği ve Bakım
            Güvenlik veya altyapı güncellemeleri için sistem yöneticisi tarafından kontrollü bakım modu etkinleştirilebilir.

            4. Değişiklikler
            Bu kullanım koşulları gerektiğinde güncellenebilir ve güncel taslak sürüm numarası uygulama içinde belirtilir.
            Resmî yürürlük tarihi: [EKLENECEK].
        """.trimIndent()

        LegalDocType.EXPLICIT_CONSENT_TEXT -> """
            $VERSION_LABEL

            NOT: Bu metin KVKK Aydınlatma Metni'nden bağımsızdır. Yalnızca açık rıza gerektiren isteğe bağlı özellikler için kullanılır; aydınlatma yükümlülüğünün yerine geçmez.

            1. Yapay Zekâ Soru Analizi İzni
            Kendi isteğimle yüklediğim soru metni, görsel/PDF eki ve sınıf seviyesi bilgisinin; olası hata nedeninin belirlenmesi, çözüm açıklaması ve kişiselleştirilmiş tekrar önerisi oluşturulması amacıyla bulut tabanlı yapay zekâ hizmetine aktarılmasına ve işlenmesine özgür irademle açık rıza veriyorum.

            2. Anonim Teknik Hata Kayıtları (İsteğe Bağlı)
            Uygulama kararlılığını iyileştirmek amacıyla kişisel içerik barındırmayan teknik hata özetlerinin kaydedilmesine izin veriyorum.

            3. Rızanın Geri Alınması
            Verdiğim açık rızaları Ayarlar > Gizlilik ve Güvenlik ekranından dilediğim zaman geri alabilirim. Açık rızanın geri alınması temel hesap yönetimi veya yasal hakları engellemez.

            4. 18 Yaş Altı Kullanıcılar İçin Not
            Öğrencinin 18 yaşından küçük olması hâlinde veli/vasi bilgilendirmesi ve yasal temsilci onayı prosedürü: [EKLENECEK: Kurum ve hukuk danışmanı doğrulama yöntemi].
        """.trimIndent()

        LegalDocType.RETENTION_POLICY -> """
            $VERSION_LABEL

            1. Genel İlke
            Kişisel veriler, işlendikleri amaç için gerekli olan süre boyunca ve ilgili mevzuatta öngörülen azami süreler kadar saklanır; amaç ortadan kalktığında silinir veya anonim hâle getirilir.

            2. Veri Kategorilerine Göre Planlanan Saklama Çerçevesi
            • Hesap ve profil kayıtları: Hesap aktif olduğu sürece [EKLENECEK: Hesap kapama sonrası yasal saklama süresi].
            • Özel soru görselleri ve AI sohbet geçmişi: Kullanıcı silene veya hesabını kapatana kadar [EKLENECEK: Otomatik temizleme süresi].
            • Destek ve KVKK başvuru kayıtları: İspat ve yasal yükümlülük süresi boyunca [EKLENECEK].
            • Güvenlik ve teknik hata kayıtları: Kişisel içerikten arındırılarak [EKLENECEK: Gün/ay sayısı].

            3. İmha Yöntemleri
            • Kullanıcı talebiyle veya Hesabı Kalıcı Olarak Sil işlemiyle ilgili veritabanı belgeleri ve yerel tercih kayıtları temizlenir.
            • Yedekleme ve periyodik imha takvimi: [EKLENECEK: Veri Saklama ve İmha Politikası onaylı takvimi].
        """.trimIndent()

        LegalDocType.DATA_SUBJECT_APPLICATION -> """
            $VERSION_LABEL

            6698 sayılı KVKK Madde 11 kapsamında ilgili kişiler aşağıdaki haklara sahiptir:
            • Kişisel verilerinin işlenip işlenmediğini öğrenme ve bilgi talep etme,
            • İşlenme amacını ve amaca uygun kullanılıp kullanılmadığını öğrenme,
            • Yurt içi veya yurt dışında aktarıldığı üçüncü kişileri bilme,
            • Eksik veya yanlış işlenmiş verilerin düzeltilmesini isteme,
            • İlgili şartlar çerçevesinde verilerin silinmesini veya yok edilmesini isteme,
            • Kanuna aykırı işleme nedeniyle zarara uğranması hâlinde giderim talep etme.

            Başvuru Yöntemi:
            1. Uygulama içinden: Ayarlar > Gizlilik ve Güvenlik ekranındaki KVKK Talebi formunu kullanabilirsiniz.
            2. Yazılı / E-posta / KEP başvurusu: [EKLENECEK: Resmi başvuru adresi ve KEP bilgisi].

            Başvurular kimlik doğrulaması sonrası mevzuatta öngörülen süre içinde sonuçlandırılır.
        """.trimIndent()

        LegalDocType.SUBSCRIPTION_CANCELLATION -> """
            $VERSION_LABEL

            ÖNEMLİ BİLGİ: Fikirden Mentör uygulamasında ödeme ve abonelik tahsilatı şu anda AKTİF DEĞİLDİR. Bu metin yalnızca gelecekte devreye alınabilecek bireysel veya kurumsal paketler için taslak bilgilendirmedir.

            1. Paket Yapısı ve Kapasite
            Kurumsal paketler aylık veya yıllık dönemler için öğrenci/öğretmen kapasitesi ve kurum yönetimi özellikleri tanımlanarak sunulacaktır.
            • Güncel fiyat bilgisi: [EKLENECEK: Mağaza entegrasyonu sonrası]
            • Paket süreleri ve kapsamı: [EKLENECEK]

            2. Yenileme ve İptal İlkeleri
            • Ödeme altyapısı devreye alındığında fiyat, fatura dönemi, otomatik yenileme ve iptal şartları satın alma ekranında açıkça gösterilecektir.
            • Uygulama mağazaları (Google Play / App Store) üzerinden başlatılan abonelikler ilgili mağaza hesap ayarlarından yönetilecek ve iptal edilecektir.

            3. Cayma ve İade
            Mesafeli satış, kurumsal faturalandırma ve iade prosedürleri: [EKLENECEK: Hukuk ve mali müşavir incelemesi sonrası].
        """.trimIndent()
    }
}
