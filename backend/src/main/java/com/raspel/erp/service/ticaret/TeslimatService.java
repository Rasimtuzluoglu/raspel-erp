package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.SurucuDTO;
import com.raspel.erp.dto.ticaret.TeslimatDTO;
import com.raspel.erp.dto.ticaret.TeslimatDurumLogDTO;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.entity.ticaret.TeslimatDurumLog;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ticaret.TeslimatDurumLogRepository;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import com.raspel.erp.service.sistem.BildirimService;
import com.raspel.erp.service.sistem.DosyaDepolamaService;
import com.raspel.erp.service.sistem.PdfRaporService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeslimatService {

    private final TeslimatRepository teslimatRepository;
    private final KullaniciRepository kullaniciRepository;
    private final FaturaRepository faturaRepository;
    private final DosyaDepolamaService dosyaDepolama;
    private final BildirimService bildirimService;
    private final TeslimatDurumLogRepository durumLogRepository;
    private final com.raspel.erp.repository.ik.PersonelRepository personelRepository;
    private final SiparisRepository siparisRepository;
    private final PdfRaporService pdfRaporService;
    private final com.raspel.erp.repository.finans.CariHesapRepository cariHesapRepository;

    private static final List<String> BEKLEYEN_DURUMLAR = List.of("BEKLEMEDE", "YOLDA");
    private static final String FOTO_KLASOR = "teslimat-fotolari";
    private static final String IMZA_KLASOR = "teslimat-imzalari";

    /**
     * Teslimatlar ekranı KPI özeti: durum bazlı sayılar + geciken teslimat.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.ticaret.TeslimatOzetDTO ozet(Long sirketId) {
        if (sirketId == null) {
            return com.raspel.erp.dto.ticaret.TeslimatOzetDTO.builder().build();
        }
        return com.raspel.erp.dto.ticaret.TeslimatOzetDTO.builder()
                .toplam(teslimatRepository.countBySirketId(sirketId))
                .bekleyen(teslimatRepository.countBySirketIdAndDurum(sirketId, "BEKLEMEDE"))
                .yolda(teslimatRepository.countBySirketIdAndDurum(sirketId, "YOLDA"))
                .teslimEdildi(teslimatRepository.countBySirketIdAndDurum(sirketId, "TESLIM_EDILDI"))
                .iptal(teslimatRepository.countBySirketIdAndDurum(sirketId, "IPTAL"))
                .geciken(teslimatRepository.countGeciken(sirketId, java.time.LocalDate.now()))
                .build();
    }


    @Transactional(readOnly = true)
    public List<SurucuDTO> suruculer(Long sirketId, Long kullaniciId) {
        if (sirketId == null) return List.of();
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        return personelRepository.findBySirketIdAndRolAndAktifTrue(sirketId, "SOFOR").stream()
                .filter(p -> kendiPersonelId == null || kendiPersonelId.equals(p.getId()))
                .map(p -> SurucuDTO.builder()
                        .id(p.getId())
                        .ad(surucuAdi(p))
                        .rol(p.getRol())
                        .bekleyenTeslimatSayisi(teslimatRepository
                                .countBySirketIdAndDriverIdAndDurumIn(sirketId, p.getId(), BEKLEYEN_DURUMLAR))
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TeslimatDTO> teslimatlar(Long sirketId, Long driverId, Long kullaniciId) {
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        Long hedefDriverId = kendiPersonelId != null ? kendiPersonelId : driverId;
        if (hedefDriverId == null) {
            throw new BusinessException("Şoför belirtilmedi");
        }
        String driverAd = personelRepository.findById(hedefDriverId)
                .map(this::surucuAdi)
                .orElse(null);
        return teslimatRepository.findBySirketIdAndDriverIdOrderByOlusturmaTarihiDesc(sirketId, hedefDriverId)
                .stream()
                .map(t -> toDTO(t, driverAd))
                .collect(Collectors.toList());
    }

    /**
     * Sevk kontrol kulesi: tum teslimatlar (opsiyonel sofor/arama filtresi).
     * DRIVER yalnizca kendi kayitlarini gorur; ofis tum filoyu gorur.
     */
    @Transactional(readOnly = true)
    public List<TeslimatDTO> board(Long sirketId, Long driverId, String q, Long kullaniciId) {
        if (sirketId == null) return List.of();
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        Long hedefDriverId = kendiPersonelId != null ? kendiPersonelId : driverId;
        String arama = q == null ? "" : q.trim().toLowerCase();
        List<Teslimat> liste = teslimatRepository.findBySirketId(sirketId).stream()
                .filter(t -> hedefDriverId == null || hedefDriverId.equals(t.getDriverId()))
                .filter(t -> arama.isEmpty()
                        || icerir(t.getMusteriAdi(), arama)
                        || icerir(t.getFaturaNumarasi(), arama)
                        || icerir(t.getTeslimatAdresi(), arama))
                .sorted(java.util.Comparator
                        .comparing(Teslimat::getBeklenenTeslimTarihi,
                                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))
                        .thenComparing(Teslimat::getOlusturmaTarihi,
                                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .toList();
        java.util.Set<Long> driverIdleri = liste.stream()
                .map(Teslimat::getDriverId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Map<Long, String> driverAdlari = surucuAdlari(driverIdleri);
        return liste.stream()
                .map(t -> toDTO(t, driverAdlari.get(t.getDriverId())))
                .collect(Collectors.toList());
    }

    private boolean icerir(String deger, String arama) {
        return deger != null && deger.toLowerCase().contains(arama);
    }

    /** Sofor atanabilir faturalar: teslimati olmayan satis faturalari (hafif DTO). */
    @Transactional(readOnly = true)
    public List<com.raspel.erp.dto.ticaret.AtanabilirFaturaDTO> atanabilirFaturalar(Long sirketId, String q, int limit) {
        if (sirketId == null) return List.of();
        String like = com.raspel.erp.util.AramaTemizleyici.like(q);
        int boyut = Math.max(1, Math.min(limit, 100));
        return faturaRepository
                .atanabilirFaturalar(sirketId, like, org.springframework.data.domain.PageRequest.of(0, boyut))
                .stream()
                .map(f -> com.raspel.erp.dto.ticaret.AtanabilirFaturaDTO.builder()
                        .id(f.getId())
                        .faturaNumarasi(f.getFaturaNumarasi())
                        .tarih(f.getTarih())
                        .cariHesapId(f.getCariHesap() != null ? f.getCariHesap().getId() : null)
                        .cariHesapAd(f.getCariHesap() != null ? f.getCariHesap().getAd() : null)
                        .cariAdres(f.getCariHesap() != null ? f.getCariHesap().getAdres() : null)
                        .genelToplam(f.getGenelToplam())
                        .teslimEden(f.getTeslimEden())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public TeslimatDTO olustur(TeslimatDTO dto, Long sirketId) {
        if (dto.getFaturaId() == null) {
            throw new BusinessException("Fatura (saleId) belirtilmedi");
        }
        if (dto.getDriverId() == null) {
            throw new BusinessException("Şoför seçilmedi");
        }
        Fatura fatura = faturaRepository.findById(dto.getFaturaId())
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", dto.getFaturaId()));
        if (sirketId == null || !sirketId.equals(fatura.getSirketId())) {
            throw new BusinessException("Bu faturaya erişim yetkiniz yok");
        }
        com.raspel.erp.entity.ik.Personel surucu = surucuDogrula(dto.getDriverId(), sirketId);
        if (!teslimatRepository.findBySirketIdAndFaturaId(sirketId, fatura.getId()).isEmpty()) {
            throw new BusinessException("Bu fiş için zaten teslimat kaydı var");
        }
        if (dto.getTeslimatAdresi() == null || dto.getTeslimatAdresi().isBlank()) {
            throw new BusinessException("Teslimat adresi zorunludur");
        }

        String musteriAdi = dto.getMusteriAdi();
        if ((musteriAdi == null || musteriAdi.isBlank()) && fatura.getCariHesap() != null) {
            musteriAdi = fatura.getCariHesap().getAd();
        }

        Teslimat t = Teslimat.builder()
                .sirketId(sirketId)
                .faturaId(fatura.getId())
                .siparisId(dto.getSiparisId())
                .faturaNumarasi(fatura.getFaturaNumarasi())
                .driverId(surucu.getId())
                .teslimatAdresi(dto.getTeslimatAdresi().trim())
                .beklenenTeslimTarihi(dto.getBeklenenTeslimTarihi())
                .teslimatFoto(dto.getTeslimatFoto())
                .musteriAdi(musteriAdi)
                .durum(dto.getDurum() != null && gecerliDurum(dto.getDurum()) ? dto.getDurum() : Teslimat.Durum.BEKLEMEDE.name())
                .notlar(dto.getNotlar())
                .build();
        try {
            // saveAndFlush: unique kisit ihlali (eszamanli ikinci istek) burada
            // yakalanip kullaniciya anlasilir mesajla doner.
            t = teslimatRepository.saveAndFlush(t);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new BusinessException("Bu fiş için zaten teslimat kaydı var");
        }
        String surucuAd = surucuAdi(surucu);
        if (fatura.getTeslimEden() == null || fatura.getTeslimEden().isBlank()) {
            fatura.setTeslimEden(surucuAd);
            faturaRepository.save(fatura);
        }

        if (sirketId != null) {
            Long bildirimSirketId = sirketId;
            String adres = (musteriAdi != null ? musteriAdi + " - " : "")
                    + (t.getTeslimatAdresi() != null ? t.getTeslimatAdresi() : "");
            com.raspel.erp.support.AfterCommitExecutor.calistir(() -> bildirimService.bildirimGonder(bildirimSirketId, "TESLIMAT",
                    "Yeni teslimat atandı: " + surucuAd, adres));
        }

        return toDTO(t, surucuAd);
    }

    /** İrsaliye sevkinde otomatik teslimat oluşturur (idempotent). */
    @Transactional
    public TeslimatDTO irsaliyedenOlustur(com.raspel.erp.entity.muhasebe.Irsaliye i) {
        var mevcut = teslimatRepository.findByIrsaliyeId(i.getId());
        if (mevcut.isPresent()) {
            Teslimat t = mevcut.get();
            // Sevk geri alındıktan/iptalden sonra tekrar sevk edilirse aynı kayıt
            // yeniden kullanılır (irsaliye_id unique); yeni teslimat oluşturulmaz.
            if (Teslimat.Durum.IPTAL.name().equals(t.getDurum())) {
                t.setDurum("YOLDA");
                t.setTeslimTarihi(null);
                t.setTeslimAlanAd(null);
                t.setGecikmeBildirildi(false);
                t.setBeklenenTeslimTarihi(LocalDate.now());
                if (i.getSoforId() != null) t.setDriverId(i.getSoforId());
                if (i.getTeslimatAdresi() != null) t.setTeslimatAdresi(i.getTeslimatAdresi());
                if (i.getSiparisId() != null) t.setSiparisId(i.getSiparisId());
                t = teslimatRepository.save(t);
            }
            return teslimatDTOBasit(t);
        }
        if (i.getSoforId() == null) {
            throw new BusinessException("Sevk için şoför seçilmelidir");
        }
        surucuDogrula(i.getSoforId(), i.getSirketId());
        String adres = i.getTeslimatAdresi();
        if (adres == null || adres.isBlank()) {
            adres = i.getCariHesapId() != null
                    ? cariHesapRepository.findById(i.getCariHesapId())
                        .map(c -> c.getAdres()).orElse(null)
                    : null;
        }
        if (adres == null || adres.isBlank()) {
            throw new BusinessException("Teslimat adresi zorunludur");
        }
        String musteriAdi = i.getCariHesapId() != null
                ? cariHesapRepository.findById(i.getCariHesapId()).map(c -> c.getAd()).orElse(null)
                : null;
        String faturaNo = null;
        if (i.getFaturaId() != null) {
            faturaNo = faturaRepository.findById(i.getFaturaId())
                    .map(Fatura::getFaturaNumarasi).orElse(null);
        }
        Teslimat t = Teslimat.builder()
                .sirketId(i.getSirketId())
                .irsaliyeId(i.getId())
                .faturaId(i.getFaturaId())
                .faturaNumarasi(faturaNo)
                .siparisId(i.getSiparisId())
                .driverId(i.getSoforId())
                .teslimatAdresi(adres.trim())
                .beklenenTeslimTarihi(LocalDate.now())
                .musteriAdi(musteriAdi)
                .durum("YOLDA")
                .build();
        try {
            t = teslimatRepository.saveAndFlush(t);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new BusinessException("Bu irsaliye için zaten teslimat kaydı var");
        }
        return teslimatDTOBasit(t);
    }

    @Transactional
    public void irsaliyeTeslimEdildi(Long teslimatId, String teslimAlan, LocalDateTime tarih) {
        if (teslimatId == null) return;
        Teslimat t = teslimatRepository.findById(teslimatId).orElse(null);
        if (t == null) return;
        t.setDurum("TESLIM_EDILDI");
        t.setTeslimTarihi(tarih != null ? tarih : LocalDateTime.now());
        if (teslimAlan != null && !teslimAlan.isBlank()) t.setTeslimAlanAd(teslimAlan);
        teslimatRepository.save(t);
    }

    @Transactional
    public void irsaliyeIptal(Long teslimatId) {
        if (teslimatId == null) return;
        Teslimat t = teslimatRepository.findById(teslimatId).orElse(null);
        if (t == null) return;
        t.setDurum("IPTAL");
        teslimatRepository.save(t);
    }

    /** Fatura oluşunca teslimat kaydına fatura bağlar. */
    @Transactional
    public void faturaBaglaByIrsaliye(Long irsaliyeId, Long faturaId, String faturaNumarasi) {
        teslimatRepository.findByIrsaliyeId(irsaliyeId).ifPresent(t -> {
            t.setFaturaId(faturaId);
            t.setFaturaNumarasi(faturaNumarasi);
            teslimatRepository.save(t);
        });
    }

    private TeslimatDTO teslimatDTOBasit(Teslimat t) {
        String driverAd = t.getDriverId() != null
                ? personelRepository.findById(t.getDriverId()).map(this::surucuAdi).orElse(null)
                : null;
        return toDTO(t, driverAd);
    }

    /**
     * Sipariş bazlı teslimatı oluşturur veya günceller (şoför ataması Teslimatlar'a da yansır).
     */    @Transactional
    public TeslimatDTO siparisTeslimatiUpsert(Long siparisId, Long driverId, Long sirketId, String musteriAdi, String teslimatAdresi) {
        List<Teslimat> mevcut = teslimatRepository.findBySirketIdAndSiparisId(sirketId, siparisId);
        Teslimat t;
        if (!mevcut.isEmpty()) {
            t = mevcut.get(0);
            t.setDriverId(driverId);
            if (teslimatAdresi != null && !teslimatAdresi.isBlank()) t.setTeslimatAdresi(teslimatAdresi);
            if (musteriAdi != null && !musteriAdi.isBlank()) t.setMusteriAdi(musteriAdi);
            t = teslimatRepository.save(t);
        } else {
            t = Teslimat.builder()
                    .sirketId(sirketId)
                    .siparisId(siparisId)
                    .driverId(driverId)
                    .teslimatAdresi(teslimatAdresi)
                    .musteriAdi(musteriAdi)
                    .durum(Teslimat.Durum.BEKLEMEDE.name())
                    .build();
            t = teslimatRepository.save(t);
        }
        String driverAd = driverId != null
                ? personelRepository.findById(driverId).map(this::surucuAdi).orElse(null)
                : null;
        return toDTO(t, driverAd);
    }

    /**
     * Sipariş faturaya dönüşünce sipariş bazlı teslimatı faturaya bağlar
     * (böylece daha önce atanmış şoför Teslimatlar'a fatura numarasıyla yansır).
     */
    @Transactional
    public void siparisFaturaBagla(Long siparisId, Long faturaId, String faturaNumarasi, Long sirketId) {
        List<Teslimat> mevcut = teslimatRepository.findBySirketIdAndSiparisId(sirketId, siparisId);
        if (mevcut.isEmpty()) return;
        Teslimat t = mevcut.get(0);
        t.setFaturaId(faturaId);
        if (faturaNumarasi != null && !faturaNumarasi.isBlank()) {
            t.setFaturaNumarasi(faturaNumarasi);
        }
        teslimatRepository.save(t);
    }

    /**
     * Sipariş teslim edildi olarak işaretlenince, o siparişe bağlı teslimatı da
     * TESLIM_EDILDI yapar (idempotent). Durum logu da yazılır.
     */
    @Transactional
    public void siparisTeslimEdildi(Long siparisId, Long sirketId) {
        List<Teslimat> mevcut = teslimatRepository.findBySirketIdAndSiparisId(sirketId, siparisId);
        if (mevcut.isEmpty()) return;
        Teslimat t = mevcut.get(0);
        if (Teslimat.Durum.TESLIM_EDILDI.name().equals(t.getDurum())) return;
        String oncekiDurum = t.getDurum();
        t.setDurum(Teslimat.Durum.TESLIM_EDILDI.name());
        t.setTeslimTarihi(LocalDateTime.now());
        teslimatRepository.save(t);
        durumLogRepository.save(TeslimatDurumLog.builder()
                .teslimatId(t.getId())
                .oncekiDurum(oncekiDurum)
                .yeniDurum(Teslimat.Durum.TESLIM_EDILDI.name())
                .kullaniciId(null)
                .build());
    }

    @Transactional
    public TeslimatDTO fotoYukle(Long id, MultipartFile file, Long sirketId, Long kullaniciId) {
        Teslimat t = teslimatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teslimat", id));
        if (sirketId == null || !sirketId.equals(t.getSirketId())) {
            throw new BusinessException("Bu teslimata erişim yetkiniz yok");
        }
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        if (kendiPersonelId != null && !kendiPersonelId.equals(t.getDriverId())) {
            throw new BusinessException("Yalnızca kendi teslimatlarınıza fotoğraf yükleyebilirsiniz");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Fotoğraf dosyası boş");
        }
        try {
            String filename = dosyaDepolama.kaydetResimDogrulamali(FOTO_KLASOR, file);
            t.setTeslimatFoto("/api/uploads/teslimat-fotolari/" + filename);
        } catch (IOException e) {
            throw new BusinessException("Fotoğraf yüklenemedi");
        }
        t = teslimatRepository.save(t);
        return toDTO(t, null);
    }

    @Transactional
    public TeslimatDTO durumGuncelle(Long id, String durum, Long sirketId, Long kullaniciId) {
        return durumGuncelle(id, durum, null, sirketId, kullaniciId);
    }

    @Transactional
    public TeslimatDTO durumGuncelle(Long id, String durum, String sebep, Long sirketId, Long kullaniciId) {
        if (durum == null || !gecerliDurum(durum)) {
            throw new BusinessException("Geçersiz teslimat durumu");
        }
        // İmzasız teslim engeli: TESLIM_EDILDI yalnızca imzalı teslim akışı
        // (/teslim) ile yapılır; durum ucu bu geçişe izin vermez.
        if (Teslimat.Durum.TESLIM_EDILDI.name().equals(durum)) {
            throw new BusinessException("Teslim edildi durumu yalnızca imzalı teslim akışıyla yapılabilir.");
        }
        // Başarısız teslimat (iptal) sebebi zorunlu: iade/dönüş kararı bu bilgiye dayanır.
        if ("IPTAL".equals(durum) && (sebep == null || sebep.isBlank())) {
            throw new BusinessException("Teslimat iptali için sebep girilmelidir.");
        }
        Teslimat t = teslimatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teslimat", id));
        if (sirketId == null || !sirketId.equals(t.getSirketId())) {
            throw new BusinessException("Bu teslimata erişim yetkiniz yok");
        }
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        if (kendiPersonelId != null && !kendiPersonelId.equals(t.getDriverId())) {
            throw new BusinessException("Yalnızca kendi teslimatlarınızı güncelleyebilirsiniz");
        }
        String oncekiDurum = t.getDurum();
        t.setDurum(durum);
        if ("IPTAL".equals(durum) && sebep != null && !sebep.isBlank()) {
            t.setNotlar((t.getNotlar() != null && !t.getNotlar().isBlank() ? t.getNotlar() + " | " : "")
                    + "İptal sebebi: " + sebep.trim());
        }
        if (Teslimat.Durum.TESLIM_EDILDI.name().equals(durum)) {
            t.setTeslimTarihi(LocalDateTime.now());
        } else {
            t.setTeslimTarihi(null);
        }
        t = teslimatRepository.save(t);
        durumLogRepository.save(TeslimatDurumLog.builder()
                .teslimatId(t.getId())
                .oncekiDurum(oncekiDurum)
                .yeniDurum(durum)
                .kullaniciId(kullaniciId)
                .build());
        return toDTO(t, null);
    }

    @Transactional(readOnly = true)
    public List<TeslimatDurumLogDTO> gecmis(Long id, Long sirketId, Long kullaniciId) {
        Teslimat t = teslimatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teslimat", id));
        if (sirketId == null || !sirketId.equals(t.getSirketId())) {
            throw new BusinessException("Bu teslimata erişim yetkiniz yok");
        }
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        if (kendiPersonelId != null && !kendiPersonelId.equals(t.getDriverId())) {
            throw new BusinessException("Yalnızca kendi teslimatlarınızın geçmişini görebilirsiniz");
        }
        return durumLogRepository.findByTeslimatIdOrderByOlusturmaTarihiDesc(id).stream()
                .map(l -> TeslimatDurumLogDTO.builder()
                        .id(l.getId()).teslimatId(l.getTeslimatId())
                        .oncekiDurum(l.getOncekiDurum()).yeniDurum(l.getYeniDurum())
                        .kullaniciId(l.getKullaniciId()).olusturmaTarihi(l.getOlusturmaTarihi())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Teslimat> gecikmisTeslimatlar() {
        return teslimatRepository.findByDurumInAndBeklenenTeslimTarihiBeforeAndGecikmeBildirildiFalse(
                List.of("BEKLEMEDE", "YOLDA"), LocalDate.now());
    }

    @Transactional
    public void gecikmeBildirildiIsaretle(Long id) {
        teslimatRepository.findById(id).ifPresent(t -> {
            t.setGecikmeBildirildi(true);
            teslimatRepository.save(t);
        });
    }

    /** Dijital teslim isteği gövdesi. */
    public record TeslimIstegi(String teslimAlanAd, String teslimNotu, String teslimKonum) {}

    @Transactional(readOnly = true)
    public TeslimatDTO getir(Long id, Long sirketId, Long kullaniciId) {
        Teslimat t = teslimatDogrula(id, sirketId, kullaniciId);
        String driverAd = t.getDriverId() != null
                ? personelRepository.findById(t.getDriverId()).map(this::surucuAdi).orElse(null)
                : null;
        return toDTO(t, driverAd);
    }

    /**
     * Dijital teslimat: teslim alan adı + dijital imza zorunludur. İmza PNG olarak
     * saklanır, durum TESLIM_EDILDI yapılır ve bağlı fatura teslim bilgileri güncellenir.
     */
    @Transactional
    public TeslimatDTO teslimEt(Long id, TeslimIstegi istek, MultipartFile imza, Long sirketId, Long kullaniciId) {
        Teslimat t = teslimatDogrula(id, sirketId, kullaniciId);
        if (istek == null || istek.teslimAlanAd() == null || istek.teslimAlanAd().isBlank()) {
            throw new BusinessException("Teslim alan kişinin ad-soyadı zorunludur");
        }
        if (imza == null || imza.isEmpty()) {
            throw new BusinessException("Dijital imza zorunludur");
        }
        String oncekiDurum = t.getDurum();
        try {
            String filename = dosyaDepolama.kaydetResimDogrulamali(IMZA_KLASOR, imza);
            t.setTeslimImzaUrl("/api/uploads/teslimat-imzalari/" + filename);
        } catch (IOException e) {
            throw new BusinessException("İmza kaydedilemedi");
        }
        t.setTeslimAlanAd(istek.teslimAlanAd().trim());
        if (istek.teslimNotu() != null) t.setTeslimNotu(istek.teslimNotu());
        if (istek.teslimKonum() != null) t.setTeslimKonum(istek.teslimKonum());
        if (t.getTeslimEdenAd() == null || t.getTeslimEdenAd().isBlank()) {
            t.setTeslimEdenAd(kullaniciRepository.findById(kullaniciId)
                    .map(k -> k.getDisplayName() != null ? k.getDisplayName() : k.getUsername())
                    .orElse(null));
        }
        t.setDurum(Teslimat.Durum.TESLIM_EDILDI.name());
        t.setTeslimTarihi(LocalDateTime.now());
        t = teslimatRepository.save(t);
        durumLogRepository.save(TeslimatDurumLog.builder()
                .teslimatId(t.getId())
                .oncekiDurum(oncekiDurum)
                .yeniDurum(Teslimat.Durum.TESLIM_EDILDI.name())
                .kullaniciId(kullaniciId)
                .build());
        faturaTeslimSenkron(t);
        return toDTO(t, t.getTeslimEdenAd());
    }

    /**
     * Sipariş bazlı dijital teslimat (saha portalı). Siparişin teslimat kaydını
     * bulur/oluşturur, imzayı işler ve sipariş durumunu TESLIM_EDILDI yapar.
     */
    @Transactional
    public TeslimatDTO teslimEtSiparis(Long siparisId, TeslimIstegi istek, MultipartFile imza, Long sirketId, Long kullaniciId) {
        Siparis s = siparisRepository.findById(siparisId)
                .orElseThrow(() -> new ResourceNotFoundException("Sipariş", siparisId));
        if (sirketId == null || !sirketId.equals(s.getSirketId())) {
            throw new BusinessException("Bu siparişe erişim yetkiniz yok");
        }
        Long driverId = s.getDriverId() != null ? s.getDriverId() : kullaniciIcinPersonelId(kullaniciId);
        TeslimatDTO teslimat = siparisTeslimatiUpsert(siparisId, driverId, s.getSirketId(), null, null);
        TeslimatDTO sonuc = teslimEt(teslimat.getId(), istek, imza, sirketId, kullaniciId);
        s.setDurum("TESLIM_EDILDI");
        siparisRepository.save(s);
        return sonuc;
    }

    /** Bağlı faturanın teslim alan/durum/not bilgilerini teslimattan senkronlar. */
    private void faturaTeslimSenkron(Teslimat t) {
        if (t.getFaturaId() == null) return;
        faturaRepository.findById(t.getFaturaId()).ifPresent(f -> {
            f.setTeslimDurumu(Teslimat.Durum.TESLIM_EDILDI.name());
            if (t.getTeslimEdenAd() != null) f.setTeslimEden(t.getTeslimEdenAd());
            if (t.getTeslimNotu() != null) f.setTeslimNotu(t.getTeslimNotu());
            faturaRepository.save(f);
        });
    }

    @Transactional(readOnly = true)
    public byte[] teslimatFisiPdf(Long id, Long sirketId, Long kullaniciId) {
        teslimatDogrula(id, sirketId, kullaniciId);
        return pdfRaporService.teslimatFisiRaporu(id);
    }

    /** Fişi istek diline göre üretir (Accept-Language). */
    public byte[] teslimatFisiPdf(Long id, Long sirketId, Long kullaniciId, String dil) {
        teslimatDogrula(id, sirketId, kullaniciId);
        return pdfRaporService.teslimatFisiRaporu(id, com.raspel.erp.service.sistem.PdfMetin.of(dil));
    }

    private Teslimat teslimatDogrula(Long id, Long sirketId, Long kullaniciId) {
        Teslimat t = teslimatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teslimat", id));
        if (sirketId == null || !sirketId.equals(t.getSirketId())) {
            throw new BusinessException("Bu teslimata erişim yetkiniz yok");
        }
        Long kendiPersonelId = kullaniciIcinPersonelId(kullaniciId);
        if (kendiPersonelId != null && !kendiPersonelId.equals(t.getDriverId())) {
            throw new BusinessException("Yalnızca kendi teslimatlarınıza erişebilirsiniz");
        }
        return t;
    }

    private boolean gecerliDurum(String durum) {
        for (Teslimat.Durum d : Teslimat.Durum.values()) {
            if (d.name().equals(durum)) return true;
        }
        return false;
    }

    /**
     * Kullanici hesabina bagli aktif SOFOR personelinin id'si. Sadece giris yapan
     * sofor kullanicisinin kendi kayitlarini gormesi icin kullanilir; sofor listesi
     * ve atamalar kullanici hesabindan bagimsizdir.
     */
    @Transactional(readOnly = true)
    public Long kullaniciIcinPersonelId(Long kullaniciId) {
        if (kullaniciId == null) return null;
        return personelRepository.findByKullaniciId(kullaniciId)
                .filter(p -> Boolean.TRUE.equals(p.getAktif())
                        && "SOFOR".equalsIgnoreCase(p.getRol() == null ? "" : p.getRol()))
                .map(com.raspel.erp.entity.ik.Personel::getId)
                .orElse(null);
    }

    /**
     * Sofor atamalari icin gecerli personel: ayni sirkette, aktif ve rol=SOFOR.
     */
    @Transactional(readOnly = true)
    public com.raspel.erp.entity.ik.Personel surucuDogrula(Long personelId, Long sirketId) {
        if (personelId == null) {
            throw new BusinessException("Şoför seçilmedi");
        }
        com.raspel.erp.entity.ik.Personel p = personelRepository.findById(personelId)
                .orElseThrow(() -> new BusinessException("Seçilen şoför bulunamadı"));
        if (!Boolean.TRUE.equals(p.getAktif())
                || !"SOFOR".equalsIgnoreCase(p.getRol() == null ? "" : p.getRol())
                || (sirketId != null && !sirketId.equals(p.getSirketId()))) {
            throw new BusinessException("Seçilen personel aktif bir şoför değil");
        }
        return p;
    }

    public boolean gecerliSurucu(com.raspel.erp.entity.ik.Personel p) {
        return p != null && Boolean.TRUE.equals(p.getAktif())
                && "SOFOR".equalsIgnoreCase(p.getRol() == null ? "" : p.getRol());
    }

    public String surucuAdi(com.raspel.erp.entity.ik.Personel p) {
        if (p == null) return null;
        String ad = p.getAd() == null ? "" : p.getAd().trim();
        String soyad = p.getSoyad() == null ? "" : p.getSoyad().trim();
        String tam = (ad + " " + soyad).trim();
        return tam.isEmpty() ? null : tam;
    }

    private java.util.Map<Long, String> surucuAdlari(java.util.Set<Long> personelIdleri) {
        if (personelIdleri == null || personelIdleri.isEmpty()) return java.util.Map.of();
        java.util.Map<Long, String> sonuc = new java.util.HashMap<>();
        for (com.raspel.erp.entity.ik.Personel p : personelRepository.findAllById(personelIdleri)) {
            String ad = surucuAdi(p);
            if (ad != null) sonuc.put(p.getId(), ad);
        }
        return sonuc;
    }

    /** Teslim edilecek faturanın carisinden iletişim numarası (yoksa null). */
    private String musteriTelefonu(Teslimat t) {
        if (t.getFaturaId() == null) return null;
        try {
            return faturaRepository.findById(t.getFaturaId())
                    .map(Fatura::getCariHesap)
                    .map(com.raspel.erp.entity.finans.CariHesap::getTelefon)
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private TeslimatDTO toDTO(Teslimat t, String driverAd) {
        boolean gecikti = t.getBeklenenTeslimTarihi() != null
                && t.getBeklenenTeslimTarihi().isBefore(LocalDate.now())
                && !Teslimat.Durum.TESLIM_EDILDI.name().equals(t.getDurum())
                && !Teslimat.Durum.IPTAL.name().equals(t.getDurum());
        return TeslimatDTO.builder()
                .id(t.getId())
                .sirketId(t.getSirketId())
                .faturaId(t.getFaturaId())
                .siparisId(t.getSiparisId())
                .faturaNumarasi(t.getFaturaNumarasi())
                .driverId(t.getDriverId())
                .driverAd(driverAd)
                .teslimatAdresi(t.getTeslimatAdresi())
                .beklenenTeslimTarihi(t.getBeklenenTeslimTarihi())
                .teslimatFoto(t.getTeslimatFoto())
                .musteriAdi(t.getMusteriAdi())
                .musteriTelefon(musteriTelefonu(t))
                .durum(t.getDurum())
                .notlar(t.getNotlar())
                .olusturmaTarihi(t.getOlusturmaTarihi())
                .teslimTarihi(t.getTeslimTarihi())
                .teslimAlanAd(t.getTeslimAlanAd())
                .teslimImzaUrl(t.getTeslimImzaUrl())
                .teslimNotu(t.getTeslimNotu())
                .teslimKonum(t.getTeslimKonum())
                .teslimEdenAd(t.getTeslimEdenAd())
                .gecikti(gecikti)
                .build();
    }
}
