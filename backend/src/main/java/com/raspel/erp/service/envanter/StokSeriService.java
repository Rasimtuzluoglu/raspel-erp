package com.raspel.erp.service.envanter;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.envanter.StokSeriDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.envanter.StokHareket;
import com.raspel.erp.entity.envanter.StokSeri;
import com.raspel.erp.entity.envanter.SeriIade;
import com.raspel.erp.entity.envanter.SeriTuketim;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.SeriIadeRepository;
import com.raspel.erp.repository.envanter.SeriTuketimRepository;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.envanter.StokSeriRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import com.raspel.erp.entity.finans.Hareket;

@Service
@Transactional
@RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
public class StokSeriService {

    private final StokSeriRepository stokSeriRepository;
    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final SeriTuketimRepository seriTuketimRepository;
    private final SeriIadeRepository seriIadeRepository;
    private final TenantChecker tenantChecker;
    private final com.raspel.erp.repository.sube.DepoLokasyonStokRepository lokasyonStokRepository;

    private void lokasyonStokDegistir(StokSeri seri, java.math.BigDecimal delta) {
        if (seri == null || seri.getLokasyonId() == null || delta == null || delta.signum() == 0) return;
        Long stokId = seri.getStok() != null ? seri.getStok().getId() : null;
        Long sirketId = seri.getStok() != null ? seri.getStok().getSirketId() : null;
        if (stokId == null || sirketId == null) return;
        var mevcut = lokasyonStokRepository.findByLokasyonIdAndStokId(seri.getLokasyonId(), stokId).orElse(null);
        if (mevcut == null) {
            if (delta.signum() < 0) return;
            mevcut = com.raspel.erp.entity.sube.DepoLokasyonStok.builder()
                    .sirketId(sirketId).lokasyonId(seri.getLokasyonId()).stokId(stokId)
                    .miktar(java.math.BigDecimal.ZERO).build();
        }
        java.math.BigDecimal yeni = (mevcut.getMiktar() != null ? mevcut.getMiktar() : java.math.BigDecimal.ZERO).add(delta);
        mevcut.setMiktar(yeni.signum() < 0 ? java.math.BigDecimal.ZERO : yeni);
        lokasyonStokRepository.save(mevcut);
    }

    @Transactional(readOnly = true)
    public Page<StokSeriDTO> tumunuGetir(Long sirketId, Pageable pageable) {
        if (sirketId == null) {
            return Page.empty(pageable);
        }
        return stokSeriRepository.findByStokSirketId(sirketId, pageable).map(this::entityToDTO);
    }

    /** Seri/lot KPI özeti: durum dağılımı + SKT yaklaşan/geçmiş. */
    @Transactional(readOnly = true)
    public com.raspel.erp.dto.envanter.StokSeriOzetDTO ozet(Long sirketId, int gun) {
        if (sirketId == null) {
            return com.raspel.erp.dto.envanter.StokSeriOzetDTO.builder().build();
        }
        java.time.LocalDate bugun = java.time.LocalDate.now();
        java.time.LocalDate esik = bugun.plusDays(Math.max(0, gun));
        return com.raspel.erp.dto.envanter.StokSeriOzetDTO.builder()
                .toplam(stokSeriRepository.countByStokSirketId(sirketId))
                .stokta(stokSeriRepository.countByStokSirketIdAndDurum(sirketId, "STOKTA"))
                .tuketildi(stokSeriRepository.countByStokSirketIdAndDurum(sirketId, "TUKETILDI"))
                .sktYaklasan(stokSeriRepository.countSktYaklasan(sirketId, bugun, esik))
                .sktGecmis(stokSeriRepository.countSktGecmis(sirketId, bugun))
                .build();
    }

    /**
     * Sunucu taraflı seri/lot listesi. Boş {@code durum} ve {@code null}
     * filtreler uygulanmaz; {@code q} joker kaçışlı arama desenine çevrilir.
     */
    @Transactional(readOnly = true)
    public Page<StokSeriDTO> filtreliGetir(Long sirketId, String q, String durum, Long depoId,
                                           java.time.LocalDate sktBaslangic, java.time.LocalDate sktBitis,
                                           Pageable pageable) {
        if (sirketId == null) {
            return Page.empty(pageable);
        }
        String qq = com.raspel.erp.util.AramaTemizleyici.like(q);
        String dd = (durum == null || durum.isBlank()) ? null : durum.trim();
        return stokSeriRepository.filtreliGetir(sirketId, qq, dd, depoId, sktBaslangic, sktBitis, pageable)
                .map(this::entityToDTO);
    }

    @Transactional(readOnly = true)
    public List<StokSeriDTO> stokIcinGetir(Long stokId) {
        Stok stok = stokRepository.findById(stokId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok", stokId));
        tenantChecker.check(stok.getSirketId(), "Stok");
        return stokSeriRepository.findByStokId(stokId).stream()
                .map(this::entityToDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StokSeriDTO> sonKullanmaYaklasan(Long sirketId, int gun) {
        if (sirketId == null) return List.of();
        java.time.LocalDate esik = java.time.LocalDate.now().plusDays(Math.max(0, gun));
        return stokSeriRepository.sonKullanmaYaklasan(sirketId, esik).stream()
                .map(this::entityToDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public StokSeriDTO getir(Long id) {
        StokSeri seri = stokSeriRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSeri", id));
        tenantChecker.check(seri.getStok().getSirketId(), "StokSeri");
        return entityToDTO(seri);
    }

    public StokSeriDTO olustur(StokSeriDTO dto) {
        if (dto.getStokId() == null) {
            throw new com.raspel.erp.exception.BusinessException("Ürün seçilmelidir");
        }
        String seriNo = dto.getSeriNo() != null ? dto.getSeriNo().trim() : null;
        if (seriNo == null || seriNo.isEmpty()) {
            throw new com.raspel.erp.exception.BusinessException("Seri no zorunludur");
        }
        java.math.BigDecimal miktar = dto.getMiktar() != null ? dto.getMiktar() : java.math.BigDecimal.ONE;
        if (miktar.signum() <= 0) {
            throw new com.raspel.erp.exception.BusinessException("Miktar 0'dan büyük olmalıdır");
        }
        Stok stok = stokRepository.findById(dto.getStokId())
                .orElseThrow(() -> new ResourceNotFoundException("Stok", dto.getStokId()));
        tenantChecker.check(stok.getSirketId(), "Stok");
        if (stokSeriRepository.existsByStokIdAndSeriNo(stok.getId(), seriNo)) {
            throw new com.raspel.erp.exception.BusinessException(
                    "Bu üründe aynı seri no zaten kayıtlı: " + seriNo);
        }
        StokSeri seri = StokSeri.builder()
                .stok(stok)
                .seriNo(seriNo)
                .lotNo(dto.getLotNo())
                .sonKullanmaTarihi(dto.getSonKullanmaTarihi())
                .depoId(dto.getDepoId())
                .lokasyonId(dto.getLokasyonId())
                .miktar(miktar)
                .kalanMiktar(miktar)
                .durum("STOKTA")
                .girisTarihi(dto.getGirisTarihi() != null ? dto.getGirisTarihi() : java.time.LocalDate.now())
                .build();
        if (dto.getStokHareketId() != null) {
            StokHareket hareket = stokHareketRepository.findById(dto.getStokHareketId())
                    .orElseThrow(() -> new ResourceNotFoundException("StokHareket", dto.getStokHareketId()));
            seri.setStokHareket(hareket);
        }
        return entityToDTO(stokSeriRepository.save(seri));
    }

    /**
     * FEFO tuketim: SKT en yakin (yoksa en eski giris) seriden baslayarak istenen
     * miktari dusurur. Tuketilen seri id'lerini doner. Seri takibi yetersizse
     * kalan serisiz dusulur ve uyari loglanir (is akisini bloklamaz).
     */
    public java.util.List<Long> fefoTuket(Long stokId, Long depoId, java.math.BigDecimal miktar) {
        return fefoTuketDetay(stokId, depoId, miktar).stream()
                .map(TuketimDetay::seriId)
                .collect(java.util.stream.Collectors.toList());
    }

    /** FEFO tuketiminin seri + miktar kirilimi (tuketim defterine yazilir). */
    public java.util.List<TuketimDetay> fefoTuketDetay(Long stokId, Long depoId, java.math.BigDecimal miktar) {
        java.util.List<TuketimDetay> tuketilen = new java.util.ArrayList<>();
        if (stokId == null || miktar == null || miktar.signum() <= 0) return tuketilen;
        java.math.BigDecimal kalan = miktar;
        for (StokSeri s : stokSeriRepository.fefoUygun(stokId, depoId)) {
            if (kalan.signum() <= 0) break;
            java.math.BigDecimal sKalan = s.getKalanMiktar() != null ? s.getKalanMiktar() : java.math.BigDecimal.ZERO;
            if (sKalan.signum() <= 0) continue;
            java.math.BigDecimal al = kalan.min(sKalan);
            java.math.BigDecimal yeni = sKalan.subtract(al);
            s.setKalanMiktar(yeni);
            if (yeni.signum() == 0) s.setDurum("TUKETILDI");
            stokSeriRepository.save(s);
            lokasyonStokDegistir(s, al.negate());
            tuketilen.add(new TuketimDetay(s.getId(), al));
            kalan = kalan.subtract(al);
            if (s.getSonKullanmaTarihi() != null && s.getSonKullanmaTarihi().isBefore(java.time.LocalDate.now())) {
                log.warn("SKT gecmis seri tuketildi: {} (SKT: {})", s.getSeriNo(), s.getSonKullanmaTarihi());
            }
        }
        if (kalan.signum() > 0) {
            log.warn("Seri/lot takibi yetersiz (stok: {}, depo: {}, eksik: {}) - kalan serisiz dusuldu",
                    stokId, depoId, kalan);
        }
        return tuketilen;
    }

    /** Tuketim kirilimini stok hareketine baglar (anahtar: hareket id). */
    public void tuketimKaydet(Long stokHareketId, java.util.List<TuketimDetay> tuketimler, Long sirketId) {
        if (stokHareketId == null || tuketimler == null || tuketimler.isEmpty()) return;
        for (TuketimDetay t : tuketimler) {
            seriTuketimRepository.save(SeriTuketim.builder()
                    .sirketId(sirketId)
                    .seriId(t.seriId())
                    .stokHareketId(stokHareketId)
                    .miktar(t.miktar())
                    .build());
        }
    }

    /**
     * Bir kaynak belgenin (fatura/irsaliye) tuketimlerini serilere geri yukler.
     * Belge iptalinde stok geri eklendigi icin seri kalan miktari da artmalidir;
     * aksi halde seri defteri stoktan kopar. Tuketim satirlari silinir; belge
     * yeniden kesilirse FEFO yeniden tuketir.
     *
     * @return geri yuklenen toplam miktar
     */
    public java.math.BigDecimal tuketimleriGeriYukle(String kaynakTip, Long kaynakId) {
        if (kaynakTip == null || kaynakId == null) return java.math.BigDecimal.ZERO;
        java.util.List<Long> hareketIdleri =
                stokHareketRepository.findCikisHareketIdleriByKaynak(kaynakTip, kaynakId);
        if (hareketIdleri.isEmpty()) return java.math.BigDecimal.ZERO;
        java.util.List<SeriTuketim> tuketimler = seriTuketimRepository.findByStokHareketIdIn(hareketIdleri);
        java.math.BigDecimal toplam = java.math.BigDecimal.ZERO;
        for (SeriTuketim t : tuketimler) {
            StokSeri seri = stokSeriRepository.findById(t.getSeriId()).orElse(null);
            if (seri == null) continue;
            java.math.BigDecimal mevcut = seri.getKalanMiktar() != null
                    ? seri.getKalanMiktar() : java.math.BigDecimal.ZERO;
            java.math.BigDecimal ust = seri.getMiktar() != null ? seri.getMiktar() : mevcut.add(t.getMiktar());
            java.math.BigDecimal yeni = mevcut.add(t.getMiktar()).min(ust);
            seri.setKalanMiktar(yeni);
            if (yeni.signum() > 0) seri.setDurum("STOKTA");
            stokSeriRepository.save(seri);
            lokasyonStokDegistir(seri, yeni.subtract(mevcut));
            toplam = toplam.add(yeni.subtract(mevcut));
        }
        if (!tuketimler.isEmpty()) seriTuketimRepository.deleteAll(tuketimler);
        return toplam;
    }

    /** FEFO tuketim kirilimi. */
    public record TuketimDetay(Long seriId, java.math.BigDecimal miktar) {
    }

    /** Kismi iade sonucu: geri yuklenen ve seri bulunamayan miktar. */
    public record IadeSonuc(java.math.BigDecimal geriYuklenen, java.math.BigDecimal eslesmeyen) {
    }

    /**
     * Kismi satis iadesi icin seri geri yukleme. Kaynak belgenin tuketim
     * defterinden (son tuketilen seriden baslayarak) iade miktari kadar geri
     * alinir; her parca {@code seri_iade} defterine yazilir. Boylece iade
     * iptalinde ayni seriler yeniden tuketilebilir.
     *
     * <p>Seri takibi yetersizse kalan kisim serisiz iade edilir (stok yine
     * geri gelir); sonuc {@code eslesmeyen} alaninda doner.
     */
    public IadeSonuc iadeIcinGeriYukle(Long iadeId, Long stokId, java.math.BigDecimal miktar,
                                       String kaynakTip, Long kaynakId, Long sirketId) {
        java.math.BigDecimal sifir = java.math.BigDecimal.ZERO;
        if (iadeId == null || stokId == null || miktar == null || miktar.signum() <= 0
                || kaynakTip == null || kaynakId == null) {
            return new IadeSonuc(sifir, miktar != null ? miktar : sifir);
        }
        java.util.List<Long> hareketIdleri =
                stokHareketRepository.findCikisHareketIdleriByKaynak(kaynakTip, kaynakId);
        if (hareketIdleri.isEmpty()) {
            return new IadeSonuc(sifir, miktar);
        }
        java.util.List<SeriTuketim> tuketimler = seriTuketimRepository.findByStokHareketIdIn(hareketIdleri)
                .stream()
                .sorted(java.util.Comparator.comparing(SeriTuketim::getId).reversed())
                .collect(java.util.stream.Collectors.toList());
        java.math.BigDecimal kalan = miktar;
        for (SeriTuketim t : tuketimler) {
            if (kalan.signum() <= 0) break;
            if (t.getMiktar() == null || t.getMiktar().signum() <= 0) continue;
            StokSeri seri = stokSeriRepository.findById(t.getSeriId()).orElse(null);
            if (seri == null || seri.getStok() == null || !stokId.equals(seri.getStok().getId())) continue;
            java.math.BigDecimal al = kalan.min(t.getMiktar());
            if (al.signum() <= 0) continue;
            java.math.BigDecimal mevcut = seri.getKalanMiktar() != null
                    ? seri.getKalanMiktar() : BigDecimal.ZERO;
            java.math.BigDecimal ust = seri.getMiktar() != null ? seri.getMiktar() : mevcut.add(al);
            seri.setKalanMiktar(mevcut.add(al).min(ust));
            if (seri.getKalanMiktar().signum() > 0) seri.setDurum("STOKTA");
            stokSeriRepository.save(seri);
            lokasyonStokDegistir(seri, al);

            java.math.BigDecimal yeniTuketim = t.getMiktar().subtract(al);
            if (yeniTuketim.signum() <= 0) {
                seriTuketimRepository.delete(t);
            } else {
                t.setMiktar(yeniTuketim);
                seriTuketimRepository.save(t);
            }
            seriIadeRepository.save(SeriIade.builder()
                    .sirketId(sirketId)
                    .iadeId(iadeId)
                    .stokHareketId(t.getStokHareketId())
                    .seriId(seri.getId())
                    .miktar(al)
                    .build());
            kalan = kalan.subtract(al);
        }
        if (kalan.signum() > 0) {
            log.warn("Iade seri eslesmesi yetersiz (iade: {}, stok: {}, eksik: {}) - kalan serisiz iade edildi",
                    iadeId, stokId, kalan);
        }
        return new IadeSonuc(miktar.subtract(kalan), kalan);
    }

    /**
     * Iade iptali: iade ile geri yuklenen seriler yeniden tuketilir ve tuketim
     * defteri eski haline getirilir. Stok hareketi de ters kaydedildigi icin
     * seri defteri stokla tutarli kalir.
     */
    public void iadeGeriAl(Long iadeId) {
        if (iadeId == null) return;
        for (SeriIade m : seriIadeRepository.findByIadeIdOrderByIdDesc(iadeId)) {
            StokSeri seri = stokSeriRepository.findById(m.getSeriId()).orElse(null);
            if (seri == null) continue;
            java.math.BigDecimal mevcut = seri.getKalanMiktar() != null
                    ? seri.getKalanMiktar() : BigDecimal.ZERO;
            java.math.BigDecimal yeni = mevcut.subtract(m.getMiktar()).max(BigDecimal.ZERO);
            seri.setKalanMiktar(yeni);
            seri.setDurum(yeni.signum() == 0 ? "TUKETILDI" : "STOKTA");
            stokSeriRepository.save(seri);
            lokasyonStokDegistir(seri, m.getMiktar().negate());

            if (m.getStokHareketId() != null) {
                SeriTuketim tuketim = seriTuketimRepository
                        .findByStokHareketIdAndSeriId(m.getStokHareketId(), m.getSeriId())
                        .orElse(null);
                if (tuketim == null) {
                    seriTuketimRepository.save(SeriTuketim.builder()
                            .sirketId(m.getSirketId())
                            .seriId(m.getSeriId())
                            .stokHareketId(m.getStokHareketId())
                            .miktar(m.getMiktar())
                            .build());
                } else {
                    tuketim.setMiktar(tuketim.getMiktar().add(m.getMiktar()));
                    seriTuketimRepository.save(tuketim);
                }
            }
        }
        seriIadeRepository.deleteByIadeId(iadeId);
    }

    /**
     * Yalnızca STOKTA serilerde güvenli alanlar güncellenir: seriNo, lotNo,
     * SKT ve depo. Ürün, miktar ve kalan miktar harekete/FEFO'ya bağlı olduğu
     * için değiştirilmez.
     */
    public StokSeriDTO guncelle(Long id, StokSeriDTO dto) {
        StokSeri seri = stokSeriRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSeri", id));
        tenantChecker.check(seri.getStok().getSirketId(), "StokSeri");
        if (!"STOKTA".equals(seri.getDurum())) {
            throw new com.raspel.erp.exception.BusinessException(
                    "Yalnızca stoktaki seri/lotlar düzenlenebilir.");
        }
        String yeniSeriNo = dto.getSeriNo() != null ? dto.getSeriNo().trim() : seri.getSeriNo();
        if (yeniSeriNo == null || yeniSeriNo.isEmpty()) {
            throw new com.raspel.erp.exception.BusinessException("Seri no zorunludur");
        }
        if (!yeniSeriNo.equals(seri.getSeriNo())
                && stokSeriRepository.existsByStokIdAndSeriNoAndIdNot(seri.getStok().getId(), yeniSeriNo, id)) {
            throw new com.raspel.erp.exception.BusinessException(
                    "Bu üründe aynı seri no zaten kayıtlı: " + yeniSeriNo);
        }
        seri.setSeriNo(yeniSeriNo);
        if (dto.getLotNo() != null) seri.setLotNo(dto.getLotNo());
        if (dto.getSonKullanmaTarihi() != null) seri.setSonKullanmaTarihi(dto.getSonKullanmaTarihi());
        // depo temizlenebilsin diye her zaman yazılır (form tam gönderilir).
        seri.setDepoId(dto.getDepoId());
        if (dto.getLokasyonId() != null) seri.setLokasyonId(dto.getLokasyonId());
        return entityToDTO(stokSeriRepository.save(seri));
    }

    public void sil(Long id) {
        StokSeri seri = stokSeriRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StokSeri", id));
        tenantChecker.check(seri.getStok().getSirketId(), "StokSeri");
        if ("TUKETILDI".equals(seri.getDurum())) {
            throw new com.raspel.erp.exception.BusinessException("Tüketilmiş seri/lot silinemez.");
        }
        if (stokHareketRepository.existsBySeriId(id)) {
            throw new com.raspel.erp.exception.BusinessException(
                    "Bu seri/lot bir stok hareketine bağlı olduğu için silinemez.");
        }
        stokSeriRepository.deleteById(id);
    }

    private StokSeriDTO entityToDTO(StokSeri s) {
        return StokSeriDTO.builder()
                .id(s.getId())
                .stokId(s.getStok() != null ? s.getStok().getId() : null)
                .stokAdi(s.getStok() != null ? s.getStok().getAd() : null)
                .seriNo(s.getSeriNo())
                .lotNo(s.getLotNo())
                .sonKullanmaTarihi(s.getSonKullanmaTarihi())
                .depoId(s.getDepoId())
                .lokasyonId(s.getLokasyonId())
                .miktar(s.getMiktar())
                .kalanMiktar(s.getKalanMiktar())
                .durum(s.getDurum())
                .girisTarihi(s.getGirisTarihi())
                .stokHareketId(s.getStokHareket() != null ? s.getStokHareket().getId() : null)
                .olusturmaTarihi(s.getOlusturmaTarihi())
                .build();
    }
}