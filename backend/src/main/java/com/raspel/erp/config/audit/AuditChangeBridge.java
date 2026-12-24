package com.raspel.erp.config.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.sistem.VeriDegisikligi;
import org.hibernate.engine.jdbc.connections.spi.JdbcConnectionAccess;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;

/**
 * Hibernate event listener'inin ObjectMapper ve JDBC erişimini kullanmasını sağlar.
 * JDBC bağlantısı her yazımda ilgili SessionFactory'nin bağlantı havuzundan alınır;
 * statik JdbcTemplate kullanılmaz (çoklu test context'lerinde stale bağlantı sorununu önler).
 */
@Component
public class AuditChangeBridge {
    private static volatile ObjectMapper objectMapper;

    public AuditChangeBridge(ObjectMapper objectMapper) {
        AuditChangeBridge.objectMapper = objectMapper;
    }

    public static ObjectMapper objectMapper() { return objectMapper; }

    public static void write(VeriDegisikligi v, SessionFactoryImplementor factory) {
        if (factory == null || v == null) return;
        String sql = "INSERT INTO sistem.veri_degisikligi " +
                "(sirket_id, kullanici_id, correlation_id, varlik_turu, varlik_id, tablo_adi, islem, " +
                "eski_deger, yeni_deger, degisen_alanlar, kaynak, olusturma_tarihi) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        Connection conn = null;
        JdbcConnectionAccess access = null;
        try {
            access = factory.getJdbcServices().getBootstrapJdbcConnectionAccess();
            conn = access.obtainConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setLong(ps, 1, v.getSirketId());
                setLong(ps, 2, v.getKullaniciId());
                ps.setString(3, v.getCorrelationId());
                ps.setString(4, v.getVarlikTuru());
                ps.setString(5, v.getVarlikId());
                ps.setString(6, v.getTabloAdi());
                ps.setString(7, v.getIslem());
                ps.setString(8, v.getEskiDeger());
                ps.setString(9, v.getYeniDeger());
                ps.setString(10, v.getDegisenAlanlar());
                ps.setString(11, v.getKaynak());
                ps.setTimestamp(12, Timestamp.valueOf(v.getOlusturmaTarihi() != null
                        ? v.getOlusturmaTarihi() : java.time.LocalDateTime.now()));
                ps.executeUpdate();
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(AuditChangeBridge.class)
                    .warn("Veri degisikligi kaydedilemedi ({}#{}): {}", v.getVarlikTuru(), v.getVarlikId(), e.getMessage());
        } finally {
            if (conn != null && access != null) {
                try { access.releaseConnection(conn); } catch (Exception ignored) {}
            }
        }
    }

    private static void setLong(PreparedStatement ps, int idx, Long value) throws java.sql.SQLException {
        if (value == null) ps.setNull(idx, Types.BIGINT);
        else ps.setLong(idx, value);
    }
}
