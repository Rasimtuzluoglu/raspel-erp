package com.raspel.erp.service.sistem;

import com.raspel.erp.entity.sistem.Rol;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.entity.sistem.Yetki;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.RolRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.sistem.YetkiRepository;
import com.raspel.erp.config.TenantChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class YetkiService {

    private final RolRepository rolRepository;
    private final YetkiRepository yetkiRepository;
    private final KullaniciService kullaniciService;
    private final SirketRepository sirketRepository;
    private final TenantChecker tenantChecker;

    /**
     * Kullanıcı tablosunda rol olarak kullanılabilen ancak `sistem.rol`
     * tablosunda satırı bulunmayan roller ve verilecek en az yetkileri.
     * Her dizinin son elemanı rol açıklamasıdır.
     * Bu roller olmadan YetkiKontrol sorgusu rolü bulamaz ve her isteği
     * reddeder; saha/şoför akışları bu yüzden tanımlı olmalıdır.
     */
    private static final Map<String, String[]> EKSIK_ROL_TANIMLARI = new LinkedHashMap<>();

    static {
        // Saha personeli: stok görüntüleme, sipariş/fatura okuma, saha notu.
        EKSIK_ROL_TANIMLARI.put("SAHA", new String[]{
                "STOK_READ", "SIPARIS_READ", "FATURA_READ", "CARI_READ", "IK_READ",
                "Saha Portalı Kullanıcısı"
        });
// Şoför: teslimat akışı için sipariş ve cari okuma, stok görüntüleme.
          EKSIK_ROL_TANIMLARI.put("DRIVER", new String[]{
                  "SIPARIS_READ", "CARI_READ", "STOK_READ",
                  "Şoför / Teslimat Kullanıcısı"
          });
      }

      /**
       * REDTEAM/Faz1.4: {@code MUHASEBE} rolünün yetki kapsamı.
       * V153__muhasebe_rolu_ve_eksik_yetkiler.sql ile birebir aynı olmalıdır.
       * DELETE ve EXPORT kapsam dışıdır (V149 kuralı: bu uçlar yalnızca
       * Yetki Yönetimi ekranından atanır).
       */
      private static final java.util.Set<String> MUHASEBE_YETKI_KODLARI = java.util.Set.of(
              "FINANS_READ", "FINANS_WRITE",
              "IK_READ", "IK_WRITE",
              "SIPARIS_READ", "SIPARIS_WRITE",
              "SATINALMA_READ", "SATINALMA_WRITE",
              "STOK_READ",
              "CARI_READ", "CARI_WRITE",
              "FATURA_READ", "FATURA_WRITE",
              "IRSALIYE_READ", "IRSALIYE_WRITE",
              "RAPOR_READ", "RAPOR_EXPORT",
              "DEPO_READ", "DEPO_WRITE",
              "KATEGORI_READ", "KATEGORI_WRITE",
              "PROJE_READ", "PROJE_WRITE",
              "CALISMA_READ", "CALISMA_WRITE",
              "ARSIV_READ", "ARSIV_WRITE",
              "ISTISNA_READ", "ISTISNA_WRITE",
              "SISTEM_READ"
      );

public List<Yetki> tumYetkileriGetir() {
        List<Yetki> yetkiler = yetkiRepository.findAll();
        if (yetkiler.isEmpty()) {
            yetkiler = varsayilanYetkileriOlustur();
        }
        return yetkiler;
    }

    /**
     * Roller listesini döner.
     *
     * <p><b>Tenant kapsamı (V191):</b> aktif kiracının rolleri döner. Kiracıda
     * hiç rol yoksa (yeni şirket / migration sonrası ilk açılış) şablonlardan
     * <b>lazy seed</b> yapılır ve kopyalar döndürülür. İstek bağlamı yoksa
     * (zamanlanmış iş, unit test, dahilî çağrı) geriye uyumlu olarak global
     * <b>şablon</b> roller döner.
     *
     * <p>Tablo boşsa varsayılan roller kurulur; ayrıca sistemde kullanımda olan
     * roller (DRIVER, SAHA) eksikse tamamlanır. Saha/şoför kullanıcılarının rol
     * satırı olmadığında yetki kontrolü her zaman false döndüğü için akışları
     * bozmamak adına bu roller de bulunmalıdır.
     */
    public List<Rol> tumRolleriGetir() {
        Long sirketId = aktifSirketId();
        if (sirketId == null) {
            return sablonRolleriGetir();
        }
        List<Rol> roller = rolRepository.findBySirketId(sirketId);
        if (roller.isEmpty()) {
            // Lazy seed: kiracı için henüz kopya üretilmemiş (ör. migration
            // sonrası ilk açılış veya SirketService dışında oluşturulmuş şirket).
            int adet = rolSablonlariniKopyala(sirketId);
            log.info("Kiracı ({}) için {} rol şablonlardan kopyalandı", sirketId, adet);
            roller = rolRepository.findBySirketId(sirketId);
        }
        return roller;
    }

    /** Global (şablon) rolleri döner; tablo boşsa varsayılanları kurar. */
    private List<Rol> sablonRolleriGetir() {
        List<Rol> roller = rolRepository.findBySirketIdIsNull();
        if (roller.isEmpty()) {
            return varsayilanRolleriOlustur();
        }
        eksikRolleriTamamla(roller);
        return rolRepository.findBySirketIdIsNull();
    }

    /**
     * Şablon rolleri verilen kiracıya kopyalar (rol_yetki eşlemeleri dahil).
     * Idempotenttir: kiracıda aynı adlı rol varsa atlanır. Hiçbir satır silinmez.
     *
     * @return kopyalanan rol sayısı
     */
    public int rolSablonlariniKopyala(Long sirketId) {
        if (sirketId == null) {
            return 0;
        }
        List<Rol> sablonlar = rolRepository.findBySirketIdIsNull();
        if (sablonlar.isEmpty()) {
            // Şablon yoksa önce onları üret (yeni kurulumda sadece kiracı rolleri
            // oluşmuş olabilir); kopyalanacak kaynak her zaman var olmalı.
            sablonlar = varsayilanRolleriOlustur();
        }
        return rolSablonlariniKopyala(sirketId, sablonlar);
    }

    /** Aynı iş, şablon listesi önceden biliniyorsa (N+1 sorgu yok). */
    private int rolSablonlariniKopyala(Long sirketId, List<Rol> sablonlar) {
        if (sirketId == null || sablonlar == null || sablonlar.isEmpty()) {
            return 0;
        }
        int kopyalanan = 0;
        for (Rol sablon : sablonlar) {
            if (rolRepository.existsBySirketIdAndAd(sirketId, sablon.getAd())) {
                continue;
            }
            Set<Yetki> yetkiler = sablon.getYetkiler() == null
                    ? new HashSet<>()
                    : new HashSet<>(sablon.getYetkiler());
            rolRepository.save(Rol.builder()
                    .ad(sablon.getAd())
                    .aciklama(sablon.getAciklama())
                    .sirketId(sirketId)
                    .yetkiler(yetkiler)
                    .build());
            kopyalanan++;
        }
        return kopyalanan;
    }

    /**
     * Kullanımda olan ama tanımsız rolleri yetkileriyle birlikte oluşturur.
     * Ayrıca eksik yetki kodlarını da tamamlar (migration seed'ine ek savunma).
     *
     * <p>Uygulama açılışında bir kez çağrılır: {@link #seedKontrolu()}.
     */
    private void eksikRolleriTamamla(List<Rol> mevcut) {
        eksikRolleriTamamla(mevcut, tumYetkileriGetir());
    }

    /**
     * Aynı iş, yetki listesi önceden biliniyorsa. {@code seedKontrolu} az önce
     * yetkileri doldurduğu halde burada tekrar okumak (ve tablo hâlâ boş
     * görünürse) aynı kodların ikinci kez yazılmasına yol açıyordu.
     */
    private void eksikRolleriTamamla(List<Rol> mevcut, List<Yetki> tumYetkiler) {
        Set<String> varOlan = mevcut.stream().map(Rol::getAd).collect(Collectors.toSet());
        List<Rol> eklenecek = new ArrayList<>();
        for (Map.Entry<String, String[]> tanim : EKSIK_ROL_TANIMLARI.entrySet()) {
            if (varOlan.contains(tanim.getKey())) continue;
            String[] degerler = tanim.getValue();
            Set<Yetki> secili = tumYetkiler.stream()
                    .filter(y -> Arrays.asList(degerler).contains(y.getKod()))
                    .collect(Collectors.toCollection(HashSet::new));
            eklenecek.add(Rol.builder()
                    .ad(tanim.getKey())
                    .aciklama(degerler[degerler.length - 1])
                    .yetkiler(secili)
                    .build());
            log.info("Eksik rol oluşturuldu: {} ({} yetki)", tanim.getKey(), secili.size());
        }
        if (!eklenecek.isEmpty()) rolRepository.saveAll(eklenecek);
    }

    /**
     * Uygulama açılışında bir kez çalışır: {@code sistem.yetki} ve {@code sistem.rol}
     * tablolarının seed'ini garanti eder.
     *
     * <p><b>Neden gerekli:</b> Bu tablolar yalnızca "Yetki Yönetimi" ekranı
     * açıldığında dolduruluyordu. {@code YetkiKontrol.kontrol} rolü bulamazsa
     * {@code false} döndürür (fail-closed), dolayısıyla yeni kurulumda bir
     * yönetici izin ekranını açana kadar {@code USER} rolünün <b>tüm</b>
     * {@code @yetkiKontrol} korumalı yazma uçları 403 döndürüyordu ve neden
     * yalnızca log.warn ile belli oluyordu. Migration seed'i (V147) birincil
     * çözüm; bu metot migration uygulanmamış/yarım kalmış veritabanlarında ve
     * eski kurulumlarda güvenlik ağıdır.
     */
    @Transactional
    public void seedKontrolu() {
        try {
            List<Yetki> yetkiler = yetkiRepository.findAll();
            List<Yetki> etkinYetkiler = yetkiler;
            if (yetkiler.isEmpty()) {
                etkinYetkiler = yetkiRepository.saveAll(varsayilanYetkiListesi());
                log.info("sistem.yetki tablosu boştu; {} yetki kodu seed edildi", etkinYetkiler.size());
            } else {
                // Var olan kodlara ek olarak eksik kodu ekle (yeni modül eklenmişse).
                // DİKKAT: `varsayilanYetkiListesi()` saf bir üreticidir; kaydetme
                // yalnızca gerçekten eksik olanlar için yapılır. Daha önce
                // karşılaştırma amacıyla tüm liste kaydediliyordu (stream filtresi
                // içinde yan etki) ve var olan kodlar yeniden yazılıyordu.
                Set<String> varOlan = yetkiler.stream().map(Yetki::getKod).collect(Collectors.toSet());
                Set<String> beklenen = varsayilanYetkiKodlari();
                Set<String> eksik = new LinkedHashSet<>(beklenen);
                eksik.removeAll(varOlan);
                if (!eksik.isEmpty()) {
                    List<Yetki> eklenecek = varsayilanYetkiListesi().stream()
                            .filter(y -> eksik.contains(y.getKod()))
                            .collect(Collectors.toList());
                    etkinYetkiler = new ArrayList<>(yetkiler);
                    etkinYetkiler.addAll(yetkiRepository.saveAll(eklenecek));
                    log.info("Eksik yetki kodları eklendi: {}", eksik);
                }
            }
            List<Rol> sablonlar = rolRepository.findBySirketIdIsNull();
            if (sablonlar.isEmpty()) {
                sablonlar = varsayilanRolleriOlustur(etkinYetkiler);
                log.info("sistem.rol tablosu boştu; {} şablon rol seed edildi", sablonlar.size());
            } else {
                eksikRolleriTamamla(sablonlar, etkinYetkiler);
                sablonlar = rolRepository.findBySirketIdIsNull();
            }
            // V191: her şirket için eksik rol kopyalarını tamamla. Idempotenttir;
            // mevcut kiracı rollerine ve yetkilerine dokunmaz.
            int kopyalanan = 0;
            for (Sirket sirket : sirketRepository.findAll()) {
                kopyalanan += rolSablonlariniKopyala(sirket.getId(), sablonlar);
            }
            if (kopyalanan > 0) {
                log.info("Eksik kiracı rolleri tamamlandı: {} rol kopyalandı", kopyalanan);
            }
        } catch (Exception e) {
            // Seed başarısız olursa uygulama yine de ayağa kalkar; ADMIN rolü
            // sistemde her zaman var olduğu için yönetim yine de müdahale edebilir.
            log.error("Yetki/rol seed kontrolü başarısız oldu. ADMIN dışındaki roller "
                    + "için @yetkiKontrol kontrolleri reddedilecektir.", e);
        }
    }

    /** Beklenen tüm yetki kodları (yan etkisiz; tanım kaynağı: {@link #varsayilanYetkiListesi}). */
    private Set<String> varsayilanYetkiKodlari() {
        return varsayilanYetkiListesi().stream()
                .map(Yetki::getKod)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * Rol yetkilerini günceller.
     *
     * <p><b>Tenant kapsamı (V191):</b> rol artık kiracıya aittir, dolayısıyla
     * şirket ADMIN'i <b>kendi</b> kiracısının rolünü güncelleyebilir. Başka bir
     * kiracının rolü 404 olarak gizlenir (varlık sızdırılmaz). Platform
     * yöneticisi (beyaz liste) herhangi bir kiracının rolünü ve global şablonları
     * güncelleyebilir. Şablon rol (sirketId = NULL) kiracı aktörü için 404'tür:
     * değişikliği tüm kiracıları etkiler.
     */
    public Rol rolYetkileriniGuncelle(Long rolId, Set<Long> yetkiIdleri) {
        Rol rol = rolRepository.findById(rolId)
                .orElseThrow(() -> new ResourceNotFoundException("Rol", rolId));
        rolErisimiDogrula(rol);

        List<Yetki> secilenYetkiler = yetkiRepository.findAllById(yetkiIdleri);
        rol.setYetkiler(new HashSet<>(secilenYetkiler));

        Rol guncel = rolRepository.save(rol);
        log.info("Rol yetkileri güncellendi: {} (sirketId={}) -> {} yetki atandı",
                rol.getAd(), rol.getSirketId(), secilenYetkiler.size());
        return guncel;
    }

    /**
     * Aktörün bu rolü güncelleme yetkisi. Platform yöneticisi sınırsızdır;
     * diğerleri yalnızca aktif tenant'larına ait rolü güncelleyebilir. HTTP
     * isteğinde tenant bağlamı yoksa fail-closed davranılır (404). İstek bağlamı
     * olmayan dahilî çağrılar/testler etkilenmez.
     */
    private void rolErisimiDogrula(Rol rol) {
        if (kullaniciService.platformYoneticisiMi()) {
            return;
        }
        if (!tenantChecker.hasRequestContext()) {
            return; // dahilî çağrı / unit test
        }
        Long sirketId = tenantChecker.getCurrentSirketId();
        if (sirketId == null || rol.getSirketId() == null || !sirketId.equals(rol.getSirketId())) {
            throw new ResourceNotFoundException("Rol", rol.getId());
        }
    }

    /** Aktif kiracı; istek bağlamı yoksa {@code null} (global/şablon davranışı). */
    private Long aktifSirketId() {
        return tenantChecker.getCurrentSirketId();
    }

    private List<Yetki> varsayilanYetkileriOlustur() {
        return yetkiRepository.saveAll(varsayilanYetkiListesi());
    }

    /**
     * Varsayılan yetki kodlarını <b>kaydetmeden</b> üretir.
     *
     * <p>Karşılaştırma/filtreleme amaçlı çağrılarda yan etki olmaması için
     * ayrılmıştır; aksi halde "eksik kod hangileri" sorusundan sonra tüm
     * liste yeniden yazılıyordu.
     */
    private List<Yetki> varsayilanYetkiListesi() {
        List<Yetki> list = new ArrayList<>();
        // Cari Modülü
        list.add(Yetki.builder().kod("CARI_READ").modul("Cari").aciklama("Cari hesapları görüntüleme").build());
        list.add(Yetki.builder().kod("CARI_WRITE").modul("Cari").aciklama("Cari kart ekleme ve düzenleme").build());
        list.add(Yetki.builder().kod("CARI_DELETE").modul("Cari").aciklama("Cari kart silme").build());
        list.add(Yetki.builder().kod("CARI_EXPORT").modul("Cari").aciklama("Cari listesi Excel/PDF aktarımı").build());

        // Fatura Modülü
        list.add(Yetki.builder().kod("FATURA_READ").modul("Fatura").aciklama("Faturaları görüntüleme").build());
        list.add(Yetki.builder().kod("FATURA_WRITE").modul("Fatura").aciklama("Fatura oluşturma ve düzenleme").build());
        list.add(Yetki.builder().kod("FATURA_DELETE").modul("Fatura").aciklama("Fatura silme ve iptal etme").build());
        list.add(Yetki.builder().kod("FATURA_EXPORT").modul("Fatura").aciklama("Fatura listesi Excel/PDF aktarımı").build());

        // Stok & Envanter
        list.add(Yetki.builder().kod("STOK_READ").modul("Stok").aciklama("Stok listesini görüntüleme").build());
        list.add(Yetki.builder().kod("STOK_WRITE").modul("Stok").aciklama("Yeni stok ekleme ve güncelleme").build());
        list.add(Yetki.builder().kod("STOK_DELETE").modul("Stok").aciklama("Stok kaydı silme").build());
        list.add(Yetki.builder().kod("STOK_EXPORT").modul("Stok").aciklama("Stok listesi Excel/PDF aktarımı").build());

        // Finans (Banka, Kasa, Çek/Senet)
        list.add(Yetki.builder().kod("FINANS_READ").modul("Finans").aciklama("Banka, kasa ve çek/senet hareketlerini görüntüleme").build());
        list.add(Yetki.builder().kod("FINANS_WRITE").modul("Finans").aciklama("Kasa/Banka işlemi ve tahsilat/ödeme kaydı").build());
        list.add(Yetki.builder().kod("FINANS_DELETE").modul("Finans").aciklama("Finansal hareket silme").build());
        list.add(Yetki.builder().kod("FINANS_EXPORT").modul("Finans").aciklama("Ekstre ve finansal rapor aktarımı").build());

        // Sipariş & Teklif
        list.add(Yetki.builder().kod("SIPARIS_READ").modul("Siparis").aciklama("Sipariş ve satış tekliflerini görüntüleme").build());
        list.add(Yetki.builder().kod("SIPARIS_WRITE").modul("Siparis").aciklama("Yeni sipariş ve teklif oluşturma").build());
        list.add(Yetki.builder().kod("SIPARIS_DELETE").modul("Siparis").aciklama("Sipariş/teklif silme ve iptal").build());
        list.add(Yetki.builder().kod("SIPARIS_EXPORT").modul("Siparis").aciklama("Sipariş ve teklif mektubu aktarımı").build());

        // Satın Alma
        list.add(Yetki.builder().kod("SATINALMA_READ").modul("Satinalma").aciklama("Satınalma talep ve siparişlerini görüntüleme").build());
        list.add(Yetki.builder().kod("SATINALMA_WRITE").modul("Satinalma").aciklama("Satınalma talebi açma ve sipariş verme").build());
        list.add(Yetki.builder().kod("SATINALMA_DELETE").modul("Satinalma").aciklama("Satınalma kaydı silme").build());
        list.add(Yetki.builder().kod("SATINALMA_EXPORT").modul("Satinalma").aciklama("Satınalma raporları aktarımı").build());

        // İrsaliye
        list.add(Yetki.builder().kod("IRSALIYE_READ").modul("Irsaliye").aciklama("Sevk ve gelen irsaliyeleri görüntüleme").build());
        list.add(Yetki.builder().kod("IRSALIYE_WRITE").modul("Irsaliye").aciklama("İrsaliye düzenleme ve kabul").build());
        list.add(Yetki.builder().kod("IRSALIYE_DELETE").modul("Irsaliye").aciklama("İrsaliye kaydı silme").build());
        list.add(Yetki.builder().kod("IRSALIYE_EXPORT").modul("Irsaliye").aciklama("İrsaliye listesi aktarımı").build());

        // İnsan Kaynakları & Personel
        list.add(Yetki.builder().kod("IK_READ").modul("IK").aciklama("Personel, izin ve puantaj görüntüleme").build());
        list.add(Yetki.builder().kod("IK_WRITE").modul("IK").aciklama("Personel kaydı, izin ve masraf onayı").build());
        list.add(Yetki.builder().kod("IK_DELETE").modul("IK").aciklama("Personel/izin kaydı silme").build());
        list.add(Yetki.builder().kod("IK_EXPORT").modul("IK").aciklama("Bordro ve personel listesi aktarımı").build());

        // Raporlar & Analiz
        list.add(Yetki.builder().kod("RAPOR_READ").modul("Rapor").aciklama("Finansal ve ticari raporları görüntüleme").build());
        list.add(Yetki.builder().kod("RAPOR_EXPORT").modul("Rapor").aciklama("Rapor çıktılarını dışa aktarma").build());

        // Sistem & Yönetim
        list.add(Yetki.builder().kod("SISTEM_READ").modul("Sistem").aciklama("Sistem ayarları ve kullanıcıları görüntüleme").build());
        list.add(Yetki.builder().kod("SISTEM_WRITE").modul("Sistem").aciklama("Kullanıcı, rol ve sistem ayarları yönetimi").build());
        list.add(Yetki.builder().kod("SISTEM_DELETE").modul("Sistem").aciklama("Kullanıcı ve sistem kaydı silme").build());
        list.add(Yetki.builder().kod("SISTEM_EXPORT").modul("Sistem").aciklama("Sistem denetim ve yedekleme aktarımı").build());

        // REDTEAM/Faz1.4: V149 bu KODLARI seed ETMIYORDU. Sonuc: MUHASEBE rolu
        // sistem.rol'de hic olusmadigi icin YetkiKontrol (fail-closed) her
        // yetki kontrolunde false donuyor ve Onaylar ekraninin 3/5 sekmesi
        // kalici 403 veriyordu.
        // NOT: IK_READ/WRITE/DELETE/EXPORT kodlari zaten V149'da ve
        // varsayilanYetkiListesi'nin ust kisminda tanimliydi; tekrarlanmamalidir
        // (sistem.yetki.kod UNIQUE -> seedKontrolu rollback olurdu).
        // Eksik olan operasyon alt modulleri ekleniyor.
        list.add(Yetki.builder().kod("DEPO_READ").modul("Depo").aciklama("Depoları görüntüleme").build());
        list.add(Yetki.builder().kod("DEPO_WRITE").modul("Depo").aciklama("Depo ekleme ve düzenleme").build());
        list.add(Yetki.builder().kod("DEPO_DELETE").modul("Depo").aciklama("Depo kaydı silme").build());
        list.add(Yetki.builder().kod("KATEGORI_READ").modul("Kategori").aciklama("Stok kategorilerini görüntüleme").build());
        list.add(Yetki.builder().kod("KATEGORI_WRITE").modul("Kategori").aciklama("Stok kategorisi ekleme ve düzenleme").build());
        list.add(Yetki.builder().kod("KATEGORI_DELETE").modul("Kategori").aciklama("Stok kategorisi silme").build());
        list.add(Yetki.builder().kod("PROJE_READ").modul("Proje").aciklama("Projeleri görüntüleme").build());
        list.add(Yetki.builder().kod("PROJE_WRITE").modul("Proje").aciklama("Proje ekleme ve düzenleme").build());
        list.add(Yetki.builder().kod("PROJE_DELETE").modul("Proje").aciklama("Proje silme").build());

        // Çalışma Yönetimi
        list.add(Yetki.builder().kod("CALISMA_READ").modul("Çalışma Yönetimi").aciklama("Görevleri görüntüleme").build());
        list.add(Yetki.builder().kod("CALISMA_WRITE").modul("Çalışma Yönetimi").aciklama("Görev oluşturma ve düzenleme").build());
        list.add(Yetki.builder().kod("CALISMA_ASSIGN").modul("Çalışma Yönetimi").aciklama("Görev atama").build());
        list.add(Yetki.builder().kod("CALISMA_APPROVE").modul("Çalışma Yönetimi").aciklama("Görev tamamlama onayı verme").build());
        list.add(Yetki.builder().kod("CALISMA_REPORT").modul("Çalışma Yönetimi").aciklama("İş yükü ve performans raporları").build());
        list.add(Yetki.builder().kod("CALISMA_ADMIN").modul("Çalışma Yönetimi").aciklama("Departman ve çalışma yönetimi ayarları").build());

        // Belge Arşivi
        list.add(Yetki.builder().kod("ARSIV_READ").modul("Belge Arşivi").aciklama("Belgeleri görüntüleme").build());
        list.add(Yetki.builder().kod("ARSIV_WRITE").modul("Belge Arşivi").aciklama("Belge yükleme/güncelleme").build());
        list.add(Yetki.builder().kod("ARSIV_DELETE").modul("Belge Arşivi").aciklama("Belge arşivleme/silme").build());
        list.add(Yetki.builder().kod("ARSIV_APPROVE").modul("Belge Arşivi").aciklama("Belge onayı verme").build());
        list.add(Yetki.builder().kod("ARSIV_SHARE").modul("Belge Arşivi").aciklama("Belge erişim izinlerini yönetme").build());
        list.add(Yetki.builder().kod("ARSIV_ADMIN").modul("Belge Arşivi").aciklama("Arşiv yöneticisi").build());

        // Istisna Yonetim Merkezi
        list.add(Yetki.builder().kod("ISTISNA_READ").modul("Istisna").aciklama("Istisna vakalarini goruntuleme").build());
        list.add(Yetki.builder().kod("ISTISNA_WRITE").modul("Istisna").aciklama("Istisna acma, atama, adim ve durum islemleri").build());
        list.add(Yetki.builder().kod("ISTISNA_ADMIN").modul("Istisna").aciklama("Istisna kurali, eskalasyon politikasi ve SLA yonetimi").build());

        return list;
    }

    private List<Rol> varsayilanRolleriOlustur() {
        return varsayilanRolleriOlustur(tumYetkileriGetir());
    }

    /** Aynı iş, yetki listesi önceden biliniyorsa (gereksiz yeniden sorgu yok). */
    private List<Rol> varsayilanRolleriOlustur(List<Yetki> tumYetkiler) {
        List<Rol> list = new ArrayList<>();

        // ADMIN: tüm yetkiler. USER: operasyonel kapsam (tüm modüllerin
        // READ/WRITE'i; QA-03: kasa/banka finansal yazma yetkisi hariç).
        // Silme ve dışa aktarma yetkileri kasıtlı olarak verilmez; yetkiler
        // yalnızca YetkiYonetimi ekranından atanır.
        Set<Yetki> adminYetkileri = new HashSet<>(tumYetkiler);
        Set<Yetki> userYetkileri = tumYetkiler.stream()
                .filter(y -> (y.getKod().endsWith("_READ") || y.getKod().endsWith("_WRITE"))
                        && !"FINANS_WRITE".equals(y.getKod()))
                .collect(Collectors.toCollection(HashSet::new));

        list.add(Rol.builder().ad("ADMIN").aciklama("Tam Yetkili Sistem Yöneticisi").yetkiler(adminYetkileri).build());
        list.add(Rol.builder().ad("USER").aciklama("Standart Kullanıcı").yetkiler(userYetkileri).build());

        // REDTEAM/Faz1.4: MUHASEBE rolu buruda da üretilir. UI'da seçilebilen
        // ama sistem.rol'de hiç oluşturulmayan bir rol, YetkiKontrol'ün
        // fail-closed davranışı yüzünden tüm yetki kontrollerinde reddediliyordu
        // (Onaylar ekranının 3/5 sekmesi kalıcı 403). Kapsam V153 ile aynıdır:
        // finans + ik + operasyon okuma/yazma; DELETE ve EXPORT verilmez.
        Set<Yetki> muhasebeYetkileri = tumYetkiler.stream()
                .filter(y -> MUHASEBE_YETKI_KODLARI.contains(y.getKod()))
                .collect(Collectors.toCollection(HashSet::new));
        list.add(Rol.builder().ad("MUHASEBE").aciklama("Muhasebe / Finans Kullanıcısı")
                .yetkiler(muhasebeYetkileri).build());

        // Saha ve şoför rolleri operasyonel akışla uyumlu en az yetkiyle kurulur.
        for (Map.Entry<String, String[]> tanim : EKSIK_ROL_TANIMLARI.entrySet()) {
            String[] degerler = tanim.getValue();
            Set<Yetki> secili = tumYetkiler.stream()
                    .filter(y -> Arrays.asList(degerler).contains(y.getKod()))
                    .collect(Collectors.toCollection(HashSet::new));
            list.add(Rol.builder().ad(tanim.getKey()).aciklama(degerler[degerler.length - 1]).yetkiler(secili).build());
        }

        return rolRepository.saveAll(list);
    }
}
