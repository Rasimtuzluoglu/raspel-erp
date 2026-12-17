// PrimeVue yerlesik bilesenleri (DatePicker, DataTable filtre/paginator, FileUpload...)
// icin dil paketleri. Uygulama dili degistiginde useLocale bu nesneleri
// PrimeVue config.locale'e atar.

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
  searchMessage: '{0} sonuç bulunur'
}

export const pvEn = {
  startsWith: 'Starts with',
  contains: 'Contains',
  notContains: 'Not contains',
  endsWith: 'Ends with',
  equals: 'Equals',
  notEquals: 'Not equals',
  noFilter: 'No Filter',
  lt: 'Less than',
  lte: 'Less than or equal to',
  gt: 'Greater than',
  gte: 'Greater than or equal to',
  dateIs: 'Date is',
  dateIsNot: 'Date is not',
  dateBefore: 'Date is before',
  dateAfter: 'Date is after',
  clear: 'Clear',
  apply: 'Apply',
  matchAll: 'Match All',
  matchAny: 'Match Any',
  addRule: 'Add Rule',
  removeRule: 'Remove Rule',
  accept: 'Yes',
  reject: 'No',
  choose: 'Choose',
  upload: 'Upload',
  cancel: 'Cancel',
  dayNames: ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'],
  dayNamesShort: ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'],
  dayNamesMin: ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'],
  monthNames: [
    'January',
    'February',
    'March',
    'April',
    'May',
    'June',
    'July',
    'August',
    'September',
    'October',
    'November',
    'December'
  ],
  monthNamesShort: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'],
  today: 'Today',
  weekHeader: 'Wk',
  firstDayOfWeek: 0,
  dateFormat: 'dd.mm.yy',
  autoComplete: { emptySearchMessage: 'No results found' },
  emptySearchMessage: 'No results found',
  searchMessage: '{0} results are available'
}

/**
 * Kayitli/aktif dile gore PrimeVue dil paketini dondurur.
 * Uygulama baslangicinda (main.js) ve runtime dil degisiminde (useLocale) ayni
 * kural kullanilir; boylece `lang=en` ile yenilenen sayfada PrimeVue bilesenleri
 * (AutoComplete bos mesaji, DatePicker ay adlari...) Turkce kalmaz.
 */
export function primeVueLocale(dil) {
  return dil === 'en' ? pvEn : pvTr
}
