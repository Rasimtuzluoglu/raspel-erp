package com.raspel.erp.service.finans;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.CacheYardimci;
import com.raspel.erp.dto.finans.HareketDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.finans.HareketRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DashboardYayinService;

/**
 * Hareket Service
 * Hareket işlemlerinin business logic'ini yönetir.
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class HareketService {

    /** Sayfalamasız cari hareket listesi için üst sınır (Faz 1.5). */
    private static final int MAX_CARI_HAREKET = 1000;

    private final HareketRepository hareketRepository;
    private final CariHesapRepository cariHesapRepository;
    private final CariHesapService cariHesapService;
    private final BildirimService bildirimService;
    private final DashboardYayinService dashboardYayinService;
        private final FaturaRepository faturaRepository;
    private final com.raspel.erp.service.sistem.AuditLogService auditLogService;
    private final TenantChecker tenantChecker;
    private final CacheYardimci cacheYardimci;
    private final com.raspel.erp.service.sistem.DonemService donemService;
    private final com.raspel.erp.repository.finans.KasaHareketRepository kasaHareketRepository;
    private final com.raspel.erp.repository.finans.KasaRepository kasaRepository;
    private final com.raspel.erp.repository.finans.BankaHareketiRepository bankaHareketiRepository;
    private final com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    private final DovizKurYardimcisi dovizKurYardimcisi;

    /**
     * Faz 9C-1: Avans mahsubu gibi iç akışların fatura ödeme uygulamasını
     * mevcut kilit/validasyon/kalan-ödenen/ödeme durumu mantığıyla çağırması
     * için public sarmalayıcı.
     */
    public void faturaOdemeUygulaDis(Long faturaId, BigDecimal delta, String aciklama) {
        faturaOdemeUygula(faturaId, delta, aciklama);
    }

    /**
     * Faturanın ödenen tutarını ve ödeme durumunu günceller.
     * delta: TAHSILAT/ODEME hareketi için pozitif, silme/güncelleme tersi için negatif.
     */
    private void faturaOdemeUygula(Long faturaId, BigDecimal delta, String aciklama) {
        if (faturaId == null || delta == null || delta.compareTo(BigDecimal.ZERO) == 0) return;
        // REDTEAM (yarış koşulu): Kilitli okuma. Kilit olmadan iki paralel tahsilat
        // isteği aynı odenenTutar'ı görüp ikisi de kendi toplamını yazıyordu
        // (kanıt: 600 TL'lik faturaya 2x500 TL -> odenen_tutar=1000).
        Fatura fatura = faturaRepository.findByIdForUpdate(faturaId)
                .orElseThrow(() -> new BusinessException("Bağlı fatura bulunamadı: " + faturaId));
        tenantChecker.check(fatura.getSirketId(), "Fatura");
        BigDecimal yeniOdenen = (fatura.getOdenenTutar() != null ? fatura.getOdenenTutar() : BigDecimal.ZERO).add(delta);
        if (yeniOdenen.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Fatura ödenen tutarı negatif olamaz. Ödenen: "
                    + fatura.getOdenenTutar() + ", İşlem: " + delta + " (" + aciklama + ")");
        }
        BigDecimal toplam = fatura.getGenelToplam() != null ? fatura.getGenelToplam() : BigDecimal.ZERO;
        BigDecimal kalan = toplam.subtract(yeniOdenen);
        if (kalan.compareTo(BigDecimal.ZERO) < 0) {
            // Fazla ödeme sessizce yutulmasın: kalan 0'a kırpılıyor ama
            // avans/fazla ödeme kaydı mutlaka görünür olsun (muhasebe izlenebilirliği).
            log.warn("Fazla ödeme tespit edildi. faturaId={} genelToplam={} odenen={} fazla={} islem={}",
                    faturaId, toplam, yeniOdenen, kalan.negate(), aciklama);
        }
        fatura.setOdenenTutar(yeniOdenen);
        fatura.setKalanTutar(kalan.max(BigDecimal.ZERO));
        fatura.setOdemeDurumu(kalan.compareTo(BigDecimal.ZERO) <= 0 ? "ODENDI"
                : yeniOdenen.compareTo(BigDecimal.ZERO) > 0 ? "KISMI_ODENDI" : "ODENMEDI");
        faturaRepository.save(fatura);
        cacheYardimci.commitSonrasiTemizle("faturalar", "dashboard");
    }
    
    /**
     * Belirli bir cari hesaba ait hareketleri getir
     */
    @Transactional(readOnly = true)
    public List<HareketDTO> cariHesapHareketleriGetir(Long cariHesapId) {
        log.debug("Cari hesap hareketleri getiriliyor - ID: {}", cariHesapId);
        
        // Cari hesabın var olduğunu ve geçerli firmaya ait olduğunu kontrol et
        CariHesap cari = cariHesapRepository.findById(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", cariHesapId));
        tenantChecker.check(cari.getSirketId(), "Cari Hesap");
        // Faz 1.5: sayfalama verilmediğinde de üst sınır uygulanır (bellek koruması).
        return hareketRepository.findByCariHesapId(cariHesapId,
                        PageRequest.of(0, MAX_CARI_HAREKET))
                .getContent()
                .stream()
                .map(this::entityDTOyeCevir)
                .collect(Collectors.toList());
    }

    /** Opt-in sunucu taraflı sayfalama (page/size verildiğinde çağrılır). */
    @Transactional(readOnly = true)
    public Page<HareketDTO> cariHesapHareketleriGetir(Long cariHesapId, Pageable pageable) {
        CariHesap cari = cariHesapRepository.findById(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", cariHesapId));
        tenantChecker.check(cari.getSirketId(), "Cari Hesap");
        return hareketRepository.findByCariHesapId(cariHesapId, pageable).map(this::entityDTOyeCevir);
    }
    
    /**
     * Son n hareketi getir (tenant filtreli).
     */
    @Transactional(readOnly = true)
    public List<HareketDTO> sonHareketleriGetir(int limit, Long sirketId) {
        Pageable pageable = PageRequest.of(0, limit);
        return hareketRepository.findBySirketIdOrderByHareketTarihiDescOlusturmaTarihiDesc(sirketId, pageable)
                .stream()
                .map(this::entityDTOyeCevir)
                .collect(Collectors.toList());
    }
    
    /**
     * Yeni hareket oluştur ve cari hesabın bakiyesini güncelle
     */
    // REDTEAM (yarış koşulu): Bu metot @Transactional DEĞİLDİ; bu yüzden
    // faturaOdemeUygula içindeki PESSIMISTIC_WRITE kilidi her repository
    // çağrısının transaction'ı kapanınca BIRAKILIYORDU — yani kilit koruma
    // sağlamıyordu. Oku-değiştir-yaz döngüsü (odenenTutar) tek transaction
    // içine alınınca eşzamanlı tahsilatlar seri hale gelir.
    /**
     * Toplu cari hareket olusturur (import). Parca bazinda cagrilir; tek
     * transaction icinde yazar, hata olursa parca geri alinir.
     */
    @Transactional
    public int topluOlustur(List<HareketDTO> dtolar, Long sirketId) {
        if (dtolar == null || dtolar.isEmpty()) return 0;
        int sayi = 0;
        for (HareketDTO dto : dtolar) {
            hareketOlustur(dto, sirketId);
            sayi++;
        }
        return sayi;
    }

    @Transactional
    public HareketDTO hareketOlustur(HareketDTO dto, Long sirketId) {
        log.info("Yeni hareket oluşturuluyor - Cari ID: {}, Tür: {}, Tutar: {}, sirketId: {}", 
                dto.getCariHesapId(), dto.getTur(), dto.getTutar(), sirketId);
        
        // Cari hesabın var olduğunu ve geçerli firmaya ait olduğunu kontrol et
        CariHesap cariHesap = cariHesapRepository.findById(dto.getCariHesapId())
                .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", dto.getCariHesapId()));
        tenantChecker.check(cariHesap.getSirketId(), "Cari Hesap");
        // Kilitli döneme hareket yazılamaz.
        donemService.kilitKontrol(cariHesap.getSirketId(),
                dto.getHareketTarihi() != null ? dto.getHareketTarihi() : LocalDate.now(), "hareket oluşturma");

        // Bağlı fatura varsa önceden doğrula (fatura şirketi ile eşleşmeli)
        if (dto.getFaturaId() != null) {
            // REDTEAM (yarış koşulu): doğrulama da kilitli okumadan yapılır; aksi
            // halde doğrulama ile ödeme uygulaması farklı satır sürümlerini
            // görebilir (kontrol edilen değil, uygulanan tutar eski olur).
            Fatura fatura = faturaRepository.findByIdForUpdate(dto.getFaturaId())
                    .orElseThrow(() -> new BusinessException("Bağlı fatura bulunamadı: " + dto.getFaturaId()));
            tenantChecker.check(fatura.getSirketId(), "Fatura");
            if (fatura.getCariHesap() != null && !fatura.getCariHesap().getId().equals(dto.getCariHesapId())) {
                throw new BusinessException("Fatura bu cari hesaba ait değil");
            }
        }
        
        // Hareket türünü valide et
        Hareket.HareketTuru hareketTuru;
        try {
            hareketTuru = Hareket.HareketTuru.valueOf(dto.getTur().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz hareket türü: " + dto.getTur());
        }
        
        // Bakiye güncelleme tutarını hesapla.
        // Bakiye gösterimi: pozitif = alacak, negatif = borç (kullanıcıya eksi olarak görünür).
        // Satış faturası kesilince cari borçlanır (bakiye azalır/negatif), tahsilat alınınca bakiye artar (borç kapanır).
        // BORC (borçlandırma) da satış gibi cariyi borçlandırır (bakiye negatife çekilir);
        // ALACAK (alacaklandırma) cariyi alacaklandırır (bakiye pozitife çekilir).
        boolean nakitHareketi = Hareket.nakitHareketi(hareketTuru);
        // Borç/alacaklandırma bir tahsilat/ödeme değildir: ödeme yöntemi ve fatura bağı yoktur.
        boolean borclandirma = !nakitHareketi;
        BigDecimal bakiyeGuncellemeTutari = Hareket.bakiyeArtirir(hareketTuru)
                ? dto.getTutar()
                : dto.getTutar().negate();

        // Ödeme yöntemi geçerli değilse reddet (borçlandırmada ödeme yöntemi/taksit yoktur)
        String odemeYontemi = borclandirma ? null : odemeYontemiDogrula(dto.getOdemeYontemi());
        if (hareketTuru == Hareket.HareketTuru.ODEME
                && dto.getKasaId() != null && dto.getBankaId() != null) {
            throw new BusinessException("Aynı ödeme hem kasadan hem bankadan yapılamaz; tek hesap seçin");
        }
        // Taksit için kurum ve tutar zorunlu
        if ("TAKSIT".equals(odemeYontemi)
                && (dto.getTaksitKurum() == null || dto.getTaksitKurum().isBlank()
                || dto.getTaksitTutar() == null || dto.getTaksitTutar().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new BusinessException("Taksit seçildiğinde taksit kurumu ve çekilen tutar girilmelidir");
        }

        // Borçlandırma bir tahsilat/ödeme değildir; faturaya bağlanmaz.
        Long bagliFaturaId = borclandirma ? null : dto.getFaturaId();

        // Hareket oluştur
        Hareket hareket = Hareket.builder()
                .cariHesap(cariHesap)
                .tur(hareketTuru)
                .tutar(dto.getTutar())
                .hareketTarihi(dto.getHareketTarihi() != null ? dto.getHareketTarihi() : LocalDate.now())
                .aciklama(dto.getAciklama())
                .odemeSekli(dto.getOdemeSekli())
                .odemeYontemi(odemeYontemi)
                .taksitKurum(dto.getTaksitKurum())
                .taksitTutar(dto.getTaksitTutar())
                .posTerminaliId(dto.getPosTerminaliId())
                .posAd(dto.getPosAd())
                .komisyonTutar(dto.getKomisyonTutar())
                .valorTarihi(dto.getValorTarihi())
                .faturaId(bagliFaturaId)
                .tahsilatIslemId(dto.getTahsilatIslemId())
                .sirketId(sirketId)
                .build();
        
        Hareket kaydedilenHareket = hareketRepository.save(hareket);
        
        // Cari hesabın bakiyesini güncelle
        cariHesapService.bakiyeGuncelle(dto.getCariHesapId(), bakiyeGuncellemeTutari);

        // Faturaya işle (varsa): ödenen tutar artar
        if (bagliFaturaId != null) {
            faturaOdemeUygula(bagliFaturaId, dto.getTutar(), "Hareket #" + kaydedilenHareket.getId());
        }

        // Tedarikçi ödemesi kasa/banka hesabından yapıldıysa çıkışı aynı işlemde yaz.
        if (hareketTuru == Hareket.HareketTuru.ODEME) {
            odemeHesabiKaydet(kaydedilenHareket, dto.getKasaId(), dto.getBankaId());
        }
        
        if (sirketId != null && !borclandirma) {
            Long bildirimSirketId = sirketId;
            String turAdi = hareketTuru == Hareket.HareketTuru.TAHSILAT ? "TAKSILAT" : "ODEME";
            String baslik = (hareketTuru == Hareket.HareketTuru.TAHSILAT ? "Tahsilat: " : "Ödeme: ") + dto.getTutar() + " ₺";
            String aciklama = cariHesap.getAd() + (dto.getAciklama() != null ? " - " + dto.getAciklama() : "");
            com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(bildirimSirketId, turAdi, baslik, aciklama));
        }
        
        log.info("Hareket başarıyla oluşturuldu - ID: {}", kaydedilenHareket.getId());
        dashboardYayinService.yayinla(sirketId, "HAREKET",
                hareketTuru + " hareketi: " + dto.getTutar() + " ₺");
        
        return entityDTOyeCevir(kaydedilenHareket);
    }
    
    @Transactional(readOnly = true)
    public Page<HareketDTO> tumHareketleriGetir(Long sirketId, Pageable pageable) {
        log.debug("Tüm hareketler getiriliyor, sirketId: {}", sirketId);
        return hareketRepository.findBySirketIdOrderByHareketTarihiDesc(sirketId, pageable)
                .map(this::entityDTOyeCevir);
    }

    /**
     * Tarih aralığına göre hareketleri filtrele (tenant filtreli)
     */
    @Transactional(readOnly = true)
    public Page<HareketDTO> hareketleriFiltrele(Long cariHesapId, LocalDate baslangic, LocalDate bitis, Pageable pageable, Long sirketId) {
        log.debug("Hareketler filtreleniyor - Cari: {}, Tarih: {} - {}, sirketId: {}", cariHesapId, baslangic, bitis, sirketId);

        if (baslangic == null) baslangic = LocalDate.of(2000, 1, 1);
        if (bitis == null) bitis = LocalDate.now().plusDays(1);

        Page<Hareket> sonuc;
        if (cariHesapId != null) {
            CariHesap cari = cariHesapRepository.findById(cariHesapId)
                    .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", cariHesapId));
            tenantChecker.check(cari.getSirketId(), "Cari Hesap");
            sonuc = hareketRepository.findBySirketIdAndCariHesapIdAndHareketTarihiBetween(sirketId, cariHesapId, baslangic, bitis, pageable);
        } else {
            sonuc = hareketRepository.findBySirketIdAndHareketTarihiBetween(sirketId, baslangic, bitis, pageable);
        }

        return sonuc.map(this::entityDTOyeCevir);
    }

    /**
     * Hareket güncelle
     */
    @Transactional
    public HareketDTO hareketGuncelle(Long id, HareketDTO dto) {
        log.info("Hareket güncelleniyor - ID: {}", id);

        Hareket hareket = hareketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hareket", id));
        tenantChecker.check(hareket.getSirketId(), "Hareket");
        otomatikHareketKorumasi(hareket);
        bankaMutabakatBaglantisiKontrolEt(hareket.getId());

        CariHesap cariHesap = cariHesapRepository.findById(dto.getCariHesapId())
                .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", dto.getCariHesapId()));
        tenantChecker.check(cariHesap.getSirketId(), "Cari Hesap");
        // Eski ve yeni tarih kilitli döneme denk gelmemeli.
        donemService.kilitKontrol(hareket.getSirketId(), hareket.getHareketTarihi(), "hareket güncelleme");
        if (dto.getHareketTarihi() != null) {
            donemService.kilitKontrol(cariHesap.getSirketId(), dto.getHareketTarihi(), "hareket güncelleme");
        }

        if (dto.getFaturaId() != null) {
            Fatura yeniFatura = faturaRepository.findById(dto.getFaturaId())
                    .orElseThrow(() -> new BusinessException("Bağlı fatura bulunamadı: " + dto.getFaturaId()));
            tenantChecker.check(yeniFatura.getSirketId(), "Fatura");
        }

        Hareket.HareketTuru yeniTur;
        try {
            yeniTur = Hareket.HareketTuru.valueOf(dto.getTur().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Geçersiz hareket türü: " + dto.getTur());
        }

        // Eski cari, hareket.setCariHesap ile ezilmeden önce saklanmalı; aksi halde
        // cari değiştirildiğinde eski carinin bakiyesi düzeltilmez (delta 0 olur).
        Long eskiCariId = hareket.getCariHesap() != null ? hareket.getCariHesap().getId() : null;

        BigDecimal eskiBakiyeEtkisi = Hareket.bakiyeArtirir(hareket.getTur())
                ? hareket.getTutar() : hareket.getTutar().negate();

        BigDecimal yeniBakiyeEtkisi = Hareket.bakiyeArtirir(yeniTur)
                ? dto.getTutar() : dto.getTutar().negate();

        // Eski bağlı fatura etkisini geri al, yeni faturaya uygula
        Long eskiFaturaId = hareket.getFaturaId();
        if (eskiFaturaId != null) {
            faturaOdemeUygula(eskiFaturaId, hareket.getTutar().negate(), "Hareket #" + hareket.getId() + " güncellendi");
        }
        // Eski kasa/banka çıkışını geri al; yeni değerler aşağıda yeniden yazılır.
        kasaBankaTersKaydet(hareket);
        if (dto.getFaturaId() != null && !dto.getFaturaId().equals(eskiFaturaId)) {
            faturaOdemeUygula(dto.getFaturaId(), dto.getTutar(), "Hareket #" + hareket.getId() + " güncellendi");
        } else if (dto.getFaturaId() != null) {
            faturaOdemeUygula(dto.getFaturaId(), dto.getTutar(), "Hareket #" + hareket.getId() + " güncellendi");
        }

        hareket.setCariHesap(cariHesap);
        hareket.setTur(yeniTur);
        hareket.setTutar(dto.getTutar());
        hareket.setHareketTarihi(dto.getHareketTarihi() != null ? dto.getHareketTarihi() : LocalDate.now());
        hareket.setAciklama(dto.getAciklama());
        if (dto.getOdemeSekli() != null) hareket.setOdemeSekli(dto.getOdemeSekli());
        if (dto.getOdemeYontemi() != null) hareket.setOdemeYontemi(odemeYontemiDogrula(dto.getOdemeYontemi()));
        if (dto.getTaksitKurum() != null) hareket.setTaksitKurum(dto.getTaksitKurum());
        if (dto.getTaksitTutar() != null) hareket.setTaksitTutar(dto.getTaksitTutar());
        hareket.setFaturaId(dto.getFaturaId());

        Hareket guncellenen = hareketRepository.save(hareket);

        // Yeni tür ödeme ise ve hesap seçildiyse çıkışı yeniden yaz.
        if (yeniTur == Hareket.HareketTuru.ODEME) {
            odemeHesabiKaydet(guncellenen, dto.getKasaId(), dto.getBankaId());
        }

        Long yeniCariId = hareket.getCariHesap() != null ? hareket.getCariHesap().getId() : null;
        if (eskiCariId != null && !eskiCariId.equals(yeniCariId)) {
            // Cari taşındı: eski cariden eski etkiyi geri al, yeni cariye yeni etkiyi uygula.
            cariHesapService.bakiyeGuncelle(eskiCariId, eskiBakiyeEtkisi.negate());
            if (yeniCariId != null) {
                cariHesapService.bakiyeGuncelle(yeniCariId, yeniBakiyeEtkisi);
            }
        } else if (yeniCariId != null) {
            cariHesapService.bakiyeGuncelle(yeniCariId, yeniBakiyeEtkisi.subtract(eskiBakiyeEtkisi));
        }

        log.info("Hareket başarıyla güncellendi - ID: {}", id);
        return entityDTOyeCevir(guncellenen);
    }

    /**
     * Hareket sil (ve bakiyeyi ters işlemle güncelle)
     */
    @Transactional
    public void hareketSil(Long id) {
        log.info("Hareket siliniliyor - ID: {}", id);
        
        Hareket hareket = hareketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hareket", id));
        tenantChecker.check(hareket.getSirketId(), "Hareket");
        otomatikHareketKorumasi(hareket);
        donemService.kilitKontrol(hareket.getSirketId(), hareket.getHareketTarihi(), "hareket silme");
        
        // Bakiye güncellemeyi ters işlemle yap (tahsilat silinirse bakiye azalır, ödeme silinirse artar)
        BigDecimal bakiyeGuncellemeTutari = hareket.bakiyeEtkisi().negate();
        
        cariHesapService.bakiyeGuncelle(hareket.getCariHesap().getId(), bakiyeGuncellemeTutari);

        // Bağlı fatura varsa ödenen tutarı geri al
        if (hareket.getFaturaId() != null) {
            faturaOdemeUygula(hareket.getFaturaId(), hareket.getTutar().negate(), "Hareket #" + hareket.getId() + " silindi");
        }

        // Tahsilata bağlı kasa/banka hareketi varsa ters kaydet; aksi halde cari düzelirken
        // kasa/banka bakiyesi şişer (mutabakat bozulur).
        int tersKasaBanka = kasaBankaTersKaydet(hareket);
        
        auditLogService.finansalSilmeLog("Hareket", id,
                "Hareket silindi: " + hareket.getTur() + " " + hareket.getTutar() + " TL - Cari: "
                        + hareket.getCariHesap().getAd() + " (bakiye terslendi)"
                        + (hareket.getFaturaId() != null ? " - Fatura: " + hareket.getFaturaId() : "")
                        + (tersKasaBanka > 0 ? " - Bağlı kasa/banka hareketi ters kaydedildi (" + tersKasaBanka + ")" : ""));
        
        hareketRepository.deleteById(id);
        dashboardYayinService.yayinla(hareket.getSirketId(), "HAREKET",
                "Hareket silindi: " + hareket.getTur() + " " + hareket.getTutar() + " ₺");
        log.info("Hareket başarıyla silindi - ID: {}", id);
    }

    /**
     * Faz 2.6: Hareketi soft-iptal eder. Sert silmenin aksine kayıt denetim için
     * saklanır (iptal=true); bakiye/fatura/kasa-banka etkileri sert silmedeki gibi
     * geri alınır. İptal kayıtlar @SQLRestriction ile sorgularda görünmez.
     */
    @Transactional
    public HareketDTO hareketIptal(Long id) {
        Hareket hareket = hareketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hareket", id));
        tenantChecker.check(hareket.getSirketId(), "Hareket");
        otomatikHareketKorumasi(hareket);
        donemService.kilitKontrol(hareket.getSirketId(), hareket.getHareketTarihi(), "hareket iptal");
        if (Boolean.TRUE.equals(hareket.getIptal())) {
            throw new BusinessException("Bu hareket zaten iptal edilmiş");
        }

        // Bakiye ters işlemi (tahsilat iptalinde bakiye azalır, ödeme/borç iptalinde artar).
        BigDecimal bakiyeGuncellemeTutari = hareket.bakiyeEtkisi().negate();
        cariHesapService.bakiyeGuncelle(hareket.getCariHesap().getId(), bakiyeGuncellemeTutari);

        if (hareket.getFaturaId() != null) {
            faturaOdemeUygula(hareket.getFaturaId(), hareket.getTutar().negate(),
                    "Hareket #" + hareket.getId() + " iptal edildi");
        }
        int tersKasaBanka = kasaBankaTersKaydet(hareket);

        hareket.setIptal(true);
        hareket.setIptalTarihi(java.time.LocalDateTime.now());
        Hareket kaydedilen = hareketRepository.save(hareket);

        auditLogService.finansalSilmeLog("Hareket", id,
                "Hareket iptal edildi: " + hareket.getTur() + " " + hareket.getTutar() + " TL - Cari: "
                        + hareket.getCariHesap().getAd() + " (bakiye terslendi)"
                        + (hareket.getFaturaId() != null ? " - Fatura: " + hareket.getFaturaId() : "")
                        + (tersKasaBanka > 0 ? " - Bağlı kasa/banka hareketi ters kaydedildi (" + tersKasaBanka + ")" : ""));
        log.info("Hareket iptal edildi - ID: {}", id);
        dashboardYayinService.yayinla(kaydedilen.getSirketId(), "HAREKET",
                "Hareket iptal edildi: " + kaydedilen.getTur() + " " + kaydedilen.getTutar() + " ₺");
        return entityDTOyeCevir(kaydedilen);
    }

    /**
     * Ödeme hareketi için kasa/banka çıkışını yazar. Aynı anda yalnızca bir hesap
     * seçilebilir; seçilmezse yalnızca cari deftere işlenir (legacy davranış).
     */
    private void odemeHesabiKaydet(Hareket hareket, Long kasaId, Long bankaId) {
        if (kasaId != null && bankaId != null) {
            throw new BusinessException("Aynı ödeme hem kasadan hem bankadan yapılamaz; tek hesap seçin");
        }
        if (kasaId == null && bankaId == null) return;
        BigDecimal tutar = hareket.getTutar() != null ? hareket.getTutar() : BigDecimal.ZERO;
        if (tutar.signum() <= 0) return;
        Long faturaId = hareket.getFaturaId();
        String cariAd = hareket.getCariHesap() != null ? hareket.getCariHesap().getAd() : null;
        String aciklama = "Ödeme: " + (cariAd != null ? cariAd : "Cari");
        if (kasaId != null) {
            var kasa = kasaRepository.findByIdForUpdate(kasaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Kasa", kasaId));
            tenantChecker.check(kasa.getSirketId(), "Kasa");
            dovizKurYardimcisi.tryHesapZorunlu(kasa, "cari ödeme");
            kasa.setBakiye((kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO).subtract(tutar));
            kasaRepository.save(kasa);
            kasaHareketRepository.save(com.raspel.erp.entity.finans.KasaHareket.builder()
                    .kasa(kasa).tur("GIDER").tutar(tutar)
                    .hareketTarihi(hareket.getHareketTarihi())
                    .aciklama(aciklama)
                    .faturaId(faturaId)
                    .kaynakTip("ODEME").kaynakId(hareket.getId())
                    .build());
        } else {
            var banka = bankaRepository.findByIdForUpdate(bankaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Banka", bankaId));
            tenantChecker.check(banka.getSirketId(), "Banka");
            dovizKurYardimcisi.tryHesapZorunlu(banka, "cari ödeme");
            banka.setBakiye((banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO).subtract(tutar));
            bankaRepository.save(banka);
            bankaHareketiRepository.save(com.raspel.erp.entity.finans.BankaHareketi.builder()
                    .bankaId(banka.getId())
                    .tarih(hareket.getHareketTarihi())
                    .aciklama(aciklama)
                    .borc(tutar).alacak(BigDecimal.ZERO)
                    .bakiye(banka.getBakiye())
                    .kaynakFaturaId(faturaId)
                    .kaynakTip("ODEME").kaynakId(hareket.getId())
                    .sirketId(hareket.getSirketId())
                    .build());
        }
    }

    /**
     * Faz 9B: Banka mutabakatından deftere işlenmiş cari hareketlerin tutarı/türü
     * Hareketler ekranından güncellenirse banka tarafı ile cari defter arasındaki
     * bağ kopar. Bu yüzden güncelleme engellenir; düzeltme mutabakat işlemini
     * geri alıp yeniden işlemekle yapılır (iptal/silme desteklenir ve banka
     * satırını ekstre haline geri döndürür).
     */
    private void bankaMutabakatBaglantisiKontrolEt(Long hareketId) {
        if (hareketId == null) return;
        boolean bagli = !bankaHareketiRepository
                .findByKaynakTipAndKaynakId("CARI_TAHSILAT", hareketId).isEmpty()
                || !bankaHareketiRepository
                .findByKaynakTipAndKaynakId("CARI_ODEME", hareketId).isEmpty();
        if (bagli) {
            throw new BusinessException("Bu hareket banka mutabakatından oluşturulmuştur; "
                    + "düzeltme için mutabakat işlemini geri alıp yeniden işleyin.");
        }
    }

    /**
     * Cari harekete bağlı kasa/banka hareketlerini siler ve bakiyeleri düzeltir.
     * Bağlantı: kaynakTip='TAHSILAT' (tahsilat) veya 'ODEME' (tedarikçi ödemesi),
     * kaynakId=&lt;cari hareket id&gt;. Yön hareketin GELIR/GIDER (kasa) ve
     * borç/alacak (banka) alanlarından okunur.
     */
    private int kasaBankaTersKaydet(Hareket hareket) {
        int sayi = 0;
        try {
            for (String kaynak : java.util.List.of("TAHSILAT", "ODEME")) {
                for (var kh : kasaHareketRepository.findByKaynakTipAndKaynakId(kaynak, hareket.getId())) {
                    var kasa = kh.getKasa();
                    if (kasa != null) {
                        BigDecimal tutar = kh.getTutar() != null ? kh.getTutar() : BigDecimal.ZERO;
                        BigDecimal mevcut = kasa.getBakiye() != null ? kasa.getBakiye() : BigDecimal.ZERO;
                        // GELIR geri alınırken düşülür, GIDER geri alınırken eklenir.
                        kasa.setBakiye("GELIR".equals(kh.getTur()) ? mevcut.subtract(tutar) : mevcut.add(tutar));
                        kasaRepository.save(kasa);
                    }
                    kasaHareketRepository.delete(kh);
                    sayi++;
                }
                for (var bh : bankaHareketiRepository.findByKaynakTipAndKaynakId(kaynak, hareket.getId())) {
                    var banka = bh.getBankaId() != null ? bankaRepository.findById(bh.getBankaId()).orElse(null) : null;
                    if (banka != null) {
                        BigDecimal borc = bh.getBorc() != null ? bh.getBorc() : BigDecimal.ZERO;
                        BigDecimal alacak = bh.getAlacak() != null ? bh.getAlacak() : BigDecimal.ZERO;
                        BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
                        // Alacak (giriş) geri alınırken düşülür; borç (çıkış) eklenir.
                        banka.setBakiye(alacak.signum() > 0 ? mevcut.subtract(alacak) : mevcut.add(borc));
                        bankaRepository.save(banka);
                    }
                    bankaHareketiRepository.delete(bh);
                    sayi++;
                }
            }
            // Faz 9B: banka mutabakatından deftere işlenmiş cari hareket satırları.
            // Satır silinmez; banka bakiyesi düzeltilir ve ekstre hali geri yüklenir.
            for (String kaynak : java.util.List.of("CARI_TAHSILAT", "CARI_ODEME")) {
                for (var bh : bankaHareketiRepository.findByKaynakTipAndKaynakId(kaynak, hareket.getId())) {
                    var banka = bh.getBankaId() != null
                            ? bankaRepository.findByIdForUpdate(bh.getBankaId()).orElse(null) : null;
                    if (banka != null) {
                        BigDecimal borc = bh.getBorc() != null ? bh.getBorc() : BigDecimal.ZERO;
                        BigDecimal alacak = bh.getAlacak() != null ? bh.getAlacak() : BigDecimal.ZERO;
                        BigDecimal mevcut = banka.getBakiye() != null ? banka.getBakiye() : BigDecimal.ZERO;
                        banka.setBakiye(mevcut.subtract(alacak).add(borc));
                        bankaRepository.save(banka);
                    }
                    bh.setKaynak("EKSTRE");
                    bh.setKaynakTip("EKSTRE_IMPORT");
                    bh.setKaynakId(null);
                    bh.setEslesenFaturaId(null);
                    bh.setEslestirildi(false);
                    bh.setBakiye(null);
                    bankaHareketiRepository.save(bh);
                    sayi++;
                }
            }
        } catch (Exception e) {
            log.warn("Bağlı kasa/banka hareketi ters kaydedilemedi (hareket id: {}): {}", hareket.getId(), e.getMessage());
        }
        return sayi;
    }
    
    /**
     * Kaynak belgeden (fatura/iade) otomatik cari defter satırı yazar.
     *
     * <p>İdempotenttir: aynı {@code kaynakTip + kaynakId + tur} için ikinci kez
     * kayıt üretilmez (belge yeniden kesilse bile - eski satırlar iptal edilmiş
     * olduğu için {@code @SQLRestriction} onları gizler, yeni satır üretilir).
     * İşaret kuralı {@link Hareket#bakiyeEtkisi()} ile tek noktadan uygulanır;
     * çağıran taraf bakiyeyi bu etkiyle güncellemelidir (defter = bakiye).
     *
     * @return yazılan satır; tutar sıfır/negatifse veya satır zaten varsa {@code null}
     */
    @Transactional
    public Hareket kaynakHareketiYaz(Long cariHesapId, Hareket.HareketTuru tur, BigDecimal tutar,
                                     LocalDate tarih, String aciklama,
                                     String kaynakTip, Long kaynakId, Long sirketId) {
        if (cariHesapId == null || tur == null || tutar == null || tutar.signum() <= 0
                || kaynakTip == null || kaynakId == null) {
            return null;
        }
        if (hareketRepository.existsByKaynakTipAndKaynakIdAndTur(kaynakTip, kaynakId, tur)) {
            log.debug("Kaynak defter satırı zaten var - kaynak: {} #{}, tür: {}", kaynakTip, kaynakId, tur);
            return null;
        }
        CariHesap cariHesap = cariHesapRepository.findById(cariHesapId)
                .orElseThrow(() -> new ResourceNotFoundException("Cari Hesap", cariHesapId));
        tenantChecker.check(cariHesap.getSirketId(), "Cari Hesap");

        Hareket hareket = Hareket.builder()
                .cariHesap(cariHesap)
                .tur(tur)
                .tutar(tutar.setScale(2, java.math.RoundingMode.HALF_UP))
                .hareketTarihi(tarih != null ? tarih : LocalDate.now())
                .aciklama(aciklama)
                .kaynakTip(kaynakTip)
                .kaynakId(kaynakId)
                .sirketId(sirketId != null ? sirketId : cariHesap.getSirketId())
                .build();
        Hareket kaydedilen = hareketRepository.save(hareket);
        cacheYardimci.commitSonrasiTemizle("cariHesaplar", "dashboard");
        log.info("Kaynak defter satırı yazıldı - kaynak: {} #{}, tür: {}, tutar: {}",
                kaynakTip, kaynakId, tur, hareket.getTutar());
        return kaydedilen != null ? kaydedilen : hareket;
    }

    /**
     * Kaynak belgeye bağlı otomatik cari defter satırlarını soft-iptal eder
     * (belge iptali/geri alma). Kayıtlar denetim izi için saklanır; bakiye etkisi
     * geri alınmalıdır.
     *
     * @return iptal edilen satırların İŞARETLİ bakiye etkisi toplamı
     *         (çağıran bu toplamın tersini bakiyeye uygulamalıdır); satır yoksa 0
     */
    @Transactional
    public BigDecimal kaynakHareketleriniIptalEt(String kaynakTip, Long kaynakId) {
        if (kaynakTip == null || kaynakId == null) return BigDecimal.ZERO;
        BigDecimal toplamEtki = BigDecimal.ZERO;
        for (Hareket hareket : hareketRepository.findByKaynakTipAndKaynakId(kaynakTip, kaynakId)) {
            toplamEtki = toplamEtki.add(hareket.bakiyeEtkisi());
            hareket.setIptal(true);
            hareket.setIptalTarihi(java.time.LocalDateTime.now());
            hareketRepository.save(hareket);
        }
        cacheYardimci.commitSonrasiTemizle("cariHesaplar", "dashboard");
        return toplamEtki;
    }

    /**
     * Otomatik (kaynak belgeden üretilmiş) defter satırları elle değiştirilemez:
     * aksi halde defter ile cari bakiye mutabakatı bozulur. Düzeltme yolu kaynak
     * belgeyi (fatura/iade) iptal etmektir; ters kayıt otomatik üretilir.
     */
    private void otomatikHareketKorumasi(Hareket hareket) {
        if (hareket.getKaynakTip() == null) return;
        throw new BusinessException("Bu hareket " + hareket.getKaynakTip()
                + " #" + hareket.getKaynakId() + " kaynağından otomatik oluşturulmuştur ve elle "
                + "değiştirilemez/silinemez. Düzeltme için kaynak belgeyi (fatura/iade) iptal edin.");
    }

    /**
     * Entity'yi DTO'ya çevir
     */
    public HareketDTO entityDTOyeCevir(Hareket hareket) {
        return HareketDTO.builder()
                .id(hareket.getId())
                .cariHesapId(hareket.getCariHesap().getId())
                .cariHesapAd(hareket.getCariHesap().getAd())
                .tur(hareket.getTur().name())
                .tutar(hareket.getTutar())
                .hareketTarihi(hareket.getHareketTarihi())
                .aciklama(hareket.getAciklama())
                .odemeSekli(hareket.getOdemeSekli())
                .odemeYontemi(hareket.getOdemeYontemi())
                .taksitKurum(hareket.getTaksitKurum())
                .taksitTutar(hareket.getTaksitTutar())
                .posTerminaliId(hareket.getPosTerminaliId())
                .posAd(hareket.getPosAd())
                .komisyonTutar(hareket.getKomisyonTutar())
                .valorTarihi(hareket.getValorTarihi())
                .faturaId(hareket.getFaturaId())
                .kaynakTip(hareket.getKaynakTip())
                .kaynakId(hareket.getKaynakId())
                .tahsilatIslemId(hareket.getTahsilatIslemId())
                .acilis(hareket.getAcilis())
                .olusturmaTarihi(hareket.getOlusturmaTarihi())
                .build();
    }

    /**
     * Faz 2.8: Açılış fişi/devir kaydı oluşturur. İşaret kuralı gösterimle aynıdır:
     * {@code tutar > 0} ise biz cariye borçluyuz (TAHSILAT hareketi, bakiye pozitif);
     * {@code tutar < 0} ise cari bize borçludur (BORC hareketi, bakiye negatif).
     */
    @Transactional
    public HareketDTO acilisKaydet(Long cariHesapId, BigDecimal tutar, LocalDate tarih,
                                   String aciklama, Long sirketId) {
        if (tutar == null || tutar.signum() == 0) {
            throw new BusinessException("Açılış/devir tutarı sıfır olamaz");
        }
        String tur = tutar.signum() > 0 ? "TAHSILAT" : "BORC";
        HareketDTO dto = HareketDTO.builder()
                .cariHesapId(cariHesapId)
                .tur(tur)
                .tutar(tutar.abs())
                .hareketTarihi(tarih != null ? tarih : LocalDate.now())
                .aciklama(aciklama != null && !aciklama.isBlank() ? aciklama : "Açılış fişi (devir)")
                .build();
        HareketDTO kaydedilen = hareketOlustur(dto, sirketId);
        hareketRepository.findById(kaydedilen.getId()).ifPresent(h -> {
            h.setAcilis(true);
            hareketRepository.save(h);
        });
        kaydedilen.setAcilis(true);
        return kaydedilen;
    }

    /** Ödeme yöntemini doğrular; geçersizse null döner. */
    private String odemeYontemiDogrula(String odemeYontemi) {
        if (odemeYontemi == null || odemeYontemi.isBlank()) return null;
        String yontem = odemeYontemi.toUpperCase();
        return java.util.Set.of("NAKIT", "KART", "TAKSIT", "HAVALE").contains(yontem) ? yontem : null;
    }
}