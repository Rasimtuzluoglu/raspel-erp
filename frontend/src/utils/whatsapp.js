/**
 * Telefon numarasini wa.me icin ulke kodlu, yalnizca rakam bicimine cevirir.
 * Ornek: "0555 111 22 33" -> "905551112233".
 */
export const telefonNormalle = (telefon) => {
  let no = String(telefon || '').replace(/\D/g, '')
  if (no.startsWith('0')) no = no.slice(1)
  if (no.length === 10) no = '90' + no
  return no
}

/** wa.me linkini metni URL-encode ederek uretir. */
export const whatsappUrl = (telefon, mesaj = '') => {
  const no = telefonNormalle(telefon)
  return `https://wa.me/${no}?text=${encodeURIComponent(mesaj)}`
}
