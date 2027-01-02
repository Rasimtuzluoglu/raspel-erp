import { createRouter, createWebHistory } from 'vue-router'
import { getActivePinia } from 'pinia'
import { useAuthStore } from '../stores/authStore.js'
import { useSubeStore } from '../stores/subeStore.js'
import i18n, { rotaDilYukle } from '../i18n.js'
import { ROTA_IZINLERI, rotaMetaBasligi } from '../config/rotaMeta.js'
import {
  SAHA_IZINLI_YOLLAR as SAHA_IZINLI,
  SOFOR_IZINLI_YOLLAR as SOFOR_IZINLI
} from '../config/rotaErisim.js'
import NProgress from '../utils/ilerlemeCubugu.js'

const routes = [
  {
    path: '/giris',
    name: 'Giris',
    component: () => import('../views/Giris.vue'),
    meta: { requiresAuth: false, titleKey: 'rotaBasliklari.giris' }
  },
  {
    path: '/qr-onay/:token',
    name: 'QrOnay',
    component: () => import('../views/QrOnay.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/sifre-sifirla',
    name: 'SifreSifirla',
    component: () => import('../views/SifreSifirla.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/durum',
    name: 'Durum',
    component: () => import('../views/Durum.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('../views/Dashboard.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/cari-hesaplar',
    name: 'CariHesaplar',
    component: () => import('../views/CariHesaplar.vue'),
    meta: { requiresAuth: true, permission: 'CARI_READ' }
  },
  {
    path: '/hareketler',
    name: 'Hareketler',
    component: () => import('../views/Hareketler.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/faturalar',
    name: 'Faturalar',
    component: () => import('../views/Faturalar.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/faturalar/yeni',
    name: 'FaturaYeni',
    component: () => import('../views/FaturaFormEkrani.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_WRITE', titleKey: 'rotaBasliklari.yeniFatura' }
  },
  {
    path: '/faturalar/:id/duzenle',
    name: 'FaturaDuzenle',
    component: () => import('../views/FaturaFormEkrani.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_WRITE', titleKey: 'rotaBasliklari.faturaDuzenle' }
  },
  {
    path: '/faturalar/:id',
    name: 'FaturaDetay',
    component: () => import('../views/FaturaDetay.vue'),
    props: true,
    meta: { requiresAuth: true, permission: 'FATURA_READ', titleKey: 'rotaBasliklari.faturaDetayi' }
  },
  {
    path: '/tekrarlayan-faturalar',
    name: 'TekrarlayanFaturalar',
    component: () => import('../views/TekrarlayanFaturalar.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/abonelikler',
    name: 'Abonelikler',
    component: () => import('../views/Abonelikler.vue'),
    meta: { requiresAuth: true, permission: 'ABONELIK_READ' }
  },
  {
    // e-Belge: e-Defter, e-SMM, entegrator ayarlari ve gonderim gecmisi.
    path: '/e-belge',
    name: 'EBelge',
    component: () => import('../views/EBelge.vue'),
    meta: { requiresAuth: true, permission: 'EBELGE_READ' }
  },
  {
    path: '/bankalar',
    name: 'Bankalar',
    component: () => import('../views/Bankalar.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/kasa',
    name: 'Kasa',
    component: () => import('../views/Kasa.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    // Virman Merkezi: hesaplar arasi transfer listesi, olusturma ve iptal.
    path: '/virman',
    name: 'Virman',
    component: () => import('../views/Virman.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/raporlar',
    name: 'Raporlar',
    component: () => import('../views/Raporlar.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/karlilik-analizi',
    name: 'KarlilikAnalizi',
    component: () => import('../views/KarlilikAnalizi.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/fatura-gecmis',
    name: 'FaturaGecmisRaporu',
    component: () => import('../views/FaturaGecmisRaporu.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/gorunumler-360',
    name: 'Gorunumler360',
    component: () => import('../views/Gorunumler360.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/kategoriler',
    name: 'Kategoriler',
    component: () => import('../views/Kategoriler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/adres-defteri',
    name: 'AdresDefteri',
    component: () => import('../views/AdresDefteri.vue'),
    meta: { requiresAuth: true, permission: 'CARI_READ' }
  },
  {
    path: '/kullanicilar',
    name: 'Kullanicilar',
    component: () => import('../views/Kullanicilar.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/stoklar',
    name: 'Stoklar',
    component: () => import('../views/Stoklar.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/satislar',
    name: 'Satislar',
    component: () => import('../views/Satis.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/hizli-satis',
    name: 'HizliSatis',
    component: () => import('../views/HizliSatis.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/sirketler',
    name: 'Sirketler',
    component: () => import('../views/Sirketler.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/donemler',
    name: 'Donemler',
    component: () => import('../views/Donemler.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/yeni-yil-sihirbazi',
    name: 'YeniYilSihirbazi',
    component: () => import('../views/YeniYilSihirbazi.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/satinalma',
    name: 'Satinalma',
    component: () => import('../views/Satinalma.vue'),
    meta: { requiresAuth: true, permission: 'SATINALMA_READ' }
  },
  {
    // Tedarik Merkezi: RFQ, cerceve anlasmalar, 3'lu eslestirme, tedarikci puanlari.
    path: '/tedarik',
    name: 'Tedarik',
    component: () => import('../views/Tedarik.vue'),
    meta: { requiresAuth: true, permission: 'SATINALMA_READ' }
  },
  {
    // Teknik Servis: is emirleri, saha randevulari ve SLA takibi.
    path: '/servis',
    name: 'Servis',
    component: () => import('../views/Servis.vue'),
    meta: { requiresAuth: true, permission: 'SERVIS_READ' }
  },
  {
    // Public tedarikci teklif sayfasi (token ile): kabuksuz.
    path: '/tedarik/teklif/:token',
    name: 'TedarikTeklif',
    component: () => import('../views/TedarikTeklif.vue'),
    meta: { requiresAuth: false, basitDuzen: true, titleKey: 'rotaBasliklari.tedarikTeklif' }
  },
  {
    path: '/personel',
    name: 'Personel',
    component: () => import('../views/Personel.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    // Ozluk Dosyalari: calisan belgeleri, gorevleri ve ayrilik islemi.
    path: '/ozluk',
    name: 'Ozluk',
    component: () => import('../views/Ozluk.vue'),
    meta: { requiresAuth: true, permission: 'OZLUK_READ' }
  },
  {
    // Ise Alim (ATS): ilanlar, basvurular, mulakatlar ve teklifler.
    path: '/ise-alim',
    name: 'IseAlim',
    component: () => import('../views/IseAlim.vue'),
    meta: { requiresAuth: true, permission: 'ISEALIM_READ' }
  },
  {
    // Performans Degerlendirme: sablonlar, donemler, degerlendirmeler ve hedefler.
    path: '/performans',
    name: 'Performans',
    component: () => import('../views/Performans.vue'),
    meta: { requiresAuth: true, permission: 'PERFORMANS_READ' }
  },
  {
    // Filo Yonetimi: araclar, suruculer, bakim, yakit, masraf, sigorta ve raporlar.
    path: '/filo',
    name: 'Filo',
    component: () => import('../views/Filo.vue'),
    meta: { requiresAuth: true, permission: 'FILO_READ' }
  },
  {
    path: '/izinler',
    name: 'Izinler',
    component: () => import('../views/Izinler.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/puantaj',
    name: 'Puantaj',
    component: () => import('../views/Puantaj.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/siparisler',
    name: 'Siparisler',
    component: () => import('../views/Siparisler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/siparis-takip',
    name: 'SiparisTakip',
    component: () => import('../views/SiparisTakip.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/teklifler',
    name: 'Teklifler',
    component: () => import('../views/Teklifler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/yonetici-kokpiti',
    name: 'YoneticiKokpiti',
    component: () => import('../views/YoneticiKokpiti.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/saha-portali',
    name: 'SahaPortali',
    component: () => import('../views/SahaPortali.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/cek-senet',
    name: 'CekSenet',
    component: () => import('../views/CekSenet.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/tahsilat',
    name: 'Tahsilat',
    component: () => import('../views/Tahsilat.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    // Avans Merkezi: acik avanslar, manuel mahsup ve mahsup gecmisi.
    path: '/avanslar',
    name: 'Avanslar',
    component: () => import('../views/Avanslar.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/taksit-takvimi',
    name: 'TaksitTakvimi',
    component: () => import('../views/TaksitTakvimi.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/pos-terminalleri',
    name: 'PosTerminalleri',
    component: () => import('../views/PosTerminalleri.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/irsaliyeler',
    name: 'Irsaliyeler',
    component: () => import('../views/Irsaliyeler.vue'),
    meta: { requiresAuth: true, permission: 'IRSALIYE_READ' }
  },
  {
    path: '/teslimatlar',
    name: 'Teslimatlar',
    component: () => import('../views/Teslimatlar.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/saha-takip',
    name: 'SahaTakip',
    component: () => import('../views/SahaTakip.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/projeler',
    name: 'Projeler',
    component: () => import('../views/Projeler.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/istisnalar',
    name: 'IstisnaMerkezi',
    component: () => import('../views/IstisnaMerkezi.vue'),
    meta: { requiresAuth: true, permission: 'ISTISNA_READ' }
  },
  {
    path: '/istisnalar/:id',
    name: 'IstisnaDetay',
    component: () => import('../views/IstisnaMerkezi.vue'),
    props: (route) => ({ vakaId: route.params.id }),
    meta: { requiresAuth: true, permission: 'ISTISNA_READ' }
  },
  {
    // Ozel Alanlar / Form Duzeni: varlik turu bazli alan tanimlari, form duzeni ve degerler.
    path: '/ozel-alanlar',
    name: 'OzelAlanlar',
    component: () => import('../views/OzelAlanlar.vue'),
    meta: { requiresAuth: true, permission: 'OZEL_ALAN_READ' }
  },
  {
    // Otomasyon Kural Motoru: kurallar, olay kuyrugu ve calisma gecmisi.
    path: '/otomasyon',
    name: 'Otomasyon',
    component: () => import('../views/Otomasyon.vue'),
    meta: { requiresAuth: true, permission: 'OTOMASYON_READ' }
  },
  {
    path: '/sistem',
    name: 'SistemMerkezi',
    component: () => import('../views/SistemMerkezi.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    // Eski Denetim Loglari rotasi Sistem Merkezi'nin Denetim sekmesine yonlendirilir.
    path: '/denetim',
    name: 'Denetim',
    redirect: (to) => ({ path: '/sistem', query: { ...to.query, sekme: 'denetim' } }),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    // Eski Yedekler rotasi Sistem Merkezi'nin Yedekleme sekmesine yonlendirilir.
    path: '/yedekler',
    name: 'Yedekler',
    redirect: (to) => ({ path: '/sistem', query: { ...to.query, sekme: 'yedekleme' } }),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/subeler',
    name: 'Subeler',
    component: () => import('../views/Subeler.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/depolar',
    name: 'Depolar',
    component: () => import('../views/Depolar.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/butceler',
    name: 'Butceler',
    component: () => import('../views/Butceler.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/masraflar',
    name: 'Masraflar',
    component: () => import('../views/Masraflar.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/fiyat-listesi',
    name: 'FiyatListesi',
    component: () => import('../views/FiyatListesi.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/iskonto-kurallari',
    name: 'IskontoKurallari',
    component: () => import('../views/IskontoKurallari.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/pos-kampanyalar',
    name: 'PosKampanyalar',
    component: () => import('../views/PosKampanyalar.vue'),
    meta: { requiresAuth: true, roller: ['ADMIN', 'MUHASEBE'] }
  },
  {
    path: '/crm-merkezi',
    name: 'CrmMerkezi',
    component: () => import('../views/CrmMerkezi.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/crm-zekasi',
    name: 'CrmZekasi',
    component: () => import('../views/CrmZekasi.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ', titleKey: 'crmZeka.title' }
  },
  {
    // Public musteri memnuniyet anketi: oturum gerektirmez, kabuk disinda render edilir.
    path: '/anket/:token',
    name: 'CrmAnketDoldur',
    component: () => import('../views/CrmAnketDoldur.vue'),
    meta: { requiresAuth: false, basitDuzen: true, titleKey: 'crmAnket.rotaBaslik' }
  },
  {
    // Yardim Masasi: talepler + canli destek calisma alani.
    path: '/destek',
    name: 'Destek',
    component: () => import('../views/Destek.vue'),
    meta: { requiresAuth: true, permission: 'DESTEK_READ' }
  },
  {
    // Bilgi Bankasi / Wiki.
    path: '/bilgi-bankasi',
    name: 'BilgiBankasi',
    component: () => import('../views/BilgiBankasi.vue'),
    meta: { requiresAuth: true, permission: 'BILGI_READ' }
  },
  {
    // Cagri Merkezi (VoIP): cagri kayitlari, tikla-ara, entegrator ayarlari.
    path: '/voip',
    name: 'Voip',
    component: () => import('../views/Voip.vue'),
    meta: { requiresAuth: true, permission: 'VOIP_READ' }
  },
  {
    // Pazarlama: kampanya studyosu, sablonlar, segmentler, izinler, otomasyonlar.
    path: '/pazarlama',
    name: 'Pazarlama',
    component: () => import('../views/Pazarlama.vue'),
    meta: { requiresAuth: true, permission: 'PAZARLAMA_READ' }
  },
  {
    // Public destek talebi portali (musteri token ile takip eder): kabuksuz.
    path: '/destek/talep/:token',
    name: 'DestekPortal',
    component: () => import('../views/DestekPortal.vue'),
    meta: { requiresAuth: false, basitDuzen: true, titleKey: 'rotaBasliklari.destekPortal' }
  },
  {
    // Public canli destek sohbet penceresi (widget popup'i): kabuksuz.
    path: '/canli-destek',
    name: 'CanliDestek',
    component: () => import('../views/CanliDestek.vue'),
    meta: { requiresAuth: false, basitDuzen: true, titleKey: 'rotaBasliklari.canliDestek' }
  },
  {
    // Public dijital imza onay sayfasi (token ile): kabuksuz.
    path: '/imza/:token',
    name: 'ImzaOnay',
    component: () => import('../views/ImzaOnay.vue'),
    meta: { requiresAuth: false, basitDuzen: true, titleKey: 'rotaBasliklari.imzaOnay' }
  },
  {
    path: '/iadeler',
    name: 'Iadeler',
    component: () => import('../views/Iadeler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/stok-seriler',
    name: 'StokSeriler',
    component: () => import('../views/StokSeriler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/stok-sayim',
    name: 'StokSayim',
    component: () => import('../views/StokSayim.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/stok-zekasi',
    name: 'StokZekasi',
    component: () => import('../views/StokZekasi.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ', titleKey: 'stokZekasi.title' }
  },
  {
    path: '/finans-zekasi',
    name: 'FinansZekasi',
    component: () => import('../views/FinansZekasi.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/uretim',
    name: 'Uretim',
    component: () => import('../views/Uretim.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Kalite Yonetimi: kontrol planlari, kayitlari ve NCR akisi.
    path: '/kalite',
    name: 'Kalite',
    component: () => import('../views/Kalite.vue'),
    meta: { requiresAuth: true, permission: 'KALITE_READ' }
  },
  {
    // Bakim Yonetimi: ekipmanlar, bakim emirleri ve arizalar.
    path: '/bakim',
    name: 'Bakim',
    component: () => import('../views/Bakim.vue'),
    meta: { requiresAuth: true, permission: 'BAKIM_READ' }
  },
  {
    // PLM: urun revizyonlari, degisiklik talepleri ve teknik dokumanlar.
    path: '/plm',
    name: 'Plm',
    component: () => import('../views/Plm.vue'),
    meta: { requiresAuth: true, permission: 'PLM_READ' }
  },
  {
    path: '/stok-duzeltmeler',
    name: 'StokDuzeltmeler',
    component: () => import('../views/StokDuzeltmeler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/sube-transferleri',
    name: 'SubeTransferleri',
    component: () => import('../views/SubeTransferleri.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/perakende-raporlari',
    name: 'PerakendeRaporlari',
    component: () => import('../views/PerakendeRaporlari.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/maas-bordro',
    name: 'MaasBordro',
    component: () => import('../views/MaasBordro.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ', roller: ['ADMIN', 'MUHASEBE'] }
  },
  {
    path: '/resmi-ik',
    name: 'ResmiIk',
    component: () => import('../views/ResmiIk.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ', roller: ['ADMIN', 'MUHASEBE'] }
  },
  {
    path: '/vardiyalar',
    name: 'Vardiyalar',
    component: () => import('../views/Vardiyalar.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/anomaliler',
    name: 'Anomaliler',
    component: () => import('../views/Anomaliler.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/notlar',
    name: 'Notlar',
    component: () => import('../views/Notlar.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Sifre kasasi: her oturum acmis kullanici kendi kasasina erisir.
    // Sirket geneli kayitlari yalniz ADMIN yazabilir (backend'de zorlanir).
    // SAHA/DRIVER asagidaki rol guard'lariyla disarida tutulur.
    path: '/sifre-kasasi',
    name: 'SifreKasasi',
    component: () => import('../views/SifreKasasi.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Kitaplik (yer imleri + snippet). Sir icermez; kisisel + sirket kapsami.
    // SAHA/DRIVER rol guard'lariyla disarida tutulur.
    path: '/kitaplik',
    name: 'Kitaplik',
    component: () => import('../views/Kitaplik.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/veri-aktar',
    name: 'VeriImport',
    component: () => import('../views/VeriImport.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/yasal',
    name: 'YasalMetinler',
    component: () => import('../views/YasalMetinler.vue'),
    // Kullanım şartları/KVKK giriş ekranından da erişilebilir olmalı.
    meta: { requiresAuth: false }
  },
  {
    path: '/kullanim-sartlari',
    redirect: { path: '/yasal', query: { sekme: 'kullanim' } }
  },
  {
    path: '/gizlilik-politikasi',
    redirect: { path: '/yasal', query: { sekme: 'gizlilik' } }
  },
  {
    path: '/yetki-yonetimi',
    name: 'YetkiYonetimi',
    component: () => import('../views/YetkiYonetimi.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/yetki-reddi',
    name: 'YetkiReddi',
    component: () => import('../views/YetkiReddi.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/muhasebe',
    name: 'Muhasebe',
    component: () => import('../views/Muhasebe.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/demirbaslar',
    name: 'Demirbaslar',
    component: () => import('../views/Demirbaslar.vue'),
    meta: { requiresAuth: true, roller: ['ADMIN', 'MUHASEBE'] }
  },
  {
    path: '/crm',
    name: 'Crm',
    component: () => import('../views/Crm.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/e-fatura',
    name: 'EFatura',
    component: () => import('../views/EFatura.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/kritik-stok',
    name: 'KritikStok',
    component: () => import('../views/KritikStok.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/hesap-ayarlari',
    name: 'HesapAyarlari',
    component: () => import('../views/HesapAyarlari.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profil',
    redirect: { path: '/hesap-ayarlari', query: { bolum: 'profil' } }
  },
  {
    path: '/banka-mutabakat',
    name: 'BankaMutabakat',
    component: () => import('../views/BankaMutabakat.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/vergi-raporlari',
    name: 'VergiRaporlari',
    component: () => import('../views/VergiRaporlari.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/sohbet',
    name: 'Sohbet',
    component: () => import('../views/Sohbet.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/calisma',
    name: 'Calisma',
    component: () => import('../views/Calisma.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/ajanda',
    name: 'Ajanda',
    component: () => import('../views/Ajanda.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/iletisim',
    name: 'Iletisim',
    component: () => import('../views/Iletisim.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/onaylar',
    name: 'Onaylar',
    component: () => import('../views/Onaylar.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/onay-ayarlari',
    name: 'OnayAyarlari',
    component: () => import('../views/OnayAyarlari.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/belgeler',
    alias: '/arsiv',
    name: 'Belgeler',
    component: () => import('../views/Belgeler.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Dijital imza zarflari: belge arsivinden imzaya gonderilen zarflar.
    path: '/imzalar',
    name: 'Imzalar',
    component: () => import('../views/Imzalar.vue'),
    meta: { requiresAuth: true, permission: 'IMZA_READ' }
  },
  {
    // Eski Sistem Durumu rotasi Sistem Merkezi'nin Sistem Sagligi sekmesine yonlendirilir.
    path: '/sistem-durum',
    name: 'SistemDurum',
    redirect: (to) => ({ path: '/sistem', query: { ...to.query, sekme: 'saglik' } }),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../views/NotFound.vue'),
    meta: { titleKey: 'rotaBasliklari.sayfaBulunamadi' }
  }
]

// Navigasyon registry'sinden route meta titleKey (yalnizca path birebir
// eslesenler; parametreli/detay rotalari mevcut fallback'i kullanir).
for (const route of routes) {
  const anahtar = rotaMetaBasligi(route.path)
  if (anahtar && !route.meta?.titleKey) {
    route.meta = { ...(route.meta || {}), titleKey: anahtar }
  }
}

/**
 * Y4 — Menü ↔ router izin paritesi: Menü registry'si TEK KAYNAK'tır.
 *
 * Menüde `permission`/`roller`/`admin` ile kısıtlanan bir öğe, router'da daha
 * gevşek kalamaz: menü kaydındaki kısıtlar route meta'sında eksikse tamamlanır.
 * Böylece "menü gösteriyor ama rota izin istiyor" (tersi de) sapması oluşmaz;
 * registry ile route tablosu arasındaki fark `navigasyon-registry.spec.js`
 * parite testiyle de yakalanır.
 */
for (const route of routes) {
  const izin = ROTA_IZINLERI[route.path]
  if (!izin) continue
  const meta = { ...(route.meta || {}) }
  if (izin[0] && !meta.permission) meta.permission = izin[0]
  if (izin[1] && !meta.roller) meta.roller = izin[1]
  if (izin[2] && !meta.requiresAdmin) meta.requiresAdmin = true
  route.meta = meta
}

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0 }
  }
})

/**
 * Saha ve şoför beyaz listeleri (Y3).
 *
 * Bu rollerin yetkileri kısıtlıdır (ör. şoförde `SIPARIS_READ` yoktur) ama
 * kendi ekranlarına girebilmelidir. Bu yüzden beyaz liste izin kontrolünden
 * ÖNCE değerlendirilir; izin kontrolü ofis kullanıcılarına uygulanır.
 * `/teslimatlar` ofis sevk board'udur: şoför buradan kendi portalına
 * yönlendirilir. Eski rotaya özel yama artık bu genel kuralın bir satırıdır.
 */
/** Şoförün erişemeyeceği ama yönlendirildiği yollar. */
const SOFOR_YONLENDIRME = { '/': '/saha-portali', '/teslimatlar': '/saha-portali' }

/** Saha/şoför için her zaman açık önekler (profil alias'ı, QR onay). */
const serbestYol = (path) =>
  path.startsWith('/profil') ||
  path.startsWith('/qr-onay') ||
  path.startsWith('/anket/') ||
  path.startsWith('/destek/talep/') ||
  path.startsWith('/imza/') ||
  path.startsWith('/tedarik/teklif/') ||
  path === '/canli-destek'

/** Aktif Pinia oturumunun açık olup olmadığını güvenli biçimde döndürür. */
function oturumAcikMi() {
  const pinia = getActivePinia()
  if (!pinia) return false
  try {
    return Boolean(useAuthStore(pinia).isLoggedIn)
  } catch {
    return false
  }
}

/**
 * Rota koruması (test edilebilir saf karar fonksiyonu).
 * Dönen değer vue-router guard sözleşmesidir: `true` (izin), `string` (redirect)
 * veya `{ name, query }` (adlandırılmış yönlendirme).
 */
export async function rotaKorumasi(to) {
  // Pinia kurulmadan (or. birim testinde router dogrudan import edilirse)
  // store cagirmak unhandled rejection uretiyordu. Uygulamada main.js pinia'yi
  // router'dan once kurar; bu dal yalnizca test/bootstrap disi kullanim icindir.
  const pinia = getActivePinia()
  if (!pinia) return true
  const authStore = useAuthStore(pinia)

  if (to.meta.requiresAuth !== false && !authStore.isLoggedIn) {
    return { name: 'Giris', query: { redirect: to.fullPath } }
  }
  // Suresi dolmus token ile isLoggedIn true kalabiliyor (kullanici bilgisi
  // localStorage'dan geri yuklenir). Korumali sayfaya girmeden once oturumu
  // kapat; redirect parametresi korunur ki tekrar giris sonrasi hedef acilsin.
  const suresiDoldu = authStore.tokenExpiresAt && Number(authStore.tokenExpiresAt) <= Date.now()
  if (suresiDoldu && to.meta.requiresAuth !== false) {
    authStore.cikisYap({ temizle: false })
    return { name: 'Giris', query: { redirect: to.fullPath } }
  }
  if (to.path === '/giris' && authStore.isLoggedIn && to.name === 'Giris') return '/'

  // Sube kapsami: oturum hazir olduktan sonra erisilebilir subeleri ve kayitli
  // secimi yukle; boylece ilk sayfa istekleri dogru X-Sube-Id ile cikar.
  if (authStore.isLoggedIn && to.meta.requiresAuth !== false) {
    await authStore.init()
    if (!authStore.isLoggedIn) {
      return { name: 'Giris', query: { redirect: to.fullPath } }
    }
    await useSubeStore(pinia).subeYukle()
  }

  // Y2: izin gerektiren rotalarda oturum geri yüklemesi ve rol yetkileri
  // tamamlanmadan karar verilmez. Aksi halde `yetkiYuklendi === false` iken
  // `hasPermission` true döner ve sert yenilemede (F5) yetkisiz sayfa render edilir.
  if (authStore.isLoggedIn && (to.meta.permission || to.meta.requiresAdmin || to.meta.roller)) {
    await authStore.init()
    if (!authStore.isLoggedIn) {
      // Geri yükleme sırasında oturum geçersiz çıktı (401/403).
      return { name: 'Giris', query: { redirect: to.fullPath } }
    }
    if (!authStore.yetkiYuklendi) await authStore.yetkileriYukle()
  }

  // Y3: saha/şoför beyaz listesi izin kontrolünden ÖNCE.
  if (authStore.isSaha || authStore.isDriver) {
    if (to.path === '/yetki-reddi') return true
    const sofor = authStore.isDriver
    const hedef = sofor ? SOFOR_YONLENDIRME[to.path] : null
    if (hedef) return hedef
    const izinli = sofor ? SOFOR_IZINLI : SAHA_IZINLI
    if (izinli.has(to.path) || serbestYol(to.path)) return true
    return '/yetki-reddi'
  }

  // Ofis kullanıcıları: rol ve modül izinleri.
  if (to.meta.requiresAdmin && !authStore.isAdmin) return '/yetki-reddi'
  // Rolla sınırlı sayfalar (ör. bordro: ADMIN veya MUHASEBE).
  if (to.meta.roller && !to.meta.roller.includes(authStore?.kullanici?.role)) return '/yetki-reddi'
  // Modül yetkisi yoksa erişim reddedilir.
  if (to.meta.permission && !authStore.hasPermission(to.meta.permission)) return '/yetki-reddi'
  return true
}

router.beforeEach(async (to) => {
  NProgress.start()
  try {
    await rotaDilYukle(to)
  } catch (hata) {
    // Dil paketi yüklenemezse mevcut mesajlarla devam et; navigasyon kilitlenmesin.
    // eslint-disable-next-line no-console
    console.error('[RasPel] Route dil paketleri yuklenemedi:', hata)
  }
  return rotaKorumasi(to)
})

// Sekme basligi registry'den yerellestirilir; eslesme yoksa yol parcasindan
// turetilir (parametreli/detay rotalari icin fallback).
router.afterEach((to) => {
  NProgress.done()
  // Oturum acildiktan sonra bos zamanda en fazla 2 route chunk'i indir.
  if (oturumAcikMi()) rotaOnYuklemeZamanla()
  // Sekme basligi: route meta basligi -> yol anahtari -> yol parcasi
  const son = to.path.split('/').filter(Boolean).pop()
  const anahtar = to.meta?.titleKey || rotaMetaBasligi(to.path)
  const baslik = anahtar
    ? i18n.global.t(anahtar)
    : (son ? son.replace(/-/g, ' ').replace(/\b\w/g, (c) => c.toLocaleUpperCase('tr-TR')) : i18n.global.t('nav.dashboard'))
  document.title = `${baslik} · RasPel ERP`
})

/**
 * Bos zaman on-yukleme: yalnizca oturum acildiktan sonra ve baglanti uygunsa
 * en sik kullanilan iki route chunk'ini arka planda indirir. Boylece giris
 * sayfasinda gereksiz JS indirilmez; sayfa gecisleri yine hizli kalir.
 */
const PREFETCH_ROTALARI = ['/', '/faturalar', '/hizli-satis']
const PREFETCH_MAKS = 2

/** Prefetch icin saf kosul kontrolu (test edilebilir). */
export function rotaOnYuklemeKosullari({ girisYapildi = false, baglanti = null, gorunurluk = 'visible' } = {}) {
  if (!girisYapildi) return false
  if (gorunurluk !== 'visible') return false
  if (!baglanti) return true
  if (baglanti.saveData) return false
  const etkin = String(baglanti.effectiveType || '').toLowerCase()
  return !['slow-2g', '2g', '3g'].includes(etkin)
}

let rotaOnYuklemeBaslatildi = false
let rotaOnYuklemeZamanlandi = false

function routeOnYukle() {
  if (rotaOnYuklemeBaslatildi) return
  const baglanti = typeof navigator !== 'undefined' ? navigator.connection : null
  const gorunurluk = typeof document !== 'undefined' ? document.visibilityState : 'visible'
  if (!rotaOnYuklemeKosullari({ girisYapildi: oturumAcikMi(), baglanti, gorunurluk })) return
  rotaOnYuklemeBaslatildi = true
  const mevcutYol = typeof router !== 'undefined' ? router.currentRoute.value?.path : ''
  const indirilecek = PREFETCH_ROTALARI
    .filter((path) => path !== mevcutYol)
    .map((path) => routes.find((r) => r.path === path))
    .filter((r) => r && r.component && typeof r.component === 'function')
    .slice(0, PREFETCH_MAKS)
  let i = 0
  const siradaki = () => {
    if (i >= indirilecek.length) return
    const r = indirilecek[i++]
    Promise.resolve(r.component()).catch(() => {}).finally(siradaki)
  }
  siradaki()
}

export function rotaOnYuklemeZamanla() {
  if (typeof window === 'undefined') return
  const baglanti = typeof navigator !== 'undefined' ? navigator.connection : null
  const gorunurluk = typeof document !== 'undefined' ? document.visibilityState : 'visible'
  if (!rotaOnYuklemeKosullari({ girisYapildi: oturumAcikMi(), baglanti, gorunurluk })) return
  if (rotaOnYuklemeZamanlandi || rotaOnYuklemeBaslatildi) return
  rotaOnYuklemeZamanlandi = true
  const baslat = () => {
    rotaOnYuklemeZamanlandi = false
    routeOnYukle()
  }
  if ('requestIdleCallback' in window) {
    window.requestIdleCallback(baslat, { timeout: 4000 })
  } else {
    setTimeout(baslat, 1500)
  }
}

if (typeof window !== 'undefined') {
  // Ilk sayfa tamamen yuklendikten sonra; oturum yoksa routeOnYuklemeZamanla
  // hicbir sey planlamaz, oturum sonrasi afterEach tekrar dener.
  window.addEventListener('load', () => setTimeout(rotaOnYuklemeZamanla, 500), { once: true })
}

export default router
