package com.raspel.erp.service.sistem.yedek;

import com.raspel.erp.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

class RcloneClientTest {

    @TempDir
    Path gecici;

    private RcloneClient istemci(KomutCalistirici komut, String storageType, Path config, Path uploads) {
        return new RcloneClient(komut, "rclone", config.toString(), storageType, uploads.toString(),
                "http://seaweedfs:8333", "AK", "SK", "raspel-erp", "us-east-1", true,
                30, 100, 360);
    }

    private Path configDosyasi() throws Exception {
        Path c = gecici.resolve("rclone.conf");
        Files.writeString(c, "[gdrive]\ntype = drive\n");
        return c;
    }

    @Test
    void remoteListesi_configtekiRemoteAdlariniDondurur() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        when(komut.calistir(anyList(), anyMap(), any(Duration.class)))
                .thenReturn(new KomutSonucu(0, "gdrive:\nb2-crypt:\n", false));
        RcloneClient client = istemci(komut, "local", configDosyasi(), gecici);

        assertEquals(List.of("b2-crypt:", "gdrive:"), client.remoteListesi());
    }

    @Test
    void configYokkenRemoteListesiBosDoner() {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        RcloneClient client = istemci(komut, "local", gecici.resolve("yok.conf"), gecici);
        assertEquals(List.of(), client.remoteListesi());
        verifyNoInteractions(komut);
    }

    @Test
    void baglantiTest_remoteVeHedefKlasoruDogrular() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        when(komut.calistir(anyList(), anyMap(), any(Duration.class)))
                .thenReturn(new KomutSonucu(0, "", false));
        RcloneClient client = istemci(komut, "local", configDosyasi(), gecici);

        client.baglantiTest("gdrive:", "RasPel/Yedek");

        ArgumentCaptor<List<String>> args = ArgumentCaptor.forClass(List.class);
        verify(komut, times(2)).calistir(args.capture(), anyMap(), any(Duration.class));
        assertTrue(args.getAllValues().get(0).contains("lsd"));
        assertTrue(args.getAllValues().get(0).contains("gdrive:"));
        assertTrue(args.getAllValues().get(1).contains("mkdir"));
        assertTrue(args.getAllValues().get(1).contains("gdrive:RasPel/Yedek"));
    }

    @Test
    void baglantiTest_gecersizRemoteReddedilir() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        RcloneClient client = istemci(komut, "local", configDosyasi(), gecici);
        assertThrows(BusinessException.class, () -> client.baglantiTest("kötü remote;rm -rf", "RasPel"));
        assertThrows(BusinessException.class, () -> client.baglantiTest("gdrive:", "../kacis"));
        verifyNoInteractions(komut);
    }

    @Test
    void senkronize_yerelKaynaktanSurumluYedekArgsiniKurar() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        when(komut.calistir(anyList(), anyMap(), any(Duration.class)))
                .thenReturn(new KomutSonucu(0, "", false))
                .thenReturn(new KomutSonucu(0, "", false))
                .thenReturn(new KomutSonucu(0, "{\"count\":5,\"bytes\":1234}", false));
        RcloneClient client = istemci(komut, "local", configDosyasi(), gecici);

        RcloneClient.YedekSonucu sonuc = client.senkronize("gdrive:", "RasPel/Yedek");

        assertEquals(5L, sonuc.nesneSayisi());
        assertEquals(1234L, sonuc.boyut());
        String bugun = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        ArgumentCaptor<List<String>> args = ArgumentCaptor.forClass(List.class);
        verify(komut, atLeast(3)).calistir(args.capture(), anyMap(), any(Duration.class));
        List<String> sync = args.getAllValues().get(0);
        assertEquals("rclone", sync.get(0));
        assertEquals("sync", sync.get(1));
        assertTrue(sync.contains("gdrive:RasPel/Yedek/dosyalar"));
        assertTrue(sync.contains("gdrive:RasPel/Yedek/.surumler/" + bugun));
        assertTrue(sync.contains("--backup-dir"));
        assertTrue(sync.contains("--max-delete"));
        assertFalse(sync.contains("--delete"));
    }

    @Test
    void senkronize_s3KaynagiIcinOrtamDegiskenleriniKurar() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        when(komut.calistir(anyList(), anyMap(), any(Duration.class)))
                .thenReturn(new KomutSonucu(0, "", false))
                .thenReturn(new KomutSonucu(0, "", false))
                .thenReturn(new KomutSonucu(0, "{\"count\":1,\"bytes\":10}", false));
        RcloneClient client = istemci(komut, "s3", configDosyasi(), gecici);

        client.senkronize("b2-crypt:", "RasPel/Yedek");

        ArgumentCaptor<List<String>> args = ArgumentCaptor.forClass(List.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> ortam = ArgumentCaptor.forClass(Map.class);
        verify(komut, atLeast(3)).calistir(args.capture(), ortam.capture(), any(Duration.class));
        List<String> sync = args.getAllValues().get(0);
        assertTrue(sync.contains("raspelsrc:raspel-erp"));
        Map<String, String> env = ortam.getAllValues().get(0);
        assertEquals("s3", env.get("RCLONE_CONFIG_RASPELSRC_TYPE"));
        assertEquals("http://seaweedfs:8333", env.get("RCLONE_CONFIG_RASPELSRC_ENDPOINT"));
        assertEquals("AK", env.get("RCLONE_CONFIG_RASPELSRC_ACCESS_KEY_ID"));
    }

    @Test
    void senkronize_configYoksaHataVerir() {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        RcloneClient client = istemci(komut, "local", gecici.resolve("yok.conf"), gecici);
        assertThrows(BusinessException.class, () -> client.senkronize("gdrive:", "RasPel/Yedek"));
        verifyNoInteractions(komut);
    }

    @Test
    void senkronize_rcloneHatasiBusinessExceptionDoner() throws Exception {
        KomutCalistirici komut = mock(KomutCalistirici.class);
        when(komut.calistir(anyList(), anyMap(), any(Duration.class)))
                .thenReturn(new KomutSonucu(1, "token expired", false));
        RcloneClient client = istemci(komut, "local", configDosyasi(), gecici);
        BusinessException hata = assertThrows(BusinessException.class,
                () -> client.senkronize("gdrive:", "RasPel/Yedek"));
        assertTrue(hata.getMessage().contains("token expired"));
    }
}
