import { ref } from 'vue'
import http from '../api/http'

// Listas fechadas (raças, cidades) e limites vêm do back-end: ele é a única fonte de verdade.
const opcoes = ref(null)
let promessa = null

export function useOpcoes() {
  function carregar() {
    if (!promessa) {
      promessa = http.get('/opcoes')
        .then((r) => { opcoes.value = r.data; return r.data })
        .catch((e) => { promessa = null; throw e })
    }
    return promessa
  }
  return { opcoes, carregar }
}
