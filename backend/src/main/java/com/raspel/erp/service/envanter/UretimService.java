package com.raspel.erp.service.envanter;

import com.raspel.erp.dto.envanter.*;
import com.raspel.erp.dto.ticaret.SatinalmaTalepDTO;
import com.raspel.erp.dto.ticaret.SatinalmaTalepKalemDTO;
import com.raspel.erp.entity.envanter.Recete;
import com.raspel.erp.entity.envanter.ReceteKalem;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.envanter.UretimEmri;
import com.raspel.erp.entity.envanter.UretimEmriLog;
import com.raspel.erp.entity.envanter.UretimHat;
import com.raspel.erp.entity.ticaret.SiparisKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.ReceteKalemRepository;
import com.raspel.erp.repository.envanter.ReceteRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.UretimEmriLogRepository;
import com.raspel.erp.repository.envanter.UretimEmriRepository;
import com.raspel.erp.repository.envanter.UretimHatRepository;
import com.raspel.erp.repository.ticaret.SiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.service.ticaret.SatinalmaTalepService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UretimService {

    private final ReceteRepository receteRepository;
    private final ReceteKalemRepository receteKalemRepository;
    private final UretimEmriRepository uretimEmriRepository;
    private final UretimHatRepository uretimHatRepository;
    private final UretimEmriLogRepository uretimEmriLogRepository;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final SiparisRepository siparisRepository;
    private final SiparisKalemRepository siparisKalemRepository;
    private final SatinalmaTalepService satinalmaTalepService;
    private final com.raspel.erp.service.sube.DepoStokService depoStokService;
    private final com.raspel.erp.service.envanter.StokSeriService stokSeriService;
    private final com.raspel.erp.service.envanter.MaliyetService maliyetService;
    private final com.raspel.erp.config.TenantChecker tenantChecker;
    private final com.raspel.erp.service.sistem.DonemService donemService;

    private static final BigDecimal YUZ = BigDecimal.valueOf(100);

    /** Baz miktar 0/negatifse 1 kabul edilir (eski reçeteler bozulmaz). */
    private static BigDecimal bazMiktarDegeri(BigDecimal v) {
        return (v == null || v.signum() <= 0) ? BigDecimal.ONE : v;
    }

    private static BigDecimal receteBaz(Recete r) {
        return r != null ? bazMiktarDegeri(r.getBazMiktar()) : BigDecimal.ONE;
    }

    /** Reçete fire oranı 0-100 aralığında olmalıdır; negatif/aşırı oran maliyet ve tüketimi bozar. */
    private static void fireOraniDogrula(BigDecimal fireOrani) {
        if (fireOrani != null && (fireOrani.signum() < 0 || fireOrani.compareTo(YUZ) > 0)) {
            throw new BusinessException("Reçete fire oranı 0-100 arasında olmalıdır. Girilen: " + fireOrani.stripTrailingZeros());
        }
    }

    // ---------- Reçeteler ----------

    @Transactional(readOnly = true)
    public List<ReceteDTO> receteler(Long sirketId) {
        return receteRepository.findBySirketIdOrderByAd(sirketId).stream()
                .map(this::receteDTO)
                .collect(Collectors.toList());
    }

    /** Reçeteleri ad/mamul araması ve aktiflik durumuna göre süzer (liste ve Excel için). */
    @Transactional(readOnly = true)
    public List<ReceteDTO> recetelerFiltreli(Long sirketId, String q, Boolean aktif) {
        java.util.Locale tr = new java.util.Locale("tr", "TR");
        String arama = q != null ? q.trim().toLowerCase(tr) : "";
        return receteler(sirketId).stream()
                .filter(r -> aktif == null
                        || (aktif ? !Boolean.FALSE.equals(r.getAktif()) : Boolean.FALSE.equals(r.getAktif())))
                .filter(r -> arama.isEmpty()
                        || (r.getAd() != null && r.getAd().toLowerCase(tr).contains(arama))
                        || (r.getUrunAd() != null && r.getUrunAd().toLowerCase(tr).contains(arama)))
                .toList();
    }

    @Transactional
    public ReceteDTO receteOlustur(ReceteDTO dto, Long sirketId) {
        if (dto.getAd() == null || dto.getAd().isBlank()) {
            throw new BusinessException("Reçete adı boş olamaz");
        }
        if (dto.getUrunId() == null) {
            throw new BusinessException("Üretilecek ürün (mamul) seçilmelidir");
        }
        fireOraniDogrula(dto.getFireOrani());
        // K1: mamul (urunId) başka şirketin stoğu olamaz; aksi halde reçete ve
        // dolayısıyla üretim girişi yabancı bir stoğa bağlanabilirdi.
        stokTenantDogrula(dto.getUrunId(), sirketId, "Ürün");
        Recete r = receteRepository.save(Recete.builder()
                .sirketId(sirketId)
                .ad(dto.getAd().trim())
                .urunId(dto.getUrunId())
                .aciklama(dto.getAciklama())
                .aktif(dto.getAktif() != null ? dto.getAktif() : true)
                .revizyon(dto.getRevizyon() != null ? dto.getRevizyon() : 1)
                .fireOrani(dto.getFireOrani() != null ? dto.getFireOrani() : BigDecimal.ZERO)
                .bazMiktar(bazMiktarDegeri(dto.getBazMiktar()))
                .bazBirim(dto.getBazBirim())
                .notlar(dto.getNotlar())
                .build());
        kalemleriKaydet(r.getId(), dto.getKalemler(), sirketId);
        return receteDTO(r);
    }

    @Transactional
    public ReceteDTO receteGuncelle(Long id, ReceteDTO dto, Long sirketId) {
        Recete r = receteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reçete", id));
        sirketKontrol(r.getSirketId(), sirketId);
        if (dto.getAd() != null && !dto.getAd().isBlank()) r.setAd(dto.getAd().trim());
        if (dto.getUrunId() != null) {
            // K1: reçete güncellemesinde mamul değiştiriliyorsa yeni mamul de
            // aktif şirkete ait olmalıdır.
            stokTenantDogrula(dto.getUrunId(), sirketId, "Ürün");
            r.setUrunId(dto.getUrunId());
        }
        r.setAciklama(dto.getAciklama());
        if (dto.getAktif() != null) r.setAktif(dto.getAktif());
        if (dto.getFireOrani() != null) {
            fireOraniDogrula(dto.getFireOrani());
            r.setFireOrani(dto.getFireOrani());
        }
        if (dto.getBazMiktar() != null) r.setBazMiktar(bazMiktarDegeri(dto.getBazMiktar()));
        r.setBazBirim(dto.getBazBirim());
        r.setNotlar(dto.getNotlar());
        r.setRevizyon((r.getRevizyon() != null ? r.getRevizyon() : 1) + 1);
        receteRepository.save(r);
        if (dto.getKalemler() != null) {
            receteKalemRepository.deleteByReceteId(id);
            kalemleriKaydet(id, dto.getKalemler(), sirketId);
        }
        return receteDTO(r);
    }

    private void kalemleriKaydet(Long receteId, List<ReceteKalemDTO> kalemler, Long sirketId) {
        if (kalemler == null) return;
        for (ReceteKalemDTO k : kalemler) {
            if (k.getHammaddeId() == null) continue;
            // REDTEAM C4: negatif miktar/fire oranı kaydedilirse üretim
            // tamamlandığında "gereken hammadde" negatif olur, yetersizlik
            // kontrolü atlanır ve stok ARTAR. Kayıt anında reddet.
            if (k.getMiktar() == null || k.getMiktar().signum() <= 0) {
                throw new com.raspel.erp.exception.BusinessException(
                        "Reçete kalemi miktarı pozitif olmalıdır. Hammadde: " + k.getHammaddeId());
            }
            if (k.getFireOrani() != null && (k.getFireOrani().signum() < 0 || k.getFireOrani().compareTo(YUZ) > 0)) {
                throw new com.raspel.erp.exception.BusinessException(
                        "Reçete kalemi fire oranı 0-100 arasında olmalıdır. Hammadde: " + k.getHammaddeId());
            }
            // K1: reçeteye başka şirketin hammaddesi bağlanamaz (üretim
            // tamamlandığında yabancı stok tüketimine yol açardı).
            stokTenantDogrula(k.getHammaddeId(), sirketId, "Hammadde");
            receteKalemRepository.save(ReceteKalem.builder()
                    .receteId(receteId)
                    .hammaddeId(k.getHammaddeId())
                    .miktar(k.getMiktar())
                    .birim(k.getBirim())
                    .fireOrani(k.getFireOrani() != null ? k.getFireOrani() : BigDecimal.ZERO)
                    .build());
        }
    }

    @Transactional
    public void receteSil(Long id, Long sirketId) {
        Recete r = receteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reçete", id));
        sirketKontrol(r.getSirketId(), sirketId);
        receteKalemRepository.deleteByReceteId(id);
        receteRepository.delete(r);
    }

    // ---------- Üretim emirleri ----------

    @Transactional(readOnly = true)
    public List<UretimEmriDTO> uretimEmirleri(Long sirketId) {
        return uretimEmriRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId).stream()
                .map(this::emriDTO)
                .collect(Collectors.toList());
    }

    /**
     * Üretim emirleri ekranı için sunucu taraflı arama/filtre/sayfalama.
     * Boş {@code durum}/{@code oncelik} ve {@code null} tarihler filtre uygulamaz.
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<UretimEmriDTO> filtreliEmirler(
            Long sirketId, String q, String durum, String oncelik, Long hatId, Boolean geciken, Boolean buAy,
            LocalDate baslangic, LocalDate bitis,
            org.springframework.data.domain.Pageable pageable) {
        String qq = com.raspel.erp.util.AramaTemizleyici.like(q);
        String dd = (durum == null || durum.isBlank()) ? null : durum.trim();
        String oo = (oncelik == null || oncelik.isBlank()) ? null : oncelik.trim();
        LocalDateTime ayBaslangic = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        return uretimEmriRepository.filtreliGetir(sirketId, qq, dd, oo, hatId,
                Boolean.TRUE.equals(geciken), Boolean.TRUE.equals(buAy), ayBaslangic,
                baslangic, bitis, LocalDate.now(), pageable)
                .map(this::emriDTO);
    }

    @Transactional
    public UretimEmriDTO uretimEmriOlustur(UretimEmriDTO dto, Long sirketId) {
        if (dto.getUrunId() == null) {
            throw new BusinessException("Ürün seçilmelidir");
        }
        if (dto.getMiktar() == null || dto.getMiktar().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Üretim miktarı 0'dan büyük olmalıdır");
        }
        // K1: mamul ve depo referansları aktif şirkete ait olmalı. Bu kontrol
        // yokken A şirketi bağlamında B şirketinin stoğuna üretim emri açılabiliyor,
        // emir tamamlandığında da B stoğuna giriş yazılabiliyordu.
        stokTenantDogrula(dto.getUrunId(), sirketId, "Ürün");
        Long depoId = depoDogrula(dto.getDepoId(), sirketId);
        UretimEmri e = uretimEmriRepository.save(UretimEmri.builder()
                .sirketId(sirketId)
                .siparisId(dto.getSiparisId())
                .urunId(dto.getUrunId())
                .miktar(dto.getMiktar())
                .durum(UretimEmri.Durum.TASLAK.name())
                .oncelik(dto.getOncelik() != null ? dto.getOncelik() : "NORMAL")
                .planlananBaslangic(dto.getPlanlananBaslangic())
                .planlananBitis(dto.getPlanlananBitis())
                .sorumluPersonelId(dto.getSorumluPersonelId())
                .depoId(depoId)
                .hatId(hatDogrula(dto.getHatId(), sirketId))
                .aciklama(dto.getAciklama())
                .notlar(dto.getNotlar())
                .fireMiktar(BigDecimal.ZERO)
                .hammaddeMaliyeti(BigDecimal.ZERO)
                .iscilikMaliyeti(BigDecimal.ZERO)
                .toplamMaliyet(BigDecimal.ZERO)
                .build());
        logYaz(e.getId(), null, UretimEmri.Durum.TASLAK.name(), null, "Emir oluşturuldu");
        return emriDTO(e);
    }

    /** Emri bir üretim hattına atar veya atamayı kaldırır (hatId null). */
    @Transactional
    public UretimEmriDTO emirHatAta(Long id, Long hatId, Long sirketId, Long kullaniciId) {
        UretimEmri e = emirGetir(id, sirketId);
        if (UretimEmri.Durum.TAMAMLANDI.name().equals(e.getDurum())
                || UretimEmri.Durum.IPTAL.name().equals(e.getDurum())) {
            throw new BusinessException("Tamamlanmış veya iptal edilmiş emre hat atanamaz");
        }
        e.setHatId(hatDogrula(hatId, sirketId));
        uretimEmriRepository.save(e);
        logYaz(e.getId(), e.getDurum(), e.getDurum(), kullaniciId, "Hat ataması güncellendi");
        return emriDTO(e);
    }

    @Transactional
    public UretimEmriDTO emirBaslat(Long id, Long sirketId, Long kullaniciId) {        UretimEmri e = emirGetir(id, sirketId);
        if (!UretimEmri.Durum.TASLAK.name().equals(e.getDurum())) {
            throw new BusinessException("Yalnızca taslak emir başlatılabilir (durum: " + e.getDurum() + ")");
        }
        String onceki = e.getDurum();
        e.setDurum(UretimEmri.Durum.URETIMDE.name());
        if (e.getBaslamaTarihi() == null) e.setBaslamaTarihi(LocalDateTime.now());
        uretimEmriRepository.save(e);
        logYaz(e.getId(), onceki, e.getDurum(), kullaniciId, null);
        return emriDTO(e);
    }

    @Transactional
    public UretimEmriDTO emirIptal(Long id, Long sirketId, String aciklama, Long kullaniciId) {
        UretimEmri e = emirGetir(id, sirketId);
        if (UretimEmri.Durum.TAMAMLANDI.name().equals(e.getDurum())
                || UretimEmri.Durum.IPTAL.name().equals(e.getDurum())) {
            throw new BusinessException("Bu emir iptal edilemez (durum: " + e.getDurum() + ")");
        }
        String onceki = e.getDurum();
        e.setDurum(UretimEmri.Durum.IPTAL.name());
        uretimEmriRepository.save(e);
        logYaz(e.getId(), onceki, e.getDurum(), kullaniciId, aciklama);
        return emriDTO(e);
    }

    @Transactional
    public UretimEmriDTO emirTamamla(Long id, Long sirketId, UretimTamamlaIstek istek, Long kullaniciId) {
        // Satırı kilitle: durum kontrolü ve hammadde tüketimi/mamul üretimi tek
        // atomik işlem olmalı. Kilit olmadan iki eşzamanlı istek "TAMAMLANDI"
        // kontrolünü ikisi de geçip hammaddeyi iki kez tüketiyor, mamulü iki kez
        // üretiyor ve stok/maliyet şişmesine yol açıyordu.
        UretimEmri e = uretimEmriRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("UretimEmri", id));
        tenantChecker.check(e.getSirketId(), "Uretim Emri");
        if (!e.getSirketId().equals(sirketId)) {
            throw new ResourceNotFoundException("UretimEmri", id);
        }
        if (UretimEmri.Durum.TAMAMLANDI.name().equals(e.getDurum())
                || UretimEmri.Durum.IPTAL.name().equals(e.getDurum())) {
            throw new BusinessException("Bu üretim emri tamamlanamaz (durum: " + e.getDurum() + ")");
        }

        // Emir tarihi (oluşturma günü) kilitli döneme düşüyorsa stok/maliyet yazımı
        // yapılamaz; hareketler de bu tarihle yazılır.
        LocalDate emirTarihi = e.getOlusturmaTarihi() != null
                ? e.getOlusturmaTarihi().toLocalDate() : LocalDate.now();
        donemService.kilitKontrol(sirketId, emirTarihi, "üretim emri tamamlama");

        BigDecimal plan = e.getMiktar();
        BigDecimal uretilen = istek != null && istek.getUretilenMiktar() != null ? istek.getUretilenMiktar() : plan;
        if (uretilen == null || uretilen.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Üretilen miktar 0'dan büyük olmalıdır");
        }
        BigDecimal fire = istek != null && istek.getFireMiktar() != null ? istek.getFireMiktar() : BigDecimal.ZERO;
        if (fire.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Fire miktarı negatif olamaz");
        }
        BigDecimal iscilik = istek != null && istek.getIscilikMaliyeti() != null ? istek.getIscilikMaliyeti() : BigDecimal.ZERO;
        if (iscilik.signum() < 0) {
            throw new BusinessException("İşçilik maliyeti negatif olamaz");
        }

        Recete recete = receteRepository.findFirstBySirketIdAndUrunIdAndAktifTrueOrderByRevizyonDesc(sirketId, e.getUrunId())
                .orElseThrow(() -> new BusinessException("Bu ürün için tanımlı reçete bulunamadı"));
        List<ReceteKalem> kalemler = receteKalemRepository.findByReceteId(recete.getId());
        Long depoId = depoStokService.coz(e.getDepoId(), e.getSirketId());

        BigDecimal receteFire = recete.getFireOrani() != null ? recete.getFireOrani() : BigDecimal.ZERO;
        fireOraniDogrula(receteFire);
        // Ölçekleme: baz miktar (varsayılan 1) üzerinden N birim çıktı.
        BigDecimal uretimAdedi = uretilen.add(fire).divide(receteBaz(recete), 8, RoundingMode.HALF_UP);
        BigDecimal toplamTuketim = uretimAdedi.multiply(BigDecimal.ONE.add(receteFire.divide(YUZ, 6, RoundingMode.HALF_UP)));

        BigDecimal hammaddeMaliyet = BigDecimal.ZERO;
        for (ReceteKalem k : kalemler) {
            // REDTEAM C4: Bu satır SAVUNMA DERİNLİĞİ. Reçete kaydı eski/elle
            // bozulmuş olabilir; negatif miktar yine de stok ARTIRAMAZ.
            if (k.getMiktar() == null || k.getMiktar().signum() <= 0) {
                throw new BusinessException("Reçete kalemi miktarı pozitif olmalıdır (hammadde: "
                        + k.getHammaddeId() + ").");
            }
            BigDecimal kalemFire = k.getFireOrani() != null ? k.getFireOrani() : BigDecimal.ZERO;
            if (kalemFire.signum() < 0 || kalemFire.compareTo(YUZ) > 0) {
                throw new BusinessException("Reçete kalemi fire oranı 0-100 arasında olmalıdır (hammadde: "
                        + k.getHammaddeId() + ").");
            }
            BigDecimal gereken = k.getMiktar()
                    .multiply(toplamTuketim)
                    .multiply(BigDecimal.ONE.add(kalemFire.divide(YUZ, 6, RoundingMode.HALF_UP)))
                    .setScale(2, RoundingMode.HALF_UP);
            Stok hammadde = stokRepository.findByIdForUpdate(k.getHammaddeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hammadde", k.getHammaddeId()));
            // REDTEAM C4: stok düşümünden ÖNCE tenant kontrolü. Aksi halde
            // başka şirketin hammadde stoğu azaltılabilirdi.
            tenantChecker.check(hammadde.getSirketId(), "Stok");
            BigDecimal mevcut = hammadde.getMiktar() != null ? hammadde.getMiktar() : BigDecimal.ZERO;
            if (mevcut.compareTo(gereken) < 0) {
                throw new BusinessException("Yetersiz hammadde stoğu: " + hammadde.getAd()
                        + " (mevcut: " + mevcut + ", gerekli: " + gereken + ")");
            }
            hammadde.setMiktar(mevcut.subtract(gereken));
            stokRepository.save(hammadde);
            var uretimSerileri = stokSeriService.fefoTuket(hammadde.getId(), depoId, gereken);
            Long uretimSeriId = uretimSerileri.size() == 1 ? uretimSerileri.get(0) : null;
            stokHareketRepository.save(StokHareket.builder()
                    .stok(hammadde).tur("CIKIS").miktar(gereken)
                    .hareketTarihi(emirTarihi).aciklama("Üretim: " + recete.getAd())
                    .depoId(depoId)
                    .seriId(uretimSeriId)
                    .kaynakTip("URETIM").kaynakId(e.getId())
                    .build());
            depoStokService.guncelle(depoId, hammadde.getId(), gereken.negate());
            BigDecimal hammaddeBirim = maliyetService.cikisIsle(hammadde, gereken, mevcut.subtract(gereken),
                    e.getSirketId(), "URETIM", e.getId());
            if (hammaddeBirim == null) hammaddeBirim = BigDecimal.ZERO;
            hammaddeMaliyet = hammaddeMaliyet.add(gereken.multiply(hammaddeBirim));
        }

        Stok mamul = stokRepository.findByIdForUpdate(e.getUrunId())
                .orElseThrow(() -> new ResourceNotFoundException("Ürün", e.getUrunId()));
        // K1: mamulün (üretim girişinin yazılacağı stoğun) aktif şirkete ait
        // olduğu doğrulanır. Tenant kontrolü olmadığında A bağlamında B stoğuna
        // mamul girişi yazılabiliyordu. Kontrol stok yazımından ÖNCE yapılır;
        // hata durumunda @Transactional tüm tüketimleri geri alır.
        stokTenantDogrula(mamul, sirketId, "Ürün");
        BigDecimal eskiMamulMiktar = mamul.getMiktar() != null ? mamul.getMiktar() : BigDecimal.ZERO;
        mamul.setMiktar(eskiMamulMiktar.add(uretilen));
        stokRepository.save(mamul);
        // Mamul birim maliyeti: tüketilen hammadde + işçilik maliyetinin toplamının
        // üretilen miktara oranı. İşçilik de stok maliyetine yansıtılır; aksi
        // halde emir toplam maliyeti ile mamulün stok maliyeti çelişir.
        BigDecimal toplamMaliyet = hammaddeMaliyet.add(iscilik).setScale(2, RoundingMode.HALF_UP);
        BigDecimal mamulBirimMaliyet = uretilen.signum() > 0
                ? toplamMaliyet.divide(uretilen, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        maliyetService.girisIsle(mamul, eskiMamulMiktar, uretilen, mamulBirimMaliyet,
                e.getSirketId(), "URETIM", e.getId());
        stokHareketRepository.save(StokHareket.builder()
                .stok(mamul).tur("GIRIS").miktar(uretilen)
                .hareketTarihi(emirTarihi).aciklama("Üretim: " + recete.getAd())
                .depoId(depoId)
                .kaynakTip("URETIM").kaynakId(e.getId())
                .build());
        depoStokService.guncelle(depoId, mamul.getId(), uretilen);

        String oncekiDurum = e.getDurum();
        e.setUretilenMiktar(uretilen);
        e.setFireMiktar(fire);
        e.setHammaddeMaliyeti(hammaddeMaliyet.setScale(2, RoundingMode.HALF_UP));
        e.setIscilikMaliyeti(iscilik.setScale(2, RoundingMode.HALF_UP));
        e.setToplamMaliyet(toplamMaliyet);
        if (e.getBaslamaTarihi() == null) e.setBaslamaTarihi(LocalDateTime.now());
        e.setDurum(UretimEmri.Durum.TAMAMLANDI.name());
        e.setTamamlanmaTarihi(LocalDateTime.now());
        if (istek != null && istek.getAciklama() != null && !istek.getAciklama().isBlank()) {
            e.setAciklama(istek.getAciklama());
        }
        uretimEmriRepository.save(e);
        logYaz(e.getId(), oncekiDurum, e.getDurum(), kullaniciId,
                "Üretilen: " + uretilen + ", Fire: " + fire + ", Maliyet: " + toplamMaliyet);
        log.info("Üretim emri tamamlandı - ID: {}, Ürün: {}, Üretilen: {}, Fire: {}",
                id, mamul.getAd(), uretilen, fire);
        return emriDTO(e);
    }

    @Transactional(readOnly = true)
    public List<UretimEmriLogDTO> emirGecmisi(Long id, Long sirketId) {
        emirGetir(id, sirketId);
        return uretimEmriLogRepository.findByUretimEmriIdOrderByOlusturmaTarihiDesc(id).stream()
                .map(l -> UretimEmriLogDTO.builder()
                        .id(l.getId()).uretimEmriId(l.getUretimEmriId())
                        .oncekiDurum(l.getOncekiDurum()).yeniDurum(l.getYeniDurum())
                        .kullaniciId(l.getKullaniciId()).aciklama(l.getAciklama())
                        .olusturmaTarihi(l.getOlusturmaTarihi())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Belirli bir ürün için istenen miktarı üretmek üzere gerekli hammadde ihtiyacını
     * (fire dahil), mevcut stoğu ve eksik miktarı hesaplar.
     */
    @Transactional(readOnly = true)
    public UretimIhtiyacDTO ihtiyacAnalizi(Long urunId, BigDecimal miktar, Long sirketId) {
        if (urunId == null || miktar == null || miktar.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Ürün ve miktar zorunludur");
        }
        Recete recete = receteRepository.findFirstBySirketIdAndUrunIdAndAktifTrueOrderByRevizyonDesc(sirketId, urunId)
                .orElseThrow(() -> new BusinessException("Bu ürün için tanımlı reçete bulunamadı"));
        List<ReceteKalem> kalemler = receteKalemRepository.findByReceteId(recete.getId());
        BigDecimal receteFire = recete.getFireOrani() != null ? recete.getFireOrani() : BigDecimal.ZERO;
        // Ölçekleme: baz miktar (varsayılan 1) üzerinden istenen miktar.
        BigDecimal katsayi = miktar.divide(receteBaz(recete), 8, RoundingMode.HALF_UP);
        BigDecimal toplamMiktar = katsayi.multiply(BigDecimal.ONE.add(receteFire.divide(YUZ, 6, RoundingMode.HALF_UP)));

        boolean yeterli = true;
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        List<UretimIhtiyacKalemDTO> sonuc = new ArrayList<>();
        for (ReceteKalem k : kalemler) {
            Stok hammadde = stokRepository.findById(k.getHammaddeId()).orElse(null);
            if (hammadde == null) continue;
            BigDecimal kalemFire = k.getFireOrani() != null ? k.getFireOrani() : BigDecimal.ZERO;
            BigDecimal gerekli = (k.getMiktar() != null ? k.getMiktar() : BigDecimal.ZERO)
                    .multiply(toplamMiktar)
                    .multiply(BigDecimal.ONE.add(kalemFire.divide(YUZ, 6, RoundingMode.HALF_UP)))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal mevcut = hammadde.getMiktar() != null ? hammadde.getMiktar() : BigDecimal.ZERO;
            BigDecimal eksik = mevcut.compareTo(gerekli) < 0 ? gerekli.subtract(mevcut) : BigDecimal.ZERO;
            if (eksik.compareTo(BigDecimal.ZERO) > 0) yeterli = false;
            BigDecimal fiyat = hammadde.getFiyat() != null ? hammadde.getFiyat() : BigDecimal.ZERO;
            BigDecimal tutar = gerekli.multiply(fiyat);
            toplamMaliyet = toplamMaliyet.add(tutar);
            sonuc.add(UretimIhtiyacKalemDTO.builder()
                    .hammaddeId(hammadde.getId())
                    .hammaddeAd(hammadde.getAd())
                    .birim(k.getBirim() != null ? k.getBirim() : hammadde.getBirim())
                    .gerekli(gerekli).mevcut(mevcut).eksik(eksik)
                    .birimFiyat(fiyat).tutar(tutar.setScale(2, RoundingMode.HALF_UP))
                    .build());
        }
        return UretimIhtiyacDTO.builder()
                .urunId(urunId).urunAd(stokAd(urunId))
                .miktar(miktar).fireOrani(receteFire)
                .toplamMaliyet(toplamMaliyet.setScale(2, RoundingMode.HALF_UP))
                .yeterli(yeterli).kalemler(sonuc)
                .build();
    }

    /** Bir üretim emrinin eksik hammaddeleri için satınalma talebi oluşturur. */
    @Transactional
    public SatinalmaTalepDTO ihtiyactanSatinalmaTalebi(Long id, Long sirketId, String talepEden) {
        UretimEmri e = emirGetir(id, sirketId);
        BigDecimal hedef = e.getMiktar();
        UretimIhtiyacDTO ihtiyac = ihtiyacAnalizi(e.getUrunId(), hedef, sirketId);
        List<SatinalmaTalepKalemDTO> eksikler = ihtiyac.getKalemler().stream()
                .filter(k -> k.getEksik() != null && k.getEksik().compareTo(BigDecimal.ZERO) > 0)
                .map(k -> SatinalmaTalepKalemDTO.builder()
                        .stokId(k.getHammaddeId())
                        .stokAdi(k.getHammaddeAd())
                        .miktar(k.getEksik())
                        .birim(k.getBirim())
                        .tahminiBirimFiyat(k.getBirimFiyat())
                        .build())
                .collect(Collectors.toList());
        if (eksikler.isEmpty()) {
            throw new BusinessException("Bu emir için eksik hammadde yok");
        }
        SatinalmaTalepDTO dto = SatinalmaTalepDTO.builder()
                .talepNo("UME-" + e.getId() + "-" + System.currentTimeMillis() % 100000)
                .tarih(LocalDate.now())
                .talepEden(talepEden != null && !talepEden.isBlank() ? talepEden : "Üretim")
                .departman("Üretim")
                .sirketId(sirketId)
                .aciklama("Üretim emri #" + e.getId() + " (" + ihtiyac.getUrunAd() + ") eksik hammaddeleri")
                .kalemler(eksikler)
                .build();
        return satinalmaTalepService.olustur(dto);
    }

    /** Sipariş kalemlerinden, stok bağlı olanlar için üretim emri(leri) oluşturur. */
    @Transactional
    public List<UretimEmriDTO> siparistenEmirOlustur(Long siparisId, Long sirketId) {
        var siparis = siparisRepository.findById(siparisId)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", siparisId));
        if (sirketId != null && siparis.getSirketId() != null && !sirketId.equals(siparis.getSirketId())) {
            throw new BusinessException("Bu siparişe erişim yetkiniz yok");
        }
        List<SiparisKalem> kalemler = siparisKalemRepository.findBySiparisId(siparisId);
        List<UretimEmriDTO> olusanlar = new ArrayList<>();
        for (SiparisKalem k : kalemler) {
            if (k.getStokId() == null || k.getMiktar() == null || k.getMiktar().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            UretimEmriDTO dto = UretimEmriDTO.builder()
                    .siparisId(siparisId)
                    .urunId(k.getStokId())
                    .miktar(k.getMiktar())
                    .oncelik("YUKSEK")
                    .aciklama("Sipariş #" + siparis.getSiparisNo() + " için otomatik üretim emri")
                    .build();
            olusanlar.add(uretimEmriOlustur(dto, sirketId));
        }
        if (olusanlar.isEmpty()) {
            throw new BusinessException("Siparişte üretime uygun (stok bağlı) kalem yok");
        }
        return olusanlar;
    }

    @Transactional(readOnly = true)
    public UretimOzetDTO ozet(Long sirketId) {
        List<UretimEmri> emirler = uretimEmriRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        LocalDate bugun = LocalDate.now();
        YearMonth buAy = YearMonth.from(bugun);
        long taslak = 0, uretimde = 0, tamamlandi = 0, iptal = 0, geciken = 0, buAyTamamlanan = 0;
        BigDecimal toplamUretilen = BigDecimal.ZERO;
        BigDecimal toplamFire = BigDecimal.ZERO;
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        long sureSayisi = 0;
        BigDecimal toplamSureSaat = BigDecimal.ZERO;
        for (UretimEmri e : emirler) {
            String d = e.getDurum();
            if (UretimEmri.Durum.TASLAK.name().equals(d)) taslak++;
            else if (UretimEmri.Durum.URETIMDE.name().equals(d)) uretimde++;
            else if (UretimEmri.Durum.TAMAMLANDI.name().equals(d)) tamamlandi++;
            else if (UretimEmri.Durum.IPTAL.name().equals(d)) iptal++;
            if (e.getPlanlananBitis() != null && e.getPlanlananBitis().isBefore(bugun)
                    && !UretimEmri.Durum.TAMAMLANDI.name().equals(d)
                    && !UretimEmri.Durum.IPTAL.name().equals(d)) {
                geciken++;
            }
            if (e.getTamamlanmaTarihi() != null && YearMonth.from(e.getTamamlanmaTarihi()).equals(buAy)) {
                buAyTamamlanan++;
            }
            if (e.getUretilenMiktar() != null) toplamUretilen = toplamUretilen.add(e.getUretilenMiktar());
            if (e.getFireMiktar() != null) toplamFire = toplamFire.add(e.getFireMiktar());
            if (e.getToplamMaliyet() != null) toplamMaliyet = toplamMaliyet.add(e.getToplamMaliyet());
            if (e.getBaslamaTarihi() != null && e.getTamamlanmaTarihi() != null) {
                toplamSureSaat = toplamSureSaat.add(BigDecimal.valueOf(
                        Duration.between(e.getBaslamaTarihi(), e.getTamamlanmaTarihi()).toMinutes() / 60.0));
                sureSayisi++;
            }
        }
        BigDecimal toplam = toplamUretilen.add(toplamFire);
        BigDecimal fireOrani = toplam.compareTo(BigDecimal.ZERO) > 0
                ? toplamFire.multiply(YUZ).divide(toplam, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal ortSure = sureSayisi > 0
                ? toplamSureSaat.divide(BigDecimal.valueOf(sureSayisi), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return UretimOzetDTO.builder()
                .taslak(taslak).uretimde(uretimde).tamamlandi(tamamlandi).iptal(iptal)
                .geciken(geciken).buAyTamamlanan(buAyTamamlanan)
                .fireOrani(fireOrani).ortalamaSureSaat(ortSure)
                .toplamUretilen(toplamUretilen.setScale(2, RoundingMode.HALF_UP))
                .toplamFire(toplamFire.setScale(2, RoundingMode.HALF_UP))
                .toplamMaliyet(toplamMaliyet.setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    // ---------- Analiz ----------

    /**
     * Yönetim odaklı dönem analizi: toplam üretim/fire/maliyet, ürün bazlı
     * kırılım ve aylık seyir. Tamamlanmış emirler üzerinden hesaplanır.
     */
    @Transactional(readOnly = true)
    public UretimAnalizDTO analiz(Long sirketId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bit = bitis != null ? bitis : LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bit.minusMonths(11).withDayOfMonth(1);
        if (bas.isAfter(bit)) {
            LocalDate gecici = bas;
            bas = bit;
            bit = gecici;
        }
        List<UretimEmri> emirler = uretimEmriRepository
                .tamamlananlarAralikta(sirketId, bas.atStartOfDay(), bit.plusDays(1).atStartOfDay());

        BigDecimal toplamUretilen = BigDecimal.ZERO;
        BigDecimal toplamFire = BigDecimal.ZERO;
        BigDecimal toplamMaliyet = BigDecimal.ZERO;
        BigDecimal toplamSure = BigDecimal.ZERO;
        long sureSayisi = 0;

        java.util.Map<Long, List<UretimEmri>> uruneGore = new java.util.LinkedHashMap<>();
        java.util.Map<YearMonth, BigDecimal[]> ayaGore = new java.util.TreeMap<>();

        for (UretimEmri e : emirler) {
            BigDecimal uretilen = sifir(e.getUretilenMiktar());
            BigDecimal fire = sifir(e.getFireMiktar());
            BigDecimal maliyet = sifir(e.getToplamMaliyet());
            toplamUretilen = toplamUretilen.add(uretilen);
            toplamFire = toplamFire.add(fire);
            toplamMaliyet = toplamMaliyet.add(maliyet);
            if (e.getBaslamaTarihi() != null && e.getTamamlanmaTarihi() != null) {
                toplamSure = toplamSure.add(BigDecimal.valueOf(
                        Duration.between(e.getBaslamaTarihi(), e.getTamamlanmaTarihi()).toMinutes() / 60.0));
                sureSayisi++;
            }
            uruneGore.computeIfAbsent(e.getUrunId(), k -> new ArrayList<>()).add(e);
            if (e.getTamamlanmaTarihi() != null) {
                YearMonth ay = YearMonth.from(e.getTamamlanmaTarihi());
                BigDecimal[] d = ayaGore.computeIfAbsent(ay, k -> new BigDecimal[]{
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
                d[0] = d[0].add(uretilen);
                d[1] = d[1].add(fire);
                d[2] = d[2].add(maliyet);
            }
        }

        List<UretimAnalizUrunDTO> urunler = uruneGore.entrySet().stream()
                .map(giris -> {
                    BigDecimal uretilen = BigDecimal.ZERO;
                    BigDecimal fire = BigDecimal.ZERO;
                    BigDecimal maliyet = BigDecimal.ZERO;
                    for (UretimEmri e : giris.getValue()) {
                        uretilen = uretilen.add(sifir(e.getUretilenMiktar()));
                        fire = fire.add(sifir(e.getFireMiktar()));
                        maliyet = maliyet.add(sifir(e.getToplamMaliyet()));
                    }
                    return UretimAnalizUrunDTO.builder()
                            .urunId(giris.getKey())
                            .urunAd(stokAd(giris.getKey()))
                            .emirSayisi(giris.getValue().size())
                            .uretilen(olcek(uretilen))
                            .fire(olcek(fire))
                            .fireOrani(fireOrani(fire, uretilen))
                            .toplamMaliyet(olcek(maliyet))
                            .birimMaliyet(birimMaliyet(maliyet, uretilen))
                            .build();
                })
                .sorted((a, b) -> b.getToplamMaliyet().compareTo(a.getToplamMaliyet()))
                .toList();

        List<UretimAnalizTrendDTO> trend = ayaGore.entrySet().stream()
                .map(giris -> UretimAnalizTrendDTO.builder()
                        .donem(giris.getKey().toString())
                        .uretilen(olcek(giris.getValue()[0]))
                        .fire(olcek(giris.getValue()[1]))
                        .maliyet(olcek(giris.getValue()[2]))
                        .build())
                .toList();

        BigDecimal ortalamaSure = sureSayisi > 0
                ? toplamSure.divide(BigDecimal.valueOf(sureSayisi), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return UretimAnalizDTO.builder()
                .toplamUretilen(olcek(toplamUretilen))
                .toplamFire(olcek(toplamFire))
                .fireOrani(fireOrani(toplamFire, toplamUretilen))
                .toplamMaliyet(olcek(toplamMaliyet))
                .birimMaliyet(birimMaliyet(toplamMaliyet, toplamUretilen))
                .ortalamaSureSaat(ortalamaSure)
                .tamamlananEmir(emirler.size())
                .urunler(urunler)
                .trend(trend)
                .build();
    }

    /** Takvim/Gantt görünümü: planlanan tarih aralığıyla kesişen emirler. */
    @Transactional(readOnly = true)
    public List<UretimEmriDTO> takvim(Long sirketId, LocalDate baslangic, LocalDate bitis) {
        LocalDate bugun = LocalDate.now();
        LocalDate bas = baslangic != null ? baslangic : bugun.withDayOfMonth(1);
        LocalDate bit = bitis != null ? bitis : bugun.withDayOfMonth(bugun.lengthOfMonth());
        if (bas.isAfter(bit)) {
            LocalDate gecici = bas;
            bas = bit;
            bit = gecici;
        }
        return uretimEmriRepository.takvimAralikta(sirketId, bas, bit).stream()
                .map(this::emriDTO)
                .toList();
    }

    // ---------- Yardımcılar ----------
    private UretimEmri emirGetir(Long id, Long sirketId) {
        UretimEmri e = uretimEmriRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Üretim Emri", id));
        sirketKontrol(e.getSirketId(), sirketId);
        return e;
    }

    private void sirketKontrol(Long kayitSirketId, Long sirketId) {
        if (sirketId != null && kayitSirketId != null && !sirketId.equals(kayitSirketId)) {
            throw new BusinessException("Bu kayda erişim yetkiniz yok");
        }
    }

    /**
     * K1: Stok referansının (mamul/hammadde) aktif şirkete ait olduğunu doğrular.
     * Kontrol, stok yüklenirken yapılır ve kayıt bulunamazsa da 404 döner
     * (yabancı bir ID'nin varlığı sızdırılmaz).
     */
    private void stokTenantDogrula(Long stokId, Long sirketId, String etiket) {
        if (stokId == null) return;
        Stok s = stokRepository.findById(stokId)
                .orElseThrow(() -> new ResourceNotFoundException(etiket, stokId));
        stokTenantDogrula(s, sirketId, etiket);
    }

    private void stokTenantDogrula(Stok stok, Long sirketId, String etiket) {
        // tenantChecker HTTP bağlamında fail-closed çalışır; sirketId eşitliği
        // ise servise JWT'den gelen değerle her koşulda uygulanır.
        tenantChecker.check(stok.getSirketId(), etiket);
        if (sirketId != null && stok.getSirketId() != null && !sirketId.equals(stok.getSirketId())) {
            throw new ResourceNotFoundException(etiket + " bu şirkete ait değil");
        }
    }

    /** K1: Emre atanan depo (varsa) aktif şirkete ait olmalıdır. */
    private Long depoDogrula(Long depoId, Long sirketId) {
        if (depoId == null) return null;
        // coz(), deponun aynı şirkete ait olduğunu doğrular (bkz. DepoStokService).
        depoStokService.coz(depoId, sirketId);
        return depoId;
    }

    private void logYaz(Long emriId, String onceki, String yeni, Long kullaniciId, String aciklama) {
        uretimEmriLogRepository.save(UretimEmriLog.builder()
                .uretimEmriId(emriId)
                .oncekiDurum(onceki)
                .yeniDurum(yeni)
                .kullaniciId(kullaniciId)
                .aciklama(aciklama)
                .build());
    }

    private ReceteDTO receteDTO(Recete r) {
        List<ReceteKalemDTO> kalemler = receteKalemRepository.findByReceteId(r.getId()).stream()
                .map(k -> ReceteKalemDTO.builder()
                        .id(k.getId()).receteId(k.getReceteId())
                        .hammaddeId(k.getHammaddeId())
                        .hammaddeAd(stokAd(k.getHammaddeId()))
                        .miktar(k.getMiktar())
                        .birim(k.getBirim())
                        .fireOrani(k.getFireOrani())
                        .build())
                .collect(Collectors.toList());
        return ReceteDTO.builder()
                .id(r.getId()).sirketId(r.getSirketId()).ad(r.getAd())
                .urunId(r.getUrunId()).urunAd(stokAd(r.getUrunId()))
                .aciklama(r.getAciklama())
                .aktif(r.getAktif()).revizyon(r.getRevizyon())
                .fireOrani(r.getFireOrani())
                .bazMiktar(r.getBazMiktar() != null ? r.getBazMiktar() : BigDecimal.ONE)
                .bazBirim(r.getBazBirim())
                .notlar(r.getNotlar())
                .kalemler(kalemler)
                .build();
    }

    private UretimEmriDTO emriDTO(UretimEmri e) {
        boolean gecikti = e.getPlanlananBitis() != null
                && e.getPlanlananBitis().isBefore(LocalDate.now())
                && !UretimEmri.Durum.TAMAMLANDI.name().equals(e.getDurum())
                && !UretimEmri.Durum.IPTAL.name().equals(e.getDurum());
        long gecikmeGun = gecikti
                ? java.time.temporal.ChronoUnit.DAYS.between(e.getPlanlananBitis(), LocalDate.now())
                : 0;
        BigDecimal fireOrani = null;
        BigDecimal uretilen = e.getUretilenMiktar();
        BigDecimal fire = e.getFireMiktar();
        if (uretilen != null && fire != null) {
            BigDecimal toplam = uretilen.add(fire);
            if (toplam.compareTo(BigDecimal.ZERO) > 0) {
                fireOrani = fire.multiply(new BigDecimal("100")).divide(toplam, 2, java.math.RoundingMode.HALF_UP);
            }
        }
        BigDecimal birimMaliyet = null;
        if (e.getToplamMaliyet() != null && uretilen != null && uretilen.compareTo(BigDecimal.ZERO) > 0) {
            birimMaliyet = e.getToplamMaliyet().divide(uretilen, 2, java.math.RoundingMode.HALF_UP);
        }
        BigDecimal sureSaat = null;
        if (e.getBaslamaTarihi() != null && e.getTamamlanmaTarihi() != null) {
            long dakika = Duration.between(e.getBaslamaTarihi(), e.getTamamlanmaTarihi()).toMinutes();
            sureSaat = BigDecimal.valueOf(dakika / 60.0).setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return UretimEmriDTO.builder()
                .id(e.getId()).sirketId(e.getSirketId()).siparisId(e.getSiparisId())
                .urunId(e.getUrunId()).urunAd(stokAd(e.getUrunId())).miktar(e.getMiktar()).durum(e.getDurum())
                .aciklama(e.getAciklama()).olusturmaTarihi(e.getOlusturmaTarihi())
                .tamamlanmaTarihi(e.getTamamlanmaTarihi())
                .planlananBaslangic(e.getPlanlananBaslangic()).planlananBitis(e.getPlanlananBitis())
                .baslamaTarihi(e.getBaslamaTarihi()).oncelik(e.getOncelik())
                .uretilenMiktar(e.getUretilenMiktar()).fireMiktar(e.getFireMiktar())
                .sorumluPersonelId(e.getSorumluPersonelId()).depoId(e.getDepoId())
                .hatId(e.getHatId()).hatAd(hatAd(e.getHatId()))
                .hammaddeMaliyeti(e.getHammaddeMaliyeti()).iscilikMaliyeti(e.getIscilikMaliyeti())
                .toplamMaliyet(e.getToplamMaliyet()).notlar(e.getNotlar())
                .gecikti(gecikti)
                .fireOrani(fireOrani)
                .birimMaliyet(birimMaliyet)
                .sureSaat(sureSaat)
                .gecikmeGun(gecikmeGun)
                .build();
    }

    private static BigDecimal sifir(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static BigDecimal olcek(BigDecimal v) {
        return sifir(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal fireOrani(BigDecimal fire, BigDecimal uretilen) {
        BigDecimal toplam = sifir(uretilen).add(sifir(fire));
        return toplam.compareTo(BigDecimal.ZERO) > 0
                ? sifir(fire).multiply(YUZ).divide(toplam, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }

    private static BigDecimal birimMaliyet(BigDecimal maliyet, BigDecimal uretilen) {
        return sifir(uretilen).compareTo(BigDecimal.ZERO) > 0
                ? sifir(maliyet).divide(uretilen, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }

    private String stokAd(Long stokId) {
        if (stokId == null) return null;
        return stokRepository.findById(stokId).map(Stok::getAd).orElse(null);
    }

    private String hatAd(Long hatId) {
        if (hatId == null) return null;
        return uretimHatRepository.findById(hatId).map(UretimHat::getAd).orElse(null);
    }

    /** Hattın şirkete ait ve aktif olduğunu doğrular; null ise atama kaldırılır. */
    private Long hatDogrula(Long hatId, Long sirketId) {
        if (hatId == null) return null;
        UretimHat hat = uretimHatRepository.findByIdAndSirketId(hatId, sirketId)
                .orElseThrow(() -> new BusinessException("Üretim hattı bulunamadı"));
        if (Boolean.FALSE.equals(hat.getAktif())) {
            throw new BusinessException("Pasif hatta emir atanamaz");
        }
        return hat.getId();
    }
}
