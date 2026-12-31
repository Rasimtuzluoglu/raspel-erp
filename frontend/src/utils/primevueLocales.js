import { pvTr } from './primevueLocalesTr.js'

export { pvTr }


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
  emptyMessage: 'No records found',
  emptyFilterMessage: 'No results found',
  emptySelectionMessage: 'No selection',
  searchMessage: '{0} results are available',
  aria: { close: 'Close' }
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
