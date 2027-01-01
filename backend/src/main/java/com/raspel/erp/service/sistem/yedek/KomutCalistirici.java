package com.raspel.erp.service.sistem.yedek;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Test edilebilir komut calistirici soyutlamasi (rclone). */
public interface KomutCalistirici {

    KomutSonucu calistir(List<String> komut, Map<String, String> ekOrtam, Duration zamanAsimi) throws IOException;
}
