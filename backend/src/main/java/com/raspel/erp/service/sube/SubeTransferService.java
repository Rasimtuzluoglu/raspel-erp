package com.raspel.erp.service.sube;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.sube.SubeTransferDTO;
import com.raspel.erp.dto.sube.SubeTransferDTO.SubeTransferKalemDTO;
import com.raspel.erp.dto.sube.SubeTransferTransitDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.sube.DepoStok;
import com.raspel.erp.entity.sube.Sube;
import com.raspel.erp.entity.sube.SubeTransfer;
import com.raspel.erp.entity.sube.SubeTransferKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sube.DepoRepository;
import com.raspel.erp.repository.sube.DepoStokRepository;
import com.raspel.erp.repository.sube.SubeRepository;
import com.raspel.erp.repository.sube.SubeTransferKalemRepository;
import com.raspel.erp.repository.sube.SubeTransferRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Çok kalemli şube/depo transferi iş akışı.
 *
 * <p>TASLAK -> ONAYLANDI -> (sevk) SEVK_EDILDI / kısmi sevk -> (kabul) KISMI_TESLIM
 * / TESLIM_ALINDI. Sevk edilen miktar kaynak depodan düşülür ve kabul edilene kadar
 * "transit" (yolda) stok olarak izlenir; kabulde hedef depoya eklenir, fire miktarı
 * stoğa girmez ve kayıtta kalır.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SubeTransferService {

    private static final String TASLAK = "TASLAK";
    private static final String ONAYLANDI = "ONAYLANDI";
    private static final String SEVK_EDILDI = "SEVK_EDILDI";
    private static final String KISMI_TESLIM = "KISMI_TESLIM";
    private static final String TESLIM_ALINDI = "TESLIM_ALINDI";
    private static final String REDDEDILDI = "REDDEDILDI";
    private static final String IPTAL = "IPTAL";
    private static final BigDecimal SIFIR = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final SubeTransferRepository transferRepository;
    private final SubeTransferKalemRepository kalemRepository;
    private final DepoRepository depoRepository;
    private final DepoStokRepository depoStokRepository;
    private final SubeRepository subeRepository;
    private final StokRepository stokRepository;
    private final KullaniciRepository kullaniciRepository;
    private final DepoService depoService;
    private final TenantChecker tenantChecker;

    @Transactional(readOnly = true)
    public List<SubeTransferDTO> listele(Long sirketId, String durum, SubeErisimService.Kapsam kapsam) {
        if (sirketId == null) return List.of();
        String durumFiltre = (durum == null || durum.isBlank() || "TUMU".equalsIgnoreCase(durum)) ? null : durum.toUpperCase(Locale.ROOT);
        List<SubeTransfer> liste = transferRepository.findBySirketIdOrderByIdDesc(sirketId).stream()
                .filter(t -> durumFiltre == null || durumFiltre.equals(t.getDurum()))
                .filter(t -> gorunur(kapsam, t))
                .toList();
        return donusturListe(liste);
    }

    @Transactional(readOnly = true)
    public SubeTransferDTO detay(Long id, Long sirketId, SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, false);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO olustur(SubeTransferDTO dto, Long sirketId, Long kullaniciId,
                                   SubeErisimService.Kapsam kapsam) {
        if (dto == null) throw new BusinessException("Transfer bilgisi zorunludur");
        if (dto.getKaynakDepoId() == null || dto.getHedefDepoId() == null) {
            throw new BusinessException("Kaynak ve hedef depo seçilmelidir");
        }
        if (dto.getKaynakDepoId().equals(dto.getHedefDepoId())) {
            throw new BusinessException("Kaynak ve hedef depo aynı olamaz");
        }
        if (dto.getKalemler() == null || dto.getKalemler().isEmpty()) {
            throw new BusinessException("En az bir transfer kalemi eklenmelidir");
        }
        Depo kaynak = depoBul(dto.getKaynakDepoId(), sirketId);
        Depo hedef = depoBul(dto.getHedefDepoId(), sirketId);
        if (kaynak.getSubeId() == null || hedef.getSubeId() == null) {
            throw new BusinessException("Kaynak ve hedef depo bir şubeye bağlı olmalıdır");
        }
        if (!kaynak.getSirketId().equals(hedef.getSirketId())) {
            throw new BusinessException("Kaynak ve hedef depo aynı şirkete ait olmalıdır");
        }
        if (kapsam != null && !kapsam.tumSubeler() && !kapsam.icerir(kaynak.getSubeId())) {
            throw new AccessDeniedException("Kaynak şubeye erişim yetkiniz yok");
        }

        Set<Long> gorulenStok = new HashSet<>();
        List<SubeTransferKalem> kalemler = new ArrayList<>();
        for (SubeTransferKalemDTO k : dto.getKalemler()) {
            if (k == null || k.getStokId() == null) {
                throw new BusinessException("Kalemde ürün seçilmelidir");
            }
            if (k.getIstenenMiktar() == null || k.getIstenenMiktar().signum() <= 0) {
                throw new BusinessException("Kalem miktarı 0'dan büyük olmalıdır");
            }
            if (!gorulenStok.add(k.getStokId())) {
                throw new BusinessException("Aynı ürün transferde birden fazla satırda olamaz");
            }
            Stok stok = stokRepository.findById(k.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", k.getStokId()));
            if (sirketId != null && !sirketId.equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu şirkete ait değil");
            }
            BigDecimal mevcut = depoStokRepository.findByDepoIdAndStokIdForUpdate(kaynak.getId(), k.getStokId())
                    .map(DepoStok::getMiktar).orElse(BigDecimal.ZERO);
            if (mevcut == null) mevcut = BigDecimal.ZERO;
            if (mevcut.compareTo(k.getIstenenMiktar()) < 0) {
                throw new BusinessException("Kaynak depoda yeterli stok yok (" + stok.getAd() + "). Mevcut: "
                        + mevcut + ", istenen: " + k.getIstenenMiktar());
            }
            kalemler.add(SubeTransferKalem.builder()
                    .stokId(k.getStokId())
                    .istenenMiktar(k.getIstenenMiktar().setScale(2, RoundingMode.HALF_UP))
                    .sevkMiktar(SIFIR).teslimMiktar(SIFIR).fireMiktar(SIFIR)
                    .seriNo(k.getSeriNo()).lotNo(k.getLotNo()).skt(k.getSkt()).aciklama(k.getAciklama())
                    .build());
        }

        SubeTransfer t = SubeTransfer.builder()
                .sirketId(sirketId)
                .transferNo(transferNoUret(sirketId))
                .kaynakSubeId(kaynak.getSubeId())
                .hedefSubeId(hedef.getSubeId())
                .kaynakDepoId(kaynak.getId())
                .hedefDepoId(hedef.getId())
                .durum(TASLAK)
                .aciklama(dto.getAciklama())
                .olusturanKullaniciId(kullaniciId)
                .build();
        t = transferRepository.save(t);
        for (SubeTransferKalem k : kalemler) {
            k.setTransferId(t.getId());
        }
        kalemRepository.saveAll(kalemler);
        log.info("Şube transferi oluşturuldu: {} (şube {} -> {})",
                t.getTransferNo(), t.getKaynakSubeId(), t.getHedefSubeId());
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO onayla(Long id, Long sirketId, Long kullaniciId, SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, true);
        if (!TASLAK.equals(t.getDurum())) {
            throw new BusinessException("Bu transfer onaylanabilir durumda değil. Durum: " + t.getDurum());
        }
        t.setDurum(ONAYLANDI);
        t.setOnaylayanKullaniciId(kullaniciId);
        t.setOnayTarihi(LocalDateTime.now());
        transferRepository.save(t);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO reddet(Long id, String sebep, Long sirketId, Long kullaniciId,
                                  SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, true);
        if (!TASLAK.equals(t.getDurum()) && !ONAYLANDI.equals(t.getDurum())) {
            throw new BusinessException("Bu transfer reddedilebilir durumda değil. Durum: " + t.getDurum());
        }
        String temizSebep = sebep == null ? "" : sebep.trim();
        if (temizSebep.length() < 3) throw new BusinessException("Red gerekçesi en az 3 karakter olmalıdır");
        t.setDurum(REDDEDILDI);
        t.setOnaylayanKullaniciId(kullaniciId);
        t.setOnayTarihi(LocalDateTime.now());
        t.setAciklama(birlestirAciklama(t.getAciklama(), "Red: " + temizSebep));
        transferRepository.save(t);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO iptal(Long id, Long sirketId, Long kullaniciId, SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, true);
        if (!TASLAK.equals(t.getDurum()) && !ONAYLANDI.equals(t.getDurum())) {
            throw new BusinessException("Bu transfer iptal edilebilir durumda değil. Durum: " + t.getDurum());
        }
        t.setDurum(IPTAL);
        t.setOlusturanKullaniciId(t.getOlusturanKullaniciId() != null ? t.getOlusturanKullaniciId() : kullaniciId);
        transferRepository.save(t);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO sevkEt(Long id, SubeTransferDTO istek, Long sirketId, Long kullaniciId,
                                  SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, true);
        if (kapsam != null && !kapsam.tumSubeler() && !kapsam.icerir(t.getKaynakSubeId())) {
            throw new AccessDeniedException("Kaynak şubeye erişim yetkiniz yok");
        }
        if (!ONAYLANDI.equals(t.getDurum())) {
            throw new BusinessException("Yalnızca onaylanmış transfer sevk edilebilir. Durum: " + t.getDurum());
        }
        List<SubeTransferKalem> kalemler = kalemRepository.findByTransferIdOrderByIdAsc(t.getId());
        Map<Long, BigDecimal> istenenSevk = new HashMap<>();
        if (istek != null && istek.getKalemler() != null) {
            for (SubeTransferKalemDTO k : istek.getKalemler()) {
                if (k != null && k.getId() != null) {
                    istenenSevk.put(k.getId(), k.getSevkMiktar());
                }
            }
        }
        boolean herhangiSevk = false;
        for (SubeTransferKalem k : kalemler) {
            BigDecimal kalan = k.kalanSevk();
            BigDecimal miktar = istenenSevk.containsKey(k.getId())
                    ? istenenSevk.get(k.getId())
                    : kalan;
            if (miktar == null) miktar = kalan;
            if (miktar.signum() < 0) throw new BusinessException("Sevk miktarı negatif olamaz");
            if (miktar.signum() == 0) continue;
            if (miktar.compareTo(kalan) > 0) {
                throw new BusinessException("Sevk miktarı kalan miktardan fazla olamaz");
            }
            depoService.stokCikar(t.getKaynakDepoId(), k.getStokId(), miktar, kullaniciId, "TRANSFER", t.getId());
            k.setSevkMiktar(nz(k.getSevkMiktar()).add(miktar).setScale(2, RoundingMode.HALF_UP));
            herhangiSevk = true;
        }
        if (!herhangiSevk) throw new BusinessException("Sevk edilecek miktar bulunamadı");
        kalemRepository.saveAll(kalemler);
        t.setSevkEdenKullaniciId(kullaniciId);
        t.setSevkTarihi(LocalDateTime.now());
        boolean tamamiSevk = kalemler.stream().allMatch(k -> k.kalanSevk().signum() == 0);
        if (tamamiSevk) t.setDurum(SEVK_EDILDI);
        transferRepository.save(t);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional
    public SubeTransferDTO kabulEt(Long id, SubeTransferDTO istek, Long sirketId, Long kullaniciId,
                                   SubeErisimService.Kapsam kapsam) {
        SubeTransfer t = getirYetkili(id, sirketId, kapsam, true);
        if (!SEVK_EDILDI.equals(t.getDurum()) && !KISMI_TESLIM.equals(t.getDurum())) {
            throw new BusinessException("Yalnızca sevk edilmiş transfer kabul edilebilir. Durum: " + t.getDurum());
        }
        // Kabul işlemi hedef şube yetkisi ister (admin tüm şubeler).
        if (kapsam != null && !kapsam.tumSubeler() && !kapsam.icerir(t.getHedefSubeId())) {
            throw new AccessDeniedException("Hedef şubeye erişim yetkiniz yok");
        }
        List<SubeTransferKalem> kalemler = kalemRepository.findByTransferIdOrderByIdAsc(t.getId());
        Map<Long, SubeTransferKalemDTO> satirlar = new HashMap<>();
        if (istek != null && istek.getKalemler() != null) {
            for (SubeTransferKalemDTO k : istek.getKalemler()) {
                if (k != null && k.getId() != null) satirlar.put(k.getId(), k);
            }
        }
        boolean herhangiKabul = false;
        for (SubeTransferKalem k : kalemler) {
            BigDecimal kalan = k.transitMiktar();
            if (kalan.signum() <= 0) continue;
            SubeTransferKalemDTO istenen = satirlar.get(k.getId());
            BigDecimal teslim = istenen != null ? nz(istenen.getTeslimMiktar()) : kalan;
            BigDecimal fire = istenen != null ? nz(istenen.getFireMiktar()) : BigDecimal.ZERO;
            if (teslim.signum() < 0 || fire.signum() < 0) {
                throw new BusinessException("Teslim/fire miktarı negatif olamaz");
            }
            if (teslim.add(fire).compareTo(kalan) > 0) {
                throw new BusinessException("Teslim ve fire toplamı transit miktardan fazla olamaz");
            }
            if (teslim.signum() == 0 && fire.signum() == 0) continue;
            if (teslim.signum() > 0) {
                depoService.stokEkle(t.getHedefDepoId(), k.getStokId(), teslim, kullaniciId, "TRANSFER", t.getId());
            }
            k.setTeslimMiktar(nz(k.getTeslimMiktar()).add(teslim).setScale(2, RoundingMode.HALF_UP));
            k.setFireMiktar(nz(k.getFireMiktar()).add(fire).setScale(2, RoundingMode.HALF_UP));
            herhangiKabul = true;
        }
        if (!herhangiKabul) throw new BusinessException("Kabul edilecek miktar bulunamadı");
        kalemRepository.saveAll(kalemler);
        t.setTeslimAlanKullaniciId(kullaniciId);
        t.setTeslimTarihi(LocalDateTime.now());
        boolean tamamiTeslim = kalemler.stream().allMatch(k -> k.transitMiktar().signum() == 0);
        t.setDurum(tamamiTeslim ? TESLIM_ALINDI : KISMI_TESLIM);
        transferRepository.save(t);
        return donusturListe(List.of(t)).get(0);
    }

    @Transactional(readOnly = true)
    public List<SubeTransferTransitDTO> transitListesi(Long sirketId, SubeErisimService.Kapsam kapsam) {
        if (sirketId == null) return List.of();
        List<SubeTransfer> transferler = transferRepository
                .findBySirketIdAndDurumInOrderByIdDesc(sirketId, List.of(ONAYLANDI, SEVK_EDILDI, KISMI_TESLIM));
        List<SubeTransfer> gorunurler = transferler.stream().filter(t -> gorunur(kapsam, t)).toList();
        if (gorunurler.isEmpty()) return List.of();
        List<SubeTransferKalem> kalemler = kalemRepository.findByTransferIdInOrderByTransferIdAscIdAsc(
                gorunurler.stream().map(SubeTransfer::getId).toList());
        Map<Long, SubeTransfer> transferMap = gorunurler.stream()
                .collect(Collectors.toMap(SubeTransfer::getId, t -> t, (a, b) -> a));
        Map<Long, Depo> depoMap = depoRepository.findAllById(
                        calismaKumesi(transferler, SubeTransfer::getKaynakDepoId, SubeTransfer::getHedefDepoId))
                .stream().collect(Collectors.toMap(Depo::getId, d -> d, (a, b) -> a));
        Map<Long, Sube> subeMap = subeRepository.findAllById(
                        calismaKumesi(transferler, SubeTransfer::getKaynakSubeId, SubeTransfer::getHedefSubeId))
                .stream().collect(Collectors.toMap(Sube::getId, s -> s, (a, b) -> a));
        Map<Long, Stok> stokMap = stokRepository.findAllById(
                        kalemler.stream().map(SubeTransferKalem::getStokId).distinct().toList())
                .stream().collect(Collectors.toMap(Stok::getId, s -> s, (a, b) -> a));
        List<SubeTransferTransitDTO> sonuc = new ArrayList<>();
        for (SubeTransferKalem k : kalemler) {
            BigDecimal transit = k.transitMiktar();
            if (transit.signum() <= 0) continue;
            SubeTransfer t = transferMap.get(k.getTransferId());
            if (t == null) continue;
            Stok stok = stokMap.get(k.getStokId());
            Depo kd = depoMap.get(t.getKaynakDepoId());
            Depo hd = depoMap.get(t.getHedefDepoId());
            Sube ks = subeMap.get(t.getKaynakSubeId());
            Sube hs = subeMap.get(t.getHedefSubeId());
            sonuc.add(SubeTransferTransitDTO.builder()
                    .transferId(t.getId()).transferNo(t.getTransferNo())
                    .stokId(k.getStokId()).stokKodu(stok != null ? stok.getStokKodu() : null)
                    .stokAd(stok != null ? stok.getAd() : null)
                    .birim(stok != null ? stok.getBirim() : null)
                    .transitMiktar(transit)
                    .kaynakDepoId(t.getKaynakDepoId()).kaynakDepoAd(kd != null ? kd.getAd() : null)
                    .hedefDepoId(t.getHedefDepoId()).hedefDepoAd(hd != null ? hd.getAd() : null)
                    .kaynakSubeId(t.getKaynakSubeId()).kaynakSubeAd(ks != null ? ks.getAd() : null)
                    .hedefSubeId(t.getHedefSubeId()).hedefSubeAd(hs != null ? hs.getAd() : null)
                    .build());
        }
        return sonuc;
    }

    // --- yardımcılar ---------------------------------------------------------

    private boolean gorunur(SubeErisimService.Kapsam kapsam, SubeTransfer t) {
        if (kapsam == null || kapsam.tumSubeler()) return true;
        if (!kapsam.kisitli() && kapsam.aktifSubeId() == null) return true;
        return kapsam.icerir(t.getKaynakSubeId()) || kapsam.icerir(t.getHedefSubeId());
    }

    private SubeTransfer getirYetkili(Long id, Long sirketId, SubeErisimService.Kapsam kapsam, boolean kilitle) {
        SubeTransfer t = (kilitle ? transferRepository.findByIdForUpdate(id) : transferRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Şube Transferi", id));
        tenantChecker.check(t.getSirketId(), "Şube Transferi");
        if (sirketId != null && !sirketId.equals(t.getSirketId())) {
            throw new ResourceNotFoundException("Şube Transferi bu şirkete ait değil");
        }
        if (!gorunur(kapsam, t)) {
            throw new AccessDeniedException("Bu transferin şubelerine erişim yetkiniz yok");
        }
        return t;
    }

    private Depo depoBul(Long depoId, Long sirketId) {
        Depo d = depoRepository.findById(depoId)
                .orElseThrow(() -> new ResourceNotFoundException("Depo", depoId));
        if (sirketId != null && !sirketId.equals(d.getSirketId())) {
            throw new ResourceNotFoundException("Depo bu şirkete ait değil");
        }
        return d;
    }

    private String transferNoUret(Long sirketId) {
        int yil = LocalDate.now().getYear();
        long sira = transferRepository.countBySirketId(sirketId) + 1;
        String no = "TRF-" + sirketId + "-" + yil + "-" + String.format("%06d", sira);
        while (transferRepository.existsBySirketIdAndTransferNo(sirketId, no)) {
            sira++;
            no = "TRF-" + sirketId + "-" + yil + "-" + String.format("%06d", sira);
        }
        return no;
    }

    private List<SubeTransferDTO> donusturListe(List<SubeTransfer> liste) {
        if (liste == null || liste.isEmpty()) return List.of();
        Set<Long> depoIds = new HashSet<>();
        Set<Long> subeIds = new HashSet<>();
        Set<Long> kullaniciIds = new HashSet<>();
        Set<Long> transferIds = new HashSet<>();
        for (SubeTransfer t : liste) {
            transferIds.add(t.getId());
            if (t.getKaynakDepoId() != null) depoIds.add(t.getKaynakDepoId());
            if (t.getHedefDepoId() != null) depoIds.add(t.getHedefDepoId());
            if (t.getKaynakSubeId() != null) subeIds.add(t.getKaynakSubeId());
            if (t.getHedefSubeId() != null) subeIds.add(t.getHedefSubeId());
            if (t.getOlusturanKullaniciId() != null) kullaniciIds.add(t.getOlusturanKullaniciId());
            if (t.getOnaylayanKullaniciId() != null) kullaniciIds.add(t.getOnaylayanKullaniciId());
            if (t.getSevkEdenKullaniciId() != null) kullaniciIds.add(t.getSevkEdenKullaniciId());
            if (t.getTeslimAlanKullaniciId() != null) kullaniciIds.add(t.getTeslimAlanKullaniciId());
        }
        Map<Long, Depo> depoMap = depoRepository.findAllById(depoIds).stream()
                .collect(Collectors.toMap(Depo::getId, d -> d, (a, b) -> a));
        Map<Long, Sube> subeMap = subeRepository.findAllById(subeIds).stream()
                .collect(Collectors.toMap(Sube::getId, s -> s, (a, b) -> a));
        Map<Long, String> kullaniciMap = kullaniciRepository.findAllById(kullaniciIds).stream()
                .collect(Collectors.toMap(k -> k.getId(), k -> k.getDisplayName() != null ? k.getDisplayName() : k.getUsername(), (a, b) -> a));
        List<SubeTransferKalem> kalemler = transferIds.isEmpty() ? List.of()
                : kalemRepository.findByTransferIdInOrderByTransferIdAscIdAsc(transferIds);
        Map<Long, List<SubeTransferKalem>> kalemMap = kalemler.stream()
                .collect(Collectors.groupingBy(SubeTransferKalem::getTransferId));
        Map<Long, Stok> stokMap = stokRepository.findAllById(
                        kalemler.stream().map(SubeTransferKalem::getStokId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Stok::getId, s -> s, (a, b) -> a));
        return liste.stream().map(t -> {
            Depo kd = depoMap.get(t.getKaynakDepoId());
            Depo hd = depoMap.get(t.getHedefDepoId());
            Sube ks = subeMap.get(t.getKaynakSubeId());
            Sube hs = subeMap.get(t.getHedefSubeId());
            List<SubeTransferKalemDTO> kalemDto = kalemMap.getOrDefault(t.getId(), List.of()).stream()
                    .map(k -> {
                        Stok s = stokMap.get(k.getStokId());
                        return SubeTransferKalemDTO.builder()
                                .id(k.getId()).transferId(k.getTransferId()).stokId(k.getStokId())
                                .stokKodu(s != null ? s.getStokKodu() : null).stokAd(s != null ? s.getAd() : null)
                                .barkod(s != null ? s.getBarkod() : null)
                                .birim(s != null ? s.getBirim() : null)
                                .istenenMiktar(k.getIstenenMiktar()).sevkMiktar(nz(k.getSevkMiktar()))
                                .teslimMiktar(nz(k.getTeslimMiktar())).fireMiktar(nz(k.getFireMiktar()))
                                .kalanSevk(k.kalanSevk()).transitMiktar(k.transitMiktar())
                                .seriNo(k.getSeriNo()).lotNo(k.getLotNo()).skt(k.getSkt()).aciklama(k.getAciklama())
                                .build();
                    }).toList();
            return SubeTransferDTO.builder()
                    .id(t.getId()).sirketId(t.getSirketId()).transferNo(t.getTransferNo())
                    .kaynakSubeId(t.getKaynakSubeId()).kaynakSubeAd(ks != null ? ks.getAd() : null)
                    .hedefSubeId(t.getHedefSubeId()).hedefSubeAd(hs != null ? hs.getAd() : null)
                    .kaynakDepoId(t.getKaynakDepoId()).kaynakDepoAd(kd != null ? kd.getAd() : null)
                    .hedefDepoId(t.getHedefDepoId()).hedefDepoAd(hd != null ? hd.getAd() : null)
                    .durum(t.getDurum()).aciklama(t.getAciklama())
                    .olusturanKullaniciId(t.getOlusturanKullaniciId())
                    .olusturanKullaniciAd(kullaniciMap.get(t.getOlusturanKullaniciId()))
                    .onaylayanKullaniciId(t.getOnaylayanKullaniciId())
                    .onaylayanKullaniciAd(kullaniciMap.get(t.getOnaylayanKullaniciId()))
                    .sevkEdenKullaniciId(t.getSevkEdenKullaniciId())
                    .sevkEdenKullaniciAd(kullaniciMap.get(t.getSevkEdenKullaniciId()))
                    .teslimAlanKullaniciId(t.getTeslimAlanKullaniciId())
                    .teslimAlanKullaniciAd(kullaniciMap.get(t.getTeslimAlanKullaniciId()))
                    .onayTarihi(t.getOnayTarihi()).sevkTarihi(t.getSevkEdenKullaniciId() != null ? t.getSevkTarihi() : null)
                    .teslimTarihi(t.getTeslimAlanKullaniciId() != null ? t.getTeslimTarihi() : null)
                    .olusturmaTarihi(t.getOlusturmaTarihi()).guncellemeTarihi(t.getGuncellemeTarihi())
                    .kalemler(kalemDto).build();
        }).toList();
    }

    private static <T, R> Set<R> calismaKumesi(List<T> liste, java.util.function.Function<T, R>... alanlar) {
        Set<R> sonuc = new HashSet<>();
        for (T oge : liste) {
            for (var f : alanlar) {
                R v = f.apply(oge);
                if (v != null) sonuc.add(v);
            }
        }
        return sonuc;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private static String birlestirAciklama(String mevcut, String ek) {
        if (mevcut == null || mevcut.isBlank()) return ek;
        return (mevcut + " | " + ek).length() > 500 ? (mevcut + " | " + ek).substring(0, 500) : (mevcut + " | " + ek);
    }
}
