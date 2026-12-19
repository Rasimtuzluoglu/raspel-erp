package com.raspel.erp.service.ticaret;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.ticaret.SatinalmaSiparisDTO;
import com.raspel.erp.dto.ticaret.SatinalmaSiparisKalemDTO;
import com.raspel.erp.dto.ticaret.TedarikSiparisOneriDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.envanter.StokHareketRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * Tedarikçi bazlı otomatik sipariş önerisi.
 *
 * <p>Son N günün stok çıkış hızı, minimum stok, tedarik süresi, emniyet günü ve
 * açık satınalma siparişleri dikkate alınır. Öneriler tedarikçiye göre gruplanır;
 * tedarikçisi atanmamış ürünler ayrı grupta gösterilir. Seçilen grup tek çağrıda
 * taslak satınalma siparişine dönüştürülebilir.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TedarikSiparisOneriService {

    private static final BigDecimal VARSAYILAN_KDV = new BigDecimal("20.00");

    private final StokRepository stokRepository;
    private final StokHareketRepository stokHareketRepository;
    private final SatinalmaSiparisKalemRepository siparisKalemRepository;
    private final CariHesapRepository cariHesapRepository;
    private final SatinalmaSiparisService satinalmaSiparisService;
    private final TenantChecker tenantChecker;

    @Value("${app.satin-alma.tedarik-suresi-gun:7}")
    private int varsayilanTedarikSuresi = 7;

    @Value("${app.satin-alma.guvenlik-gun:14}")
    private int varsayilanGuvenlikGun = 14;

    @Transactional(readOnly = true)
    public TedarikSiparisOneriDTO onerileriGetir(Long sirketId, Integer gunParam, Integer tedarikSuresiParam,
                                                  Integer guvenlikGunParam) {
        if (sirketId == null) {
            return TedarikSiparisOneriDTO.builder()
                    .gunSayisi(30).tedarikSuresiGun(varsayilanTedarikSuresi)
                    .guvenlikGun(varsayilanGuvenlikGun)
                    .toplamTahminiTutar(BigDecimal.ZERO).gruplar(List.of()).build();
        }
        int gun = sinirla(gunParam != null ? gunParam : 30, 7, 180);
        int tedarikSuresi = sinirla(tedarikSuresiParam != null ? tedarikSuresiParam : varsayilanTedarikSuresi, 1, 90);
        int guvenlikGun = sinirla(guvenlikGunParam != null ? guvenlikGunParam : varsayilanGuvenlikGun, 0, 90);

        Map<Long, BigDecimal> tuketimler = tuketimHaritasi(sirketId, gun);
        Map<Long, BigDecimal> acikSiparisler = acikSiparisHaritasi(sirketId);
        List<Stok> stoklar = stokRepository.findBySirketIdOrderByAd(sirketId);

        Map<Long, TedarikSiparisOneriDTO.Grup> gruplar = new LinkedHashMap<>();
        for (Stok s : stoklar) {
            if (s == null || s.getId() == null) continue;
            BigDecimal mevcut = nz(s.getMiktar());
            BigDecimal min = nz(s.getMinMiktar());
            BigDecimal sonCikis = tuketimler.getOrDefault(s.getId(), BigDecimal.ZERO);
            BigDecimal gunluk = gun > 0
                    ? sonCikis.divide(BigDecimal.valueOf(gun), 4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal acik = acikSiparisler.getOrDefault(s.getId(), BigDecimal.ZERO);
            BigDecimal oneri;
            if (gunluk.signum() > 0) {
                BigDecimal hedef = gunluk.multiply(BigDecimal.valueOf(tedarikSuresi + guvenlikGun));
                if (mevcut.add(acik).compareTo(hedef) >= 0 && mevcut.compareTo(min) > 0) continue;
                oneri = hedef.subtract(mevcut).subtract(acik).max(BigDecimal.ZERO);
                if (oneri.signum() <= 0) continue;
            } else if (s.getMinMiktar() != null && mevcut.compareTo(min) <= 0) {
                // Tüketim geçmişi yoksa eski davranış: kritik stokta minimumun iki katına tamamla.
                oneri = min.multiply(BigDecimal.valueOf(2)).subtract(mevcut).subtract(acik).max(BigDecimal.ZERO);
                if (oneri.signum() <= 0) continue;
            } else {
                continue;
            }
            BigDecimal miktar = oneri.setScale(0, RoundingMode.CEILING);
            if (miktar.signum() <= 0) continue;
            BigDecimal maliyet = maliyet(s);
            BigDecimal tahmini = miktar.multiply(maliyet).setScale(2, RoundingMode.HALF_UP);
            Long tedarikciId = s.getTedarikciId();
            TedarikSiparisOneriDTO.Grup grup = gruplar.computeIfAbsent(
                    tedarikciId != null ? tedarikciId : -1L,
                    k -> TedarikSiparisOneriDTO.Grup.builder()
                            .tedarikciId(tedarikciId)
                            .tedarikciAtanmamis(tedarikciId == null)
                            .kalemler(new ArrayList<>())
                            .tahminiTutar(BigDecimal.ZERO).build());
            grup.getKalemler().add(TedarikSiparisOneriDTO.Kalem.builder()
                    .stokId(s.getId()).stokKodu(s.getStokKodu()).ad(s.getAd())
                    .birim(s.getBirim() != null ? s.getBirim() : "Adet")
                    .mevcut(mevcut).minMiktar(min).gunlukTuketim(gunluk)
                    .tedarikSuresiGun(tedarikSuresi).acikSiparis(acik)
                    .oneriMiktar(miktar).birimMaliyet(maliyet).tahminiTutar(tahmini)
                    .tedarikciId(tedarikciId).build());
            grup.setUrunSayisi(grup.getKalemler().size());
            grup.setTahminiTutar(grup.getTahminiTutar().add(tahmini));
        }
        // Tedarikçi adlarını toplu çek; atanmamış grup en sonda kalsın.
        List<Long> tedarikciIdleri = gruplar.keySet().stream().filter(id -> id != null && id > 0).toList();
        Map<Long, CariHesap> cariler = new HashMap<>();
        if (!tedarikciIdleri.isEmpty()) {
            cariHesapRepository.findAllById(tedarikciIdleri).forEach(c -> cariler.put(c.getId(), c));
        }
        List<TedarikSiparisOneriDTO.Grup> sirali = new ArrayList<>();
        BigDecimal toplam = BigDecimal.ZERO;
        for (TedarikSiparisOneriDTO.Grup g : gruplar.values()) {
            if (g.getTedarikciId() != null) {
                CariHesap c = cariler.get(g.getTedarikciId());
                g.setTedarikciAd(c != null ? c.getAd() : null);
            }
            toplam = toplam.add(g.getTahminiTutar());
            sirali.add(g);
        }
        sirali.sort((a, b) -> {
            if (a.isTedarikciAtanmamis() != b.isTedarikciAtanmamis()) return a.isTedarikciAtanmamis() ? 1 : -1;
            return String.valueOf(a.getTedarikciAd()).compareToIgnoreCase(String.valueOf(b.getTedarikciAd()));
        });
        return TedarikSiparisOneriDTO.builder()
                .gunSayisi(gun).tedarikSuresiGun(tedarikSuresi).guvenlikGun(guvenlikGun)
                .toplamTahminiTutar(toplam)
                .gruplar(sirali).build();
    }

    @Transactional
    public SatinalmaSiparisDTO taslakOlustur(TedarikSiparisOneriDTO.TaslakIstek istek, Long sirketId) {
        if (istek == null || istek.getTedarikciId() == null) {
            throw new BusinessException("Taslak sipariş için tedarikçi seçilmelidir");
        }
        if (istek.getKalemler() == null || istek.getKalemler().isEmpty()) {
            throw new BusinessException("Taslak siparişe en az bir kalem eklenmelidir");
        }
        CariHesap tedarikci = cariHesapRepository.findById(istek.getTedarikciId())
                .orElseThrow(() -> new ResourceNotFoundException("Tedarikçi", istek.getTedarikciId()));
        tenantChecker.check(tedarikci.getSirketId(), "Tedarikçi");
        if (sirketId != null && tedarikci.getSirketId() != null && !sirketId.equals(tedarikci.getSirketId())) {
            throw new ResourceNotFoundException("Tedarikçi bu şirkete ait değil");
        }
        List<SatinalmaSiparisKalemDTO> kalemler = new ArrayList<>();
        for (TedarikSiparisOneriDTO.TaslakKalem k : istek.getKalemler()) {
            if (k == null || k.getStokId() == null) throw new BusinessException("Kalemde ürün seçilmelidir");
            if (k.getMiktar() == null || k.getMiktar().signum() <= 0) {
                throw new BusinessException("Kalem miktarı 0'dan büyük olmalıdır");
            }
            Stok stok = stokRepository.findById(k.getStokId())
                    .orElseThrow(() -> new ResourceNotFoundException("Stok", k.getStokId()));
            if (sirketId != null && stok.getSirketId() != null && !sirketId.equals(stok.getSirketId())) {
                throw new ResourceNotFoundException("Stok bu şirkete ait değil");
            }
            BigDecimal fiyat = k.getBirimFiyat() != null ? k.getBirimFiyat() : maliyet(stok);
            BigDecimal kdv = k.getKdvOrani() != null ? k.getKdvOrani()
                    : (stok.getKdvOrani() != null ? stok.getKdvOrani() : VARSAYILAN_KDV);
            BigDecimal tutar = k.getMiktar().multiply(fiyat).multiply(BigDecimal.ONE.add(
                    kdv.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP))).setScale(2, RoundingMode.HALF_UP);
            kalemler.add(SatinalmaSiparisKalemDTO.builder()
                    .stokId(stok.getId()).stokAdi(stok.getAd()).aciklama(stok.getAd())
                    .miktar(k.getMiktar()).birim(stok.getBirim() != null ? stok.getBirim() : "Adet")
                    .birimFiyat(fiyat).kdvOrani(kdv).tutar(tutar).build());
        }
        String aciklama = istek.getAciklama() != null && !istek.getAciklama().isBlank()
                ? istek.getAciklama() : "Otomatik sipariş önerisinden oluşturuldu";
        SatinalmaSiparisDTO dto = SatinalmaSiparisDTO.builder()
                .tarih(LocalDate.now())
                .cariHesapId(tedarikci.getId())
                .durum("TASLAK")
                .aciklama(aciklama)
                .kalemler(kalemler)
                .build();
        SatinalmaSiparisDTO olusan = satinalmaSiparisService.olustur(dto, sirketId);
        log.info("Sipariş önerisinden taslak satınalma siparişi oluşturuldu: {} (tedarikçi {})",
                olusan.getSiparisNo(), tedarikci.getId());
        return olusan;
    }

    private Map<Long, BigDecimal> tuketimHaritasi(Long sirketId, int gun) {
        LocalDate bas = LocalDate.now().minusDays(gun - 1L);
        List<Map<String, Object>> satirlar = stokHareketRepository.sonCikisToplamlari(sirketId, bas);
        Map<Long, BigDecimal> harita = new HashMap<>();
        if (satirlar == null) return harita;
        for (Map<String, Object> satir : satirlar) {
            if (satir == null) continue;
            Object id = satir.get("stokId");
            Object toplam = satir.get("toplam");
            if (id instanceof Number n && toplam instanceof Number t) {
                harita.put(n.longValue(), BigDecimal.valueOf(t.doubleValue()));
            }
        }
        return harita;
    }

    private Map<Long, BigDecimal> acikSiparisHaritasi(Long sirketId) {
        Map<Long, BigDecimal> harita = new HashMap<>();
        List<Object[]> satirlar = siparisKalemRepository.acikSiparisMiktarlari(sirketId);
        if (satirlar == null) return harita;
        for (Object[] s : satirlar) {
            if (s == null || s.length < 2 || !(s[0] instanceof Number id)) continue;
            Object miktar = s[1];
            BigDecimal v = miktar instanceof BigDecimal b ? b
                    : (miktar instanceof Number n ? BigDecimal.valueOf(n.doubleValue()) : BigDecimal.ZERO);
            harita.put(id.longValue(), v);
        }
        return harita;
    }

    private BigDecimal maliyet(Stok s) {
        if (s.getOrtalamaMaliyet() != null && s.getOrtalamaMaliyet().signum() > 0) return s.getOrtalamaMaliyet();
        if (s.getTedarikciFiyat() != null && s.getTedarikciFiyat().signum() > 0) return s.getTedarikciFiyat();
        return nz(s.getFiyat());
    }

    private static int sinirla(int deger, int alt, int ust) {
        return Math.max(alt, Math.min(ust, deger));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
