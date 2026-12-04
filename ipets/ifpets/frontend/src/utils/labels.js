export const ESPECIES = { CACHORRO: 'Cachorro', GATO: 'Gato' }
export const SEXOS = { MACHO: 'Macho', FEMEA: 'Fêmea' }
export const PORTES = { PEQUENO: 'Pequeno', MEDIO: 'Médio', GRANDE: 'Grande' }
export const FAIXAS = { FILHOTE: 'Filhote (até 1 ano)', ADULTO: 'Adulto (1 a 7 anos)', SENIOR: 'Sênior (8 anos ou mais)' }
export const STATUS_ANIMAL = { DISPONIVEL: 'Disponível', EM_PROCESSO: 'Em processo', ADOTADO: 'Adotado', OCULTO: 'Oculto' }
export const PAPEIS = { ADMIN: 'Administrador', ONG: 'ONG' }
export const MORADIAS = { CASA: 'Casa', APARTAMENTO: 'Apartamento', SITIO: 'Sítio ou chácara' }
export const STATUS_SOLICITACAO = {
  RECEBIDA: 'Recebida', EM_ANALISE: 'Em análise', APROVADA: 'Aprovada', RECUSADA: 'Recusada'
}

export function formatarIdade(meses) {
  if (meses < 12) return meses === 1 ? '1 mês' : `${meses} meses`
  const anos = Math.floor(meses / 12)
  return anos === 1 ? '1 ano' : `${anos} anos`
}

/** "77981234567" -> "(77) 98123-4567" */
export function formatarTelefone(digitos) {
  const d = String(digitos || '').replace(/\D/g, '')
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return digitos || ''
}

/** Máscara enquanto a pessoa digita: (77) 98123-4567 */
export function mascararTelefone(texto) {
  const d = String(texto || '').replace(/\D/g, '').slice(0, 11)
  if (d.length <= 2) return d
  if (d.length <= 6) return `(${d.slice(0, 2)}) ${d.slice(2)}`
  if (d.length <= 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
}

export function formatarData(iso) {
  if (!iso) return ''
  return new Date(iso).toLocaleString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}
