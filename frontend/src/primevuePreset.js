import base from '@primevue/themes/lara/base'
import autocomplete from '@primevue/themes/lara/autocomplete'
import button from '@primevue/themes/lara/button'
import card from '@primevue/themes/lara/card'
import checkbox from '@primevue/themes/lara/checkbox'
import chip from '@primevue/themes/lara/chip'
import confirmdialog from '@primevue/themes/lara/confirmdialog'
import datatable from '@primevue/themes/lara/datatable'
import datepicker from '@primevue/themes/lara/datepicker'
import dialog from '@primevue/themes/lara/dialog'
import divider from '@primevue/themes/lara/divider'
import drawer from '@primevue/themes/lara/drawer'
import iconfield from '@primevue/themes/lara/iconfield'
import inputchips from '@primevue/themes/lara/inputchips'
import inputnumber from '@primevue/themes/lara/inputnumber'
import inputtext from '@primevue/themes/lara/inputtext'
import menu from '@primevue/themes/lara/menu'
import message from '@primevue/themes/lara/message'
import multiselect from '@primevue/themes/lara/multiselect'
import paginator from '@primevue/themes/lara/paginator'
import password from '@primevue/themes/lara/password'
import popover from '@primevue/themes/lara/popover'
import progressbar from '@primevue/themes/lara/progressbar'
import select from '@primevue/themes/lara/select'
import selectbutton from '@primevue/themes/lara/selectbutton'
import skeleton from '@primevue/themes/lara/skeleton'
import steps from '@primevue/themes/lara/steps'
import tabview from '@primevue/themes/lara/tabview'
import tabs from '@primevue/themes/lara/tabs'
import tag from '@primevue/themes/lara/tag'
import textarea from '@primevue/themes/lara/textarea'
import timeline from '@primevue/themes/lara/timeline'
import toast from '@primevue/themes/lara/toast'
import toggleswitch from '@primevue/themes/lara/toggleswitch'
import toolbar from '@primevue/themes/lara/toolbar'
import tooltip from '@primevue/themes/lara/tooltip'

/**
 * Uygulamada kullanılan PrimeVue bileşenlerine ait Lara token'ları.
 *
 * `@primevue/themes/lara` tüm 90 bileşen token'ını entry chunk'a taşıyordu;
 * burada yalnızca gerçekten kullanılan bileşenler seçilir. Yeni bir PrimeVue
 * bileşeni eklenirse ilgili lara token'ı buraya da eklenmelidir.
 */
const Lara = {
  ...base,
  components: {
    autocomplete,
    button,
    card,
    checkbox,
    chip,
    confirmdialog,
    datatable,
    datepicker,
    dialog,
    divider,
    drawer,
    iconfield,
    inputchips,
    inputnumber,
    inputtext,
    menu,
    message,
    multiselect,
    paginator,
    password,
    popover,
    progressbar,
    select,
    selectbutton,
    skeleton,
    steps,
    tabs,
    tabview,
    tag,
    textarea,
    timeline,
    toast,
    toggleswitch,
    toolbar,
    tooltip
  }
}

export default Lara
