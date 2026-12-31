export const pvTr = {
  startsWith: 'Başlayan',
  contains: 'İçeren',
  notContains: 'İçermeyen',
  endsWith: 'Biten',
  equals: 'Eşit',
  notEquals: 'Eşit Değil',
  noFilter: 'Filtre Yok',
  lt: 'Küçük',
  lte: 'Küçük veya Eşit',
  gt: 'Büyük',
  gte: 'Büyük veya Eşit',
  dateIs: 'Tarih',
  dateIsNot: 'Tarih Değil',
  dateBefore: 'Tarihten Önce',
  dateAfter: 'Tarihten Sonra',
  clear: 'Temizle',
  apply: 'Uygula',
  matchAll: 'Tümü',
  matchAny: 'Herhangi',
  addRule: 'Kural Ekle',
  removeRule: 'Kuralı Kaldır',
  accept: 'Evet',
  reject: 'Hayır',
  choose: 'Seç',
  upload: 'Yükle',
  cancel: 'İptal',
  dayNames: ['Pazar', 'Pazartesi', 'Salı', 'Çarşamba', 'Perşembe', 'Cuma', 'Cumartesi'],
  dayNamesShort: ['Pzr', 'Pzt', 'Sal', 'Çar', 'Per', 'Cum', 'Cmt'],
  dayNamesMin: ['Pz', 'Pt', 'Sa', 'Çş', 'Pş', 'Cu', 'Ct'],
  monthNames: [
    'Ocak',
    'Şubat',
    'Mart',
    'Nisan',
    'Mayıs',
    'Haziran',
    'Temmuz',
    'Ağustos',
    'Eylül',
    'Ekim',
    'Kasım',
    'Aralık'
  ],
  monthNamesShort: ['Oca', 'Şub', 'Mar', 'Nis', 'May', 'Haz', 'Tem', 'Ağu', 'Eyl', 'Eki', 'Kas', 'Ara'],
  today: 'Bugün',
  weekHeader: 'Hf',
  firstDayOfWeek: 1,
  dateFormat: 'dd.mm.yy',
  // AutoComplete tabanli aramalarda bos sonuc duyurusu (varsayilani Ingilizce).
  autoComplete: { emptySearchMessage: 'Sonuç bulunamadı' },
  emptySearchMessage: 'Sonuç bulunamadı',
  // Select / MultiSelect / AutoComplete bos panel mesajlari (varsayilani bos
  // oldugu icin panel ince bir seride dusuyordu).
  emptyMessage: 'Kayıt bulunamadı',
  emptyFilterMessage: 'Sonuç bulunamadı',
  emptySelectionMessage: 'Seçim yok',
  searchMessage: '{0} sonuç bulunur',
  // Diyalog kapatma dugmesi gibi ikon butonlarin ekran okuyucu adlari.
  aria: { close: 'Kapat' }
}

/** Baslangic (login) icin yalniz Turkce PrimeVue dil paketi; EN paketi tembel yuklenir. */
export function primeVueLocale() {
  return pvTr
}
