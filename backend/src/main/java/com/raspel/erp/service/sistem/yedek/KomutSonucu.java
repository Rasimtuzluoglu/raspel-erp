package com.raspel.erp.service.sistem.yedek;

/** Harici bir komutun (rclone) cikis kodu ve sinirli uzunluktaki cikti ozeti. */
public record KomutSonucu(int cikisKodu, String cikti, boolean zamanAsimi) {

    public boolean basarili() {
        return !zamanAsimi && cikisKodu == 0;
    }
}
