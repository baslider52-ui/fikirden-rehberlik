package com.example.ui.screens

enum class LegalDocType(val title: String, val subtitle: String) {
    KVKK_NOTICE(
        title = "KVKK Aydınlatma Metni",
        subtitle = "6698 sayılı Kanun kapsamında veri işleme bilgilendirmesi"
    ),
    PRIVACY_POLICY(
        title = "Gizlilik Politikası",
        subtitle = "Toplanan veriler, güvenlik ve saklama esasları"
    ),
    TERMS_OF_USE(
        title = "Kullanım Koşulları",
        subtitle = "Uygulama kullanımı, roller ve sorumluluklar"
    ),
    AI_AND_TRANSFER_NOTICE(
        title = "Yapay Zekâ ve Yurt Dışı Aktarım",
        subtitle = "AI analiz süreçleri ve bulut altyapısı şeffaflık metni"
    ),
    CHILD_DATA_PROTECTION(
        title = "Öğrenci ve Çocuk Verilerinin Korunması",
        subtitle = "18 yaş altı kullanıcılar için ek güvenlik önlemleri"
    )
}

object LegalDocsContent {

    const val VERSION_LABEL = "Taslak Sürüm: 2027-01-v1 (Hukuki inceleme gerektirir)"

    fun bodyFor(type: LegalDocType): String = when (type) {
        LegalDocType.KVKK_NOTICE -> """
            $VERSION_LABEL

            ÖNEMLİ UYARI: Bu metin uygulamanın gerçek teknik veri işleme akışları esas alınarak hazırlanmış bilgilendirme taslağıdır. Yayımlanmadan önce uzman bir hukukçu tarafından incelenmeli ve aşağıdaki eksik veri sorumlusu bilgileri tamamlanmalıdır.

            1. Veri Sorumlusu Bilgileri
            • Unvan / Ad Soyad: [EKLENECEK: Şirket veya kurum resmi unvanı]
            • Adres: [EKLENECEK: Açık tebligat adresi]
            • MERSİS / Vergi No: [EKLENECEK]
            • KEP / İletişim E-postası: [EKLENECEK: kvkk@...]

            2. İşlenen Kişisel Veriler
            • Kimlik ve hesap bilgileri: Google ile girişten alınan ad soyad, e-posta ve kullanıcı kimliği (UID).
            • Eğitim verileri: Sınıf seviyesi, deneme sınavı özetleri, kaynak kitap ilerlemeleri, ders/ödev/yoklama kayıtları.
            • Yapay zekâ içerikleri: Öğrencinin isteğe bağlı olarak gönderdiği soru metinleri, görseller/PDF ekleri ve analiz geçmişi (yalnızca ilgili öğrenciye özeldir).
            • İletişim ve destek kayıtları: Uygulama içi destek talepleri ve bildirim tokenları.
            • Gizlilik tercihleri: Açık rıza kayıtları ve KVKK talepleri.

            3. İşleme Amaçları ve Hukuki Sebepler
            • Hesap oluşturma, kimlik doğrulama ve rol bazlı erişim kontrolü (sözleşmenin kurulması/ifası).
            • Eğitim takibi, deneme ve konu analizleri, veli/öğretmen/kurum bilgilendirmesi.
            • Uygulama güvenliği, kötüye kullanım önleme ve destek taleplerinin yanıtlanması.
            • Yapay zekâ destekli soru analizi ve yurt dışı bulut hizmeti kullanımı için ayrı açık rıza değerlendirmesi.

            4. Saklama ve İmha
            • Veriler hesabınız aktif olduğu sürece ve yasal yükümlülüklerin gerektirdiği süre boyunca saklanır.
            • Kesin saklama-imha süreleri ve periyodik imha takvimi: [EKLENECEK: Veri Saklama ve İmha Politikası].

            5. KVKK Madde 11 Kapsamındaki Haklarınız
            Ayarlar > Gizlilik ve Güvenlik > Kişisel Veri Talepleri ekranından veri erişim, düzeltme, silme/imha ve işleme itiraz taleplerinizi doğrudan iletebilirsiniz.
        """.trimIndent()

        LegalDocType.PRIVACY_POLICY -> """
            $VERSION_LABEL

            Fikirden Rehberlik uygulaması veri minimizasyonu ilkesini benimser ve yalnızca eğitim takip hizmetinin çalışması için gerekli verileri işler.

            1. Hangi Üçüncü Taraf Servisler Kullanılır?
            • Google Firebase Authentication (Google Credential Manager ile güvenli giriş)
            • Google Cloud Firestore (rol bazlı güvenlik kurallarıyla korunan veritabanı)
            • Google Firebase Cloud Messaging (isteğe bağlı anlık ve güncelleme bildirimleri)
            • Google Firebase App Check (uygulama bütünlüğü ve kötüye kullanım önleme)
            • Firebase AI Logic / Gemini (yalnızca öğrenci soru analizi veya sohbet başlattığında)
            • GitHub Releases API (uygulama güncelleme kontrolü ve doğrulamalı APK indirme)

            2. İzin Kullanımı
            • INTERNET: Bulut senkronizasyonu, AI soru analizi ve güncelleme kontrolü için.
            • POST_NOTIFICATIONS: Sınav hatırlatıcısı, eğitim ve sürüm bildirimleri için (isteğe bağlı).
            • Geniş depolama, rehber, konum, SMS veya paket yükleme (REQUEST_INSTALL_PACKAGES) izni istenmez.

            3. Rol Bazlı Gizlilik
            • Öğrencinin özel soru fotoğrafları ve AI sohbetleri yalnızca öğrencinin kendisine açıktır.
            • Veli yalnızca QR/bağlantı kodu ile eşleştiği öğrencinin genel deneme özetlerini görebilir.
            • Rehberlik görüşme kayıtları yalnızca ilgili rehber öğretmen tarafından erişilebilir.
            • Uygulamada reklam SDK'sı veya reklam amaçlı takip bulunmaz.

            4. Hesap ve Veri Silme
            Ayarlar > Hesap > Hesap Silme ekranından hesabınızı ve size ait bulut/yerel verilerinizi kalıcı olarak silebilirsiniz.
            Veri sorumlusu iletişim adresi: [EKLENECEK]
        """.trimIndent()

        LegalDocType.TERMS_OF_USE -> """
            $VERSION_LABEL

            1. Hizmetin Kapsamı
            Fikirden Rehberlik; öğrenci, veli, öğretmen, rehber öğretmen ve kurs yöneticilerinin eğitim süreçlerini tek yerden takip edebilmesi için tasarlanmış dijital platformdur.

            2. Kullanıcı Sorumlulukları
            • Kullanıcılar Google hesaplarının güvenliğini korumakla yükümlüdür.
            • Veli ve kurum katılım kodları yalnızca yetkili kişilerle paylaşılmalıdır.
            • Sisteme zarar verecek, başkasının verilerine yetkisiz erişmeye çalışacak veya kötü niyetli içerik yükleyecek kullanım yasaktır.

            3. Yapay Zekâ Çıktıları Hakkında
            Yapay zekâ koçu tarafından üretilen soru çözümleri ve hata analizleri eğitim desteği amaçlıdır; zaman zaman hata içerebilir. Kritik sınav ve rehberlik kararları öğretmen/rehber eşliğinde değerlendirilmelidir.

            4. Ücretli Paketler
            Kurumsal abonelik ve ödeme altyapısı şu anda aktif değildir. İleride devreye alındığında fiyat, süre, yenileme ve iptal koşulları satın alma ekranında açıkça sunulacaktır.

            5. Güncellemeler ve Değişiklikler
            Uygulama güvenliği ve uyumluluğu için kritik sürüm güncellemeleri gerekli görüldüğünde merkezi yönetim politikasıyla bildirilir.
            İletişim ve uyuşmazlık mercii bilgileri: [EKLENECEK]
        """.trimIndent()

        LegalDocType.AI_AND_TRANSFER_NOTICE -> """
            $VERSION_LABEL

            1. Yapay Zekâ Veri İşleme Bilgilendirmesi
            Soru analizi, hata nedeni tespiti (Bilgi Eksikliği, Yanlış Yorumlama, Olumsuz Soru Kökünü Kaçırma vb.) veya kişiye özel test üretimi kullandığınızda; yazdığınız metin, sınıf seviyeniz ve eklediğiniz görsel/PDF dosyası işlenmek üzere Google Firebase AI Logic (Gemini) hizmetine iletilir.

            • Özel sağlık verisi, kimlik numarası veya hassas kişisel belgeleri AI sohbetine yüklememeniz önerilir.
            • AI kullanımını Ayarlar > Gizlilik ve Güvenlik ekranındaki açık rıza anahtarıyla dilediğiniz zaman kapatabilirsiniz.

            2. Yurt Dışı Veri Aktarımı Değerlendirmesi
            Firebase (Auth, Firestore, FCM, App Check, AI Logic) ve GitHub Releases sunucuları Türkiye dışında konumlanmış olabilir. 6698 sayılı KVKK Madde 9 kapsamında yurt dışı veri aktarımı için gerekli standart sözleşme/açık rıza mekanizmalarının hukuk danışmanı tarafından tamamlanması gerekir: [EKLENECEK: KVKK m.9 aktarım hukuki dayanağı].
        """.trimIndent()

        LegalDocType.CHILD_DATA_PROTECTION -> """
            $VERSION_LABEL

            Ortaokul ve lise öğrencilerinin (18 yaş altı kullanıcıların) kişisel verileri uygulamada ek özenle korunur:

            • Özel soru görselleri ve AI sohbet geçmişi veli, öğretmen veya başka öğrencilerle paylaşılmaz.
            • Reklam SDK'sı, davranışsal hedefleme veya üçüncü taraf pazarlama profillemesi yoktur.
            • Öğrenci sınıf seviyesi rastgele değiştirilemez; yıl sonunda kontrollü sistem kuralıyla güncellenir.
            • Veli bağlantısı yalnızca öğrencinin kendi QR/bağlantı kodu ile kurulur ve öğrenci yeni kod üretebilir.
            • 18 yaş altı kullanıcıların yapay zekâ ve bulut özellikleri kullanımı için veli/vasi bilgilendirmesi ve gerektiğinde açık rıza süreçleri kurum/veri sorumlusu politikasına göre tamamlanmalıdır: [EKLENECEK: Veli açık rıza doğrulama prosedürü].
        """.trimIndent()
    }
}
