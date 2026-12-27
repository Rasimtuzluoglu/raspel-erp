import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

/** shadcn-vue bilesenlerinde kosullu Tailwind siniflari icin tek yardimci. */
export function cn(...inputs) {
  return twMerge(clsx(inputs))
}
