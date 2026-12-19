package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AiConfigDTO;
import com.raspel.erp.dto.sistem.NakitAkisiProjeksiyonDTO;
import com.raspel.erp.dto.sistem.NakitAkisiSenaryoIstek;
import com.raspel.erp.dto.sistem.NakitAkisiSenaryoSonucDTO;
import com.raspel.erp.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nakit akışı senaryo motoru.
 *
 * <p>Tüm sayısal hesaplar sunucuda deterministik yapılır: baz projeksiyon
 * ({@link RaporService#nakitAkisiProjeksiyonu}) alınır; satış değişimi, tahsilat
 * oranı/vadesi, ödeme ertelemesi, ek gider ve yatırım şokları günlük akışa
 * uygulanır. LLM yalnızca hesaplanan özet sayıları yorumlar; sayı üretmez.
 * Maliyet/kontrol katmanı ({@link AiMaliyetKontrolService}) bütçeyi yönetir,
 * bütçe yoksa kural tabanlı Türkçe yorum döner.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NakitAkisiSenaryoService {

    private static final BigDecimal YUZ = BigDecimal.valueOf(100);
    private static final BigDecimal OTUZ = BigDecimal.valueOf(30);

    private final RaporService raporService;
    private final AiConfigService aiConfigService;
    private final LlmClientService llmClientService;
    private final AiMaliyetKontrolService aiMaliyetKontrolService;
    private final SohbetHizSiniri hizSiniri;

    public NakitAkisiSenaryoSonucDTO hesapla(Long sirketId, Long kullaniciId, NakitAkisiSenaryoIstek istek) {
        if (sirketId == null) throw new BusinessException("Şirket bağlamı bulunamadı");
        hizSiniri.kontrolEt("nakit-senaryo:" + kullaniciId, 10, 60_000,
                "Çok sık senaryo hesapladınız, lütfen bir dakika bekleyin.");

        int gun = istek != null && istek.getGunSayisi() != null
                ? Math.max(7, Math.min(180, istek.getGunSayisi())) : 60;
        BigDecimal satisDegisim = nz(istek != null ? istek.getSatisDegisimYuzde() : null).max(BigDecimal.valueOf(-90)).min(BigDecimal.valueOf(200));
        int tahsilatVade = istek != null && istek.getTahsilatVadesiGun() != null
                ? Math.max(0, Math.min(90, istek.getTahsilatVadesiGun())) : 0;
        BigDecimal tahsilatOrani = istek != null && istek.getTahsilatOrani() != null
                ? istek.getTahsilatOrani().max(BigDecimal.ZERO).min(YUZ) : YUZ;
        int odemeErteleme = istek != null && istek.getOdemeErtelemeGun() != null
                ? Math.max(0, Math.min(90, istek.getOdemeErtelemeGun())) : 0;
        BigDecimal ekAylikGider = nz(istek != null ? istek.getEkAylikGider() : null).max(BigDecimal.ZERO);
        BigDecimal tekSeferlikYatirim = nz(istek != null ? istek.getTekSeferlikYatirim() : null).max(BigDecimal.ZERO);
        boolean aiYorum = istek == null || istek.getAiYorum() == null || istek.getAiYorum();

        NakitAkisiProjeksiyonDTO baz = raporService.nakitAkisiProjeksiyonu(gun, sirketId);
        if (baz == null) {
            baz = NakitAkisiProjeksiyonDTO.builder()
                    .baslangicBakiyesi(BigDecimal.ZERO)
                    .toplamBeklenenGiris(BigDecimal.ZERO)
                    .toplamBeklenenCikis(BigDecimal.ZERO)
                    .tahminiBitisBakiyesi(BigDecimal.ZERO)
                    .projeksiyonGunu(gun)
                    .gunlukAkis(List.of())
                    .build();
        }
        List<NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO> bazAkis = baz.getGunlukAkis() != null
                ? baz.getGunlukAkis() : List.of();
        int gunSayisi = Math.max(gun, !bazAkis.isEmpty()
                ? (int) java.time.temporal.ChronoUnit.DAYS.between(bazAkis.get(0).getTarih(), bazAkis.get(bazAkis.size() - 1).getTarih())
                : 0);
        int gunlukAdet = Math.max(gunSayisi, 0) + 1;

        BigDecimal girisCarpan = BigDecimal.ONE.add(satisDegisim.divide(YUZ, 8, RoundingMode.HALF_UP))
                .multiply(tahsilatOrani.divide(YUZ, 8, RoundingMode.HALF_UP));
        BigDecimal gunlukEkGider = ekAylikGider.signum() > 0
                ? ekAylikGider.divide(OTUZ, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        BigDecimal[] girisDizi = new BigDecimal[gunlukAdet];
        BigDecimal[] cikisDizi = new BigDecimal[gunlukAdet];
        java.util.Arrays.fill(girisDizi, BigDecimal.ZERO);
        java.util.Arrays.fill(cikisDizi, BigDecimal.ZERO);
        LocalDate bugun = bazAkis.isEmpty() ? LocalDate.now() : bazAkis.get(0).getTarih();

        for (int i = 0; i < bazAkis.size() && i < gunlukAdet; i++) {
            NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO e = bazAkis.get(i);
            BigDecimal g = nz(e.getBeklenenGiris()).multiply(girisCarpan).setScale(2, RoundingMode.HALF_UP);
            BigDecimal c = nz(e.getBeklenenCikis()).add(gunlukEkGider).setScale(2, RoundingMode.HALF_UP);
            if (i == 0) c = c.add(tekSeferlikYatirim).setScale(2, RoundingMode.HALF_UP);
            int girisHedef = i + tahsilatVade;
            if (g.signum() > 0 && girisHedef < gunlukAdet) {
                girisDizi[girisHedef] = girisDizi[girisHedef].add(g).setScale(2, RoundingMode.HALF_UP);
            }
            int cikisHedef = i + odemeErteleme;
            if (c.signum() > 0 && cikisHedef < gunlukAdet) {
                cikisDizi[cikisHedef] = cikisDizi[cikisHedef].add(c).setScale(2, RoundingMode.HALF_UP);
            }
        }

        BigDecimal baslangic = nz(baz.getBaslangicBakiyesi());
        BigDecimal kumulatif = baslangic;
        BigDecimal toplamGiris = BigDecimal.ZERO;
        BigDecimal toplamCikis = BigDecimal.ZERO;
        BigDecimal minBakiye = baslangic;
        LocalDate minTarih = bugun;
        int negatifGun = 0;
        List<NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO> senaryoAkis = new ArrayList<>();
        for (int i = 0; i < gunlukAdet; i++) {
            LocalDate tarih = bugun.plusDays(i);
            BigDecimal g = girisDizi[i];
            BigDecimal c = cikisDizi[i];
            BigDecimal net = g.subtract(c).setScale(2, RoundingMode.HALF_UP);
            kumulatif = kumulatif.add(net).setScale(2, RoundingMode.HALF_UP);
            toplamGiris = toplamGiris.add(g);
            toplamCikis = toplamCikis.add(c);
            if (kumulatif.compareTo(minBakiye) < 0) {
                minBakiye = kumulatif;
                minTarih = tarih;
            }
            if (kumulatif.signum() < 0) negatifGun++;
            senaryoAkis.add(NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO.builder()
                    .tarih(tarih)
                    .beklenenGiris(g).beklenenCikis(c).netAkis(net)
                    .kumulatifBakiye(kumulatif)
                    .aciklama(g.signum() > 0 || c.signum() > 0 ? "Senaryo akışı" : "Rutin dönem")
                    .build());
        }
        BigDecimal senaryoBitis = kumulatif;
        BigDecimal bazMin = baslangic;
        for (NakitAkisiProjeksiyonDTO.GunlukProjeksiyonDTO e : bazAkis) {
            BigDecimal k = nz(e.getKumulatifBakiye());
            if (k.compareTo(bazMin) < 0) bazMin = k;
        }
        BigDecimal bazBitis = nz(baz.getTahminiBitisBakiyesi());
        BigDecimal netEtki = senaryoBitis.subtract(bazBitis).setScale(2, RoundingMode.HALF_UP);

        List<String> uyarilar = new ArrayList<>();
        if (negatifGun > 0) {
            uyarilar.add("Senaryoda " + negatifGun + " günde nakit bakiyesi negatif: en düşük "
                    + para(minBakiye) + " (" + minTarih + ").");
        }
        if (bazMin.signum() < 0 && minBakiye.compareTo(bazMin) >= 0) {
            uyarilar.add("Baz projeksiyonda da nakit açığı bulunuyor; senaryo açığı derinleştirmiyor.");
        }
        if (satisDegisim.signum() < 0) {
            uyarilar.add("Satış varsayımı %" + satisDegisim.stripTrailingZeros().toPlainString()
                    + " değiştirildi; tahsilat oranı %" + tahsilatOrani.stripTrailingZeros().toPlainString() + ".");
        }
        if (ekAylikGider.signum() > 0) {
            uyarilar.add("Aylık ek gider " + para(ekAylikGider) + " olarak eklendi.");
        }
        if (tekSeferlikYatirim.signum() > 0) {
            uyarilar.add("İlk güne " + para(tekSeferlikYatirim) + " tek seferlik yatırım çıkışı eklendi.");
        }

        String aiMetin = null;
        String yorumKaynagi = "YOK";
        BigDecimal tahminiMaliyet = null;
        String maliyetUyarisi = null;
        if (aiYorum) {
            String ozetMetin = senaryoOzeti(gun, baslangic, toplamGiris, toplamCikis, senaryoBitis,
                    bazBitis, minBakiye, minTarih, negatifGun, netEtki, uyarilar);
            boolean izinli = true;
            try {
                AiConfigDTO aiConfig = aiConfigService.getConfig(sirketId);
                if (aiConfig != null && Boolean.TRUE.equals(aiConfig.getAktif())
                        && !"YAPILANDIRILMADI".equals(aiConfig.getDurum())) {
                    if (aiMaliyetKontrolService != null) {
                        try {
                            aiMaliyetKontrolService.kontrolEt(sirketId, kullaniciId, "NAKIT_AKISI_SENARYO");
                        } catch (BusinessException be) {
                            izinli = false;
                            maliyetUyarisi = be.getMessage();
                        }
                    }
                    if (izinli) {
                        String apiKey = aiConfigService.getDecryptedKey(sirketId);
                        String sistem = "Sen bir CFO asistanısın. Yalnızca verilen nakit akışı senaryo "
                                + "özetindeki sayıları kullanarak Türkçe, 3 cümleyi geçmeyen, net bir yorum yaz. "
                                + "Yeni sayı veya rakam uydurma, yatırım tavsiyesi verme. Belirsizlikleri belirt.";
                        try {
                            String yanit = llmClientService.sendQuery(aiConfig.getProvider(), aiConfig.getModel(),
                                    apiKey, sistem, ozetMetin);
                            aiMetin = yanit;
                            yorumKaynagi = "LLM";
                            if (aiMaliyetKontrolService != null) {
                                tahminiMaliyet = aiMaliyetKontrolService.kaydet(sirketId, kullaniciId,
                                        "NAKIT_AKISI_SENARYO", aiConfig.getModel(), sistem + ozetMetin,
                                        yanit != null ? yanit : "", true, "Nakit akışı senaryo yorumu");
                            }
                        } catch (Exception e) {
                            log.warn("Nakit akışı senaryo AI yorumu alınamadı, kural tabanlı yoruma düşüldü: {}", e.getMessage());
                            if (aiMaliyetKontrolService != null) {
                                aiMaliyetKontrolService.kaydet(sirketId, kullaniciId, "NAKIT_AKISI_SENARYO",
                                        aiConfig.getModel(), sistem + ozetMetin, "", false, "LLM yorum hatası");
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Nakit akışı senaryo AI yapılandırması okunamadı: {}", e.getMessage());
            }
            if (aiMetin == null || aiMetin.isBlank()) {
                aiMetin = kuralYorum(gun, baslangic, toplamGiris, toplamCikis, senaryoBitis, minBakiye,
                        minTarih, negatifGun, netEtki, uyarilar);
                yorumKaynagi = "KURAL";
            }
        }

        return NakitAkisiSenaryoSonucDTO.builder()
                .gunSayisi(gun)
                .baslangicBakiyesi(baslangic)
                .bazToplamGiris(nz(baz.getToplamBeklenenGiris()))
                .bazToplamCikis(nz(baz.getToplamBeklenenCikis()))
                .bazBitisBakiyesi(bazBitis)
                .senaryoToplamGiris(toplamGiris)
                .senaryoToplamCikis(toplamCikis)
                .senaryoBitisBakiyesi(senaryoBitis)
                .bazMinimumBakiye(bazMin)
                .senaryoMinimumBakiye(minBakiye)
                .senaryoMinimumTarihi(minTarih)
                .senaryoNegatifGunSayisi(negatifGun)
                .netEtki(netEtki)
                .uyarilar(uyarilar)
                .gunlukAkis(senaryoAkis)
                .aiYorum(aiMetin)
                .yorumKaynagi(yorumKaynagi)
                .tahminiMaliyet(tahminiMaliyet)
                .maliyetUyarisi(maliyetUyarisi)
                .build();
    }

    private String senaryoOzeti(int gun, BigDecimal baslangic, BigDecimal giris, BigDecimal cikis,
                                BigDecimal bitis, BigDecimal bazBitis, BigDecimal min, LocalDate minTarih,
                                int negatifGun, BigDecimal netEtki, List<String> uyarilar) {
        StringBuilder sb = new StringBuilder();
        sb.append("Projeksiyon: ").append(gun).append(" gün\n");
        sb.append("Başlangıç bakiyesi: ").append(para(baslangic)).append("\n");
        sb.append("Senaryo toplam giriş: ").append(para(giris)).append("\n");
        sb.append("Senaryo toplam çıkış: ").append(para(cikis)).append("\n");
        sb.append("Senaryo bitiş bakiyesi: ").append(para(bitis)).append("\n");
        sb.append("Baz bitiş bakiyesi: ").append(para(bazBitis)).append("\n");
        sb.append("Net etki: ").append(para(netEtki)).append("\n");
        sb.append("En düşük bakiye: ").append(para(min)).append(" (").append(minTarih).append(")\n");
        sb.append("Negatif gün sayısı: ").append(negatifGun).append("\n");
        if (!uyarilar.isEmpty()) sb.append("Uyarılar: ").append(String.join(" ", uyarilar));
        return sb.toString();
    }

    private String kuralYorum(int gun, BigDecimal baslangic, BigDecimal giris, BigDecimal cikis,
                              BigDecimal bitis, BigDecimal min, LocalDate minTarih, int negatifGun,
                              BigDecimal netEtki, List<String> uyarilar) {
        StringBuilder sb = new StringBuilder();
        sb.append(gun).append(" günlük senaryoda toplam giriş ").append(para(giris))
                .append(", toplam çıkış ").append(para(cikis))
                .append(" ve bitiş bakiyesi ").append(para(bitis))
                .append(" olarak hesaplandı (baz senaryoya göre net etki ").append(para(netEtki)).append("). ");
        if (negatifGun > 0) {
            sb.append("En düşük bakiye ").append(para(min)).append(" ile ").append(minTarih)
                    .append(" tarihinde; ").append(negatifGun).append(" günde nakit açığı oluşuyor. ");
        } else {
            sb.append("Projeksiyon boyunca nakit bakiyesi negatif değil; en düşük bakiye ")
                    .append(para(min)).append(". ");
        }
        if (!uyarilar.isEmpty()) sb.append(uyarilar.get(0));
        return sb.toString().trim();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String para(BigDecimal v) {
        return String.format(Locale.forLanguageTag("tr-TR"), "%,.2f TL", nz(v));
    }
}
