package com.raspel.erp.config.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.sistem.VeriDegisikligi;
import org.hibernate.event.spi.PostDeleteEvent;
import org.hibernate.event.spi.PostDeleteEventListener;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostInsertEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostUpdateEventListener;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.persister.entity.EntityPersister;
import org.slf4j.MDC;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Tum is entity'lerindeki INSERT/UPDATE/DELETE islemlerini alan bazli diff ile
 * sistem.veri_degisikligi tablosuna yazar. Log/teknik tablolar disarida tutulur;
 * kayitlar transaction commit olduktan sonra yazilir.
 */
public class AuditChangeListener implements PostInsertEventListener, PostUpdateEventListener, PostDeleteEventListener {

    private static final Set<String> HARIC = Set.of(
            "AuditLog", "VeriDegisikligi", "HataLog", "HataGrubu", "Cihaz", "KullaniciOturumu",
            "ErisimKaydi", "SaglikSnapshot", "YedekKaydi", "SurumGecmisi", "Bildirim", "PushAbonelik",
            "SohbetGenelOkuma", "SifreSifirlaToken", "ApiToken");
    private static final Set<String> HASSAS = Set.of(
            "password", "sifre", "secret", "apikey", "api_key", "token", "twostepsecret",
            "twofactorsecret", "two_factor_secret", "sifrehash", "passwordhash", "tokenversion");

    @Override
    public void onPostInsert(PostInsertEvent event) {
        kaydet(event.getEntity(), event.getId(), event.getPersister(), event.getState(), null, "INSERT", event.getSession().getFactory());
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        kaydet(event.getEntity(), event.getId(), event.getPersister(), event.getState(), event.getOldState(), "UPDATE", event.getSession().getFactory());
    }

    @Override
    public void onPostDelete(PostDeleteEvent event) {
        kaydet(event.getEntity(), event.getId(), event.getPersister(), null, event.getDeletedState(), "DELETE", event.getSession().getFactory());
    }

    @Override
    public boolean requiresPostCommitHandling(EntityPersister persister) {
        return false;
    }

    private void kaydet(Object entity, Object id, EntityPersister persister, Object[] yeniState, Object[] eskiState, String islem, SessionFactoryImplementor factory) {
        try {
            if (entity == null || persister == null) return;
            String tur = entity.getClass().getSimpleName();
            if (tur.contains("$") || HARIC.contains(tur)) return;
            String[] propNames = persister.getPropertyNames();
            Map<String, Object> eskiMap = new LinkedHashMap<>();
            Map<String, Object> yeniMap = new LinkedHashMap<>();
            List<String> degisenler = new ArrayList<>();
            int len = propNames.length;
            for (int i = 0; i < len; i++) {
                String ad = propNames[i];
                Object eski = eskiState != null && i < eskiState.length ? eskiState[i] : null;
                Object yeni = yeniState != null && i < yeniState.length ? yeniState[i] : null;
                if (atla(eski) && atla(yeni)) continue;
                if (atlaValue(eski)) eski = null;
                if (atlaValue(yeni)) yeni = null;
                if ("UPDATE".equals(islem)) {
                    if (Objects.equals(eski, yeni)) continue;
                    eskiMap.put(ad, maskele(ad, eski));
                    yeniMap.put(ad, maskele(ad, yeni));
                    degisenler.add(ad);
                } else if ("INSERT".equals(islem)) {
                    if (yeni == null) continue;
                    yeniMap.put(ad, maskele(ad, yeni));
                    degisenler.add(ad);
                } else {
                    if (eski == null) continue;
                    eskiMap.put(ad, maskele(ad, eski));
                    degisenler.add(ad);
                }
            }
            if ("UPDATE".equals(islem) && degisenler.isEmpty()) return;
            Long sirketId = longMdc("sirketId");
            if (sirketId == null) {
                Object val = yeniMap.get("sirketId");
                if (val == null) val = eskiMap.get("sirketId");
                if (val != null) {
                    try { sirketId = Long.parseLong(String.valueOf(val)); } catch (Exception ignored) {}
                }
            }
            Long kullaniciId = longMdc("kullaniciId");
            String correlationId = MDC.get("correlationId");
            if (correlationId == null) correlationId = MDC.get("traceId");
            String kaynak = "JOB";
            try {
                if (RequestContextHolder.getRequestAttributes() != null) kaynak = "API";
            } catch (Exception ignored) {}
            ObjectMapper om = AuditChangeBridge.objectMapper();
            String eskiJson = eskiMap.isEmpty() ? null : (om != null ? om.writeValueAsString(eskiMap) : eskiMap.toString());
            String yeniJson = yeniMap.isEmpty() ? null : (om != null ? om.writeValueAsString(yeniMap) : yeniMap.toString());
            String degisenJson = degisenler.isEmpty() ? null : (om != null ? om.writeValueAsString(degisenler) : degisenler.toString());
            VeriDegisikligi kayit = VeriDegisikligi.builder()
                    .sirketId(sirketId).kullaniciId(kullaniciId).correlationId(correlationId)
                    .varlikTuru(tur).varlikId(id != null ? String.valueOf(id) : null)
                    .tabloAdi(tabloAdi(entity, tur)).islem(islem)
                    .eskiDeger(eskiJson).yeniDeger(yeniJson).degisenAlanlar(degisenJson)
                    .kaynak(kaynak).olusturmaTarihi(LocalDateTime.now()).build();
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { AuditChangeBridge.write(kayit, factory); }
                });
            } else {
                AuditChangeBridge.write(kayit, factory);
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(AuditChangeListener.class)
                    .warn("Degisiklik izi olusturulamadi: {}", e.getMessage());
        }
    }

    private static String tabloAdi(Object entity, String yedek) {
        try {
            jakarta.persistence.Table t = entity.getClass().getAnnotation(jakarta.persistence.Table.class);
            if (t != null && t.name() != null && !t.name().isBlank()) return t.name();
        } catch (Exception ignored) {}
        return yedek;
    }

    private static boolean atla(Object v) {
        if (v == null) return false;
        if (v instanceof Collection<?> || v instanceof Map<?, ?>) return true;
        Class<?> c = v.getClass();
        if (c.getName().startsWith("com.raspel.erp.entity.")) return true;
        return org.hibernate.proxy.HibernateProxy.class.isAssignableFrom(c);
    }

    private static boolean atlaValue(Object v) {
        return atla(v);
    }

    private static Object maskele(String alan, Object deger) {
        if (deger == null) return null;
        if (alan != null && HASSAS.contains(alan.toLowerCase(Locale.ROOT))) return "***";
        if (deger instanceof Boolean || deger instanceof Number || deger instanceof String) return deger;
        if (deger instanceof Enum<?> e) return e.name();
        if (deger instanceof LocalDateTime dt) return dt.toString();
        if (deger instanceof java.time.LocalDate d) return d.toString();
        if (deger instanceof java.time.Instant i) return i.toString();
        if (deger instanceof byte[] b) return "[binary:" + b.length + "]";
        return String.valueOf(deger);
    }

    private static Long longMdc(String key) {
        try {
            String v = MDC.get(key);
            return v == null || v.isBlank() ? null : Long.parseLong(v.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
