package com.raspel.erp.service.sistem.yedek;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * ProcessBuilder tabanli komut calistirici.
 *
 * <p>Kabuk kullanilmaz; komut ve argumanlar liste olarak verilir. Boylece
 * kullanicidan gelen bir degerin komut enjeksiyonuna donusmesi engellenir.
 * Cikti sinirli tampona yazilir (rclone uzun log bassa bile bellek sismez).
 */
@Component
@Slf4j
public class ProcessKomutCalistirici implements KomutCalistirici {

    private static final int MAKS_CIKTI_BAYT = 64 * 1024;

    @Override
    public KomutSonucu calistir(List<String> komut, Map<String, String> ekOrtam, Duration zamanAsimi)
            throws IOException {
        ProcessBuilder pb = new ProcessBuilder(komut);
        pb.redirectErrorStream(true);
        if (ekOrtam != null && !ekOrtam.isEmpty()) {
            pb.environment().putAll(ekOrtam);
        }
        Process surec = pb.start();
        SinirliCikti tampon = new SinirliCikti(MAKS_CIKTI_BAYT);
        Thread okuyucu = Thread.ofVirtual().name("rclone-cikti").start(() -> {
            try (InputStream in = surec.getInputStream()) {
                in.transferTo(tampon);
            } catch (IOException ignored) {
                // Surec kapanirken akis kesilebilir; elde edilen cikti yeterli.
            }
        });

        boolean bitti;
        try {
            bitti = surec.waitFor(Math.max(1, zamanAsimi.toMillis()), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            surec.destroyForcibly();
            return new KomutSonucu(-1, "Komut kesildi", false);
        }

        if (!bitti) {
            surec.destroy();
            try {
                if (!surec.waitFor(3, TimeUnit.SECONDS)) surec.destroyForcibly();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                surec.destroyForcibly();
            }
            try {
                okuyucu.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new KomutSonucu(-1, tampon.icerik(), true);
        }

        try {
            okuyucu.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return new KomutSonucu(surec.exitValue(), tampon.icerik(), false);
    }

    /** Belirli bir bayt sinirindan sonra gelen ciktiyi atan akis. */
    private static final class SinirliCikti extends OutputStream {
        private final java.io.ByteArrayOutputStream ic = new java.io.ByteArrayOutputStream();
        private final int sinir;

        private SinirliCikti(int sinir) {
            this.sinir = sinir;
        }

        @Override
        public synchronized void write(int b) {
            if (ic.size() < sinir) ic.write(b);
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) {
            int kalan = sinir - ic.size();
            if (kalan > 0) ic.write(b, off, Math.min(len, kalan));
        }

        synchronized String icerik() {
            return ic.toString(StandardCharsets.UTF_8);
        }
    }
}
