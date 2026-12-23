package com.raspel.erp.config;

import com.raspel.erp.config.security.JwtUtil;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.SohbetOdaUyeRepository;
import com.raspel.erp.service.sistem.AktifOturumService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public class JwtChannelInterceptor implements ChannelInterceptor {

    /**
     * Şirket bazlı yayın kanalları: bildirimler ve anasayfa (dashboard).
     * Abone olunan şirket id'si oturumun şirketiyle eşleşmek zorundadır.
     */
    private static final Pattern SIRKET_TOPIC_PATTERN =
            Pattern.compile("^/topic/(bildirimler|dashboard)/(\\d+)$");

    /**
     * Genel sohbet kanalı: mesaj, silme, rozet ve oda-silme olayları (Y4).
     * Path'teki şirket id'si oturumun şirketiyle eşleşmek zorundadır.
     */
    private static final Pattern SOHBET_GENEL_PATTERN =
            Pattern.compile("^/topic/sohbet/(\\d+)(?:/(sil|rozet|oda-sil|okundu))?$");

    /**
     * Oda kanalları: mesaj, silme ve yazıyor. Şirket VE oda üyeliği doğrulanır.
     */
    private static final Pattern ODA_TOPIC_PATTERN =
            Pattern.compile("^/topic/sohbet/oda/(\\d+)/(\\d+)(?:/(sil|yaziyor|sabitleme|okundu))?$");

    /** Broker yalnızca bu önek altında yayın yapar. */
    private static final String TOPIC_ONEK = "/topic/";

    private final JwtUtil jwtUtil;
    private final KullaniciRepository kullaniciRepository;
    private final AktifOturumService aktifOturumService;
    private final SohbetOdaUyeRepository sohbetOdaUyeRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            @SuppressWarnings("unchecked")
            Map<String, Object> sessionAttrs = (Map<String, Object>) accessor.getSessionAttributes();
            String token = sessionAttrs != null ? (String) sessionAttrs.get("token") : null;
            if (token == null || !jwtUtil.validateToken(token)) {
                throw new MessageDeliveryException("Kimlik doğrulama gerekli");
            }
            // İptal edilmiş oturumlar WebSocket'te de geçersizdir.
            if (aktifOturumService.iptalEdilmis(jwtUtil.getJtiFromToken(token))) {
                throw new MessageDeliveryException("Oturum sonlandırılmış");
            }
            String username = jwtUtil.getUsernameFromToken(token);
            Kullanici k = kullaniciRepository.findByUsername(username).orElse(null);
            if (k == null || !Boolean.TRUE.equals(k.getActive())) {
                throw new MessageDeliveryException("Kullanıcı aktif değil");
            }
            // "En son giris kazanir": gecersiz (eski) oturumla WS baglantisi kurulamaz.
            if (!aktifOturumService.aktifOturumMu(k.getId(), jwtUtil.getJtiFromToken(token))) {
                throw new MessageDeliveryException("Bu oturum başka bir cihazda sona erdi");
            }
            // Parola değişiminde tokenVersion artar; eski token ile WS bağlantısı kurulamaz.
            Long tokenVersion = jwtUtil.getTokenVersionFromToken(token);
            long dbVersion = k.getTokenVersion() != null ? k.getTokenVersion() : 0L;
            if (tokenVersion != null && tokenVersion.longValue() != dbVersion) {
                throw new MessageDeliveryException("Oturum geçersiz");
            }
            Long sirketId = jwtUtil.getSirketIdFromToken(token);
            // Token'daki şirket, kullanıcının şirketiyle uyuşmalıdır (ADMIN firma değiştirebilir).
            if (sirketId == null || (k.getSirketId() != null && !"ADMIN".equals(k.getRole())
                    && !sirketId.equals(k.getSirketId()))) {
                throw new MessageDeliveryException("Şirket bilgisi geçersiz");
            }
            accessor.setUser(() -> username);
            if (sessionAttrs != null) {
                sessionAttrs.put("sirketId", sirketId);
                // Faz 3.1: oda üyeliği doğrulaması için kullanıcı id'si oturuma konur.
                sessionAttrs.put("kullaniciId", k.getId());
            }
            return message;
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            String destination = accessor.getDestination();
            // Y4: Eksik hedef reddedilir; default-allow yerine default-deny uygulanır.
            if (destination == null || destination.isBlank()) {
                throw new MessageDeliveryException("Abonelik hedefi belirtilmedi");
            }
            // Broker yalnızca /topic üzerinde yayın yapar. /user/** gibi kişisel
            // Spring kanalları bu doğrulamanın kapsamı dışındadır.
            if (!destination.startsWith(TOPIC_ONEK)) {
                return message;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> sessionAttrs = (Map<String, Object>) accessor.getSessionAttributes();
            Long oturumSirketId = sessionAttrs != null ? (Long) sessionAttrs.get("sirketId") : null;
            Long kullaniciId = sessionAttrs != null ? (Long) sessionAttrs.get("kullaniciId") : null;

            Matcher sirketM = SIRKET_TOPIC_PATTERN.matcher(destination);
            if (sirketM.matches()) {
                sirketDogrula(oturumSirketId, Long.valueOf(sirketM.group(2)),
                        "Bu sirkete ait kanala abone olma yetkiniz yok");
                return message;
            }

            // Genel sohbet kanalı (mesaj + silme + rozet + oda-sil).
            Matcher sohbetM = SOHBET_GENEL_PATTERN.matcher(destination);
            if (sohbetM.matches()) {
                sirketDogrula(oturumSirketId, Long.valueOf(sohbetM.group(1)),
                        "Bu sirkete ait kanala abone olma yetkiniz yok");
                return message;
            }

            // Oda kanalları: mesaj + sil + yazıyor. Şirket VE oda üyeliği doğrulanır.
            Matcher odaM = ODA_TOPIC_PATTERN.matcher(destination);
            if (odaM.matches()) {
                Long odaId = Long.valueOf(odaM.group(2));
                sirketDogrula(oturumSirketId, Long.valueOf(odaM.group(1)),
                        "Bu sohbet odasına abone olma yetkiniz yok");
                // Üyelik zorunlu: aynı şirkette olup odaya üye olmayan biri dinleyemez.
                if (kullaniciId == null
                        || !sohbetOdaUyeRepository.existsByOdaIdAndKullaniciId(odaId, kullaniciId)) {
                    throw new MessageDeliveryException("Bu sohbet odasının üyesi değilsiniz");
                }
                return message;
            }

            // Y4: Tanımlı olmayan /topic hedefleri reddedilir (default-deny).
            throw new MessageDeliveryException("Bu kanala abone olma yetkiniz yok");
        }
        return message;
    }

    /** Path'teki şirket id'si oturumun şirketiyle eşleşmeli (anonim oturum dahil reddedilir). */
    private void sirketDogrula(Long oturumSirketId, Long hedefSirketId, String mesaj) {
        if (oturumSirketId == null || !oturumSirketId.equals(hedefSirketId)) {
            throw new MessageDeliveryException(mesaj);
        }
    }
}
