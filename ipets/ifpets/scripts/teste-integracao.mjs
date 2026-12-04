#!/usr/bin/env node
// Teste de integração: percorre o fluxo inteiro pelo mesmo caminho do navegador.
//
//   node scripts/teste-integracao.mjs                         (usa http://localhost:5173, o front em modo dev)
//   node scripts/teste-integracao.mjs http://localhost:8081   (site do Docker)
//   node scripts/teste-integracao.mjs http://localhost:8080   (direto na API)
//
// Requer Node 18+ (sem dependências). O back-end e o banco precisam estar rodando.
// Credenciais do admin: ADMIN_EMAIL / ADMIN_SENHA (padrão: admin@ifpets.local / admin123).
// O teste cria 1 animal de teste e o deixa OCULTO no final (não aparece na vitrine).
import zlib from 'node:zlib'

const BASE = (process.argv[2] || 'http://localhost:5173').replace(/\/$/, '')
const ADMIN = { email: process.env.ADMIN_EMAIL || 'admin@ifpets.local', senha: process.env.ADMIN_SENHA || 'admin123' }
const esperar = (ms) => new Promise((r) => setTimeout(r, ms))

let passou = 0
let falhou = 0
function conferir(nome, condicao, detalhe = '') {
  if (condicao) { passou++; console.log(`  ok     ${nome}`) }
  else { falhou++; console.log(`  FALHOU ${nome}${detalhe ? '  ->  ' + detalhe : ''}`) }
}

async function api(metodo, caminho, { json, form, token } = {}) {
  const headers = {}
  let body
  if (json !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(json) }
  if (form) body = form
  if (token) headers.Authorization = `Bearer ${token}`
  const r = await fetch(`${BASE}/api${caminho}`, { method: metodo, headers, body })
  const texto = await r.text()
  let dados = null
  try { dados = texto ? JSON.parse(texto) : null } catch { dados = texto }
  return { status: r.status, dados }
}

// ---------- imagem de teste (PNG 300x300 aleatório, gerado sem dependências) ----------
const TABELA_CRC = Array.from({ length: 256 }, (_, n) => {
  let c = n
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  return c >>> 0
})
function crc32(buf) {
  let c = 0xffffffff
  for (const b of buf) c = TABELA_CRC[(c ^ b) & 0xff] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}
function bloco(tipo, dados) {
  const len = Buffer.alloc(4); len.writeUInt32BE(dados.length)
  const corpo = Buffer.concat([Buffer.from(tipo, 'ascii'), dados])
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(corpo))
  return Buffer.concat([len, corpo, crc])
}
export function gerarPng(largura = 300, altura = 300, grade = 12) {
  const cores = Array.from({ length: grade * grade }, () => [0, 1, 2].map(() => Math.floor(Math.random() * 256)))
  const linha = largura * 3 + 1
  const cru = Buffer.alloc(linha * altura)
  for (let y = 0; y < altura; y++) {
    for (let x = 0; x < largura; x++) {
      const cor = cores[Math.floor((y * grade) / altura) * grade + Math.floor((x * grade) / largura)]
      cru.set(cor, y * linha + 1 + x * 3)
    }
  }
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(largura, 0); ihdr.writeUInt32BE(altura, 4); ihdr[8] = 8; ihdr[9] = 2
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    bloco('IHDR', ihdr), bloco('IDAT', zlib.deflateSync(cru)), bloco('IEND', Buffer.alloc(0))
  ])
}

// ---------- pergunta de segurança ----------
async function novoDesafio() {
  const { status, dados } = await api('GET', '/captcha')
  if (status !== 200) throw new Error(`GET /captcha devolveu ${status}`)
  return dados
}
function resolver(pergunta) {
  const m = /Quanto é (\d+) (mais|menos|vezes) (\d+)\?/.exec(pergunta)
  if (!m) throw new Error(`Pergunta inesperada: ${pergunta}`)
  const a = Number(m[1]); const b = Number(m[3])
  return String(m[2] === 'mais' ? a + b : m[2] === 'menos' ? a - b : a * b)
}

function cadastroAnimal(dados, desafio, foto, respostaForcada) {
  const corpo = {
    nome: 'Thor', especie: 'CACHORRO', raca: 'Poodle', sexo: 'MACHO', porte: 'MEDIO', idadeMeses: 18,
    castrado: true, vacinado: true, website: '',
    captchaToken: desafio.token, captchaResposta: respostaForcada ?? resolver(desafio.pergunta),
    ...dados
  }
  const fd = new FormData()
  fd.append('dados', new Blob([JSON.stringify(corpo)], { type: 'application/json' }))
  if (foto) fd.append('fotos', new Blob([foto.conteudo], { type: foto.tipo }), foto.nome)
  return fd
}

function pedidoAdocao(extra, desafio) {
  return {
    animalId: 0, nome: 'Maria Souza', telefone: '(77) 98123-4567', email: '', cidade: 'Brumado',
    tipoMoradia: 'CASA', aceiteTermo: true, aceiteLgpd: true, website: '',
    captchaToken: desafio.token, captchaResposta: resolver(desafio.pergunta), ...extra
  }
}

async function main() {
  console.log(`\nTestando ${BASE}\n`)

  console.log('1. Conexão front <-> back')
  let opcoes
  try {
    const r = await api('GET', '/opcoes')
    opcoes = r.dados
    conferir('GET /api/opcoes responde 200', r.status === 200, `status ${r.status}`)
  } catch (e) {
    console.log(`  FALHOU não consegui falar com ${BASE}/api (${e.cause?.code || e.message}).`)
    console.log('         Confirme que o back-end (porta 8080) e, se for o caso, o front (porta 5173) estão rodando.')
    process.exit(2)
  }
  conferir('lista de raças vem do servidor', Array.isArray(opcoes?.racas?.CACHORRO) && opcoes.racas.CACHORRO.includes('Poodle'))
  conferir('lista de cidades inclui Brumado', opcoes?.cidades?.includes('Brumado'))
  conferir('o servidor limita a 3 fotos', opcoes?.fotosMaximo === 3)

  // Pega as perguntas de uma vez e espera o tempo mínimo (4 s) que o servidor exige antes de aceitar envios.
  console.log('\n   (pedindo perguntas de segurança e aguardando 5 s, o mínimo que o servidor exige...)')
  const d = []
  for (let i = 0; i < 9; i++) d.push(await novoDesafio())
  conferir('a pergunta não traz a resposta (token com 4 partes)', d[0].token.split('.').length === 4)
  await esperar(5000)

  const foto = { conteudo: gerarPng(), tipo: 'image/png', nome: 'thor.png' }

  console.log('\n2. Cadastro público de animal (sem login)')
  const cad = await api('POST', '/animais', { form: cadastroAnimal({}, d[0], foto) })
  conferir('cadastro válido devolve 201', cad.status === 201, `status ${cad.status} ${JSON.stringify(cad.dados)}`)
  const animalId = cad.dados?.id
  conferir('devolve o id do animal', Number.isInteger(animalId) && animalId > 0)

  const vitrine = await api('GET', '/animais?size=50')
  const naVitrine = vitrine.dados?.content?.find((a) => a.id === animalId)
  conferir('o animal aparece na vitrine', !!naVitrine)
  conferir('só dados do animal (sem campos livres)', naVitrine && !('descricao' in naVitrine) && !('localAtual' in naVitrine))
  const urlFoto = naVitrine?.fotos?.[0]
  conferir('a foto foi gravada em /uploads', typeof urlFoto === 'string' && urlFoto.startsWith('/uploads/'), String(urlFoto))
  if (urlFoto) {
    const r = await fetch(`${BASE}${urlFoto}`)
    conferir('a foto pode ser baixada pelo site', r.status === 200 && (r.headers.get('content-type') || '').includes('image/jpeg'),
      `status ${r.status} ${r.headers.get('content-type')}`)
  }

  console.log('\n3. Proteções do cadastro')
  let r = await api('POST', '/animais', { form: cadastroAnimal({}, d[0], foto) })
  conferir('a mesma pergunta não pode ser reutilizada', r.status === 400 && /já foi usada/.test(r.dados?.mensagem || ''), `status ${r.status} ${r.dados?.mensagem}`)

  r = await api('POST', '/animais', { form: cadastroAnimal({ raca: 'Dragão' }, d[1], foto) })
  conferir('raça fora da lista é recusada', r.status === 400 && !!r.dados?.campos?.raca, `status ${r.status} ${JSON.stringify(r.dados)}`)

  r = await api('POST', '/animais', { form: cadastroAnimal({}, d[2], { conteudo: Buffer.from('<?php echo 1; ?> texto disfarçado de foto .........'), tipo: 'image/jpeg', nome: 'foto.jpg' }) })
  conferir('arquivo que não é imagem é recusado (mesmo dizendo ser JPEG)', r.status === 400, `status ${r.status} ${r.dados?.mensagem}`)

  r = await api('POST', '/animais', { form: cadastroAnimal({}, d[3], foto, '999') })
  conferir('resposta errada da pergunta é recusada', r.status === 400 && !!r.dados?.campos?.captchaResposta, `status ${r.status}`)

  r = await api('POST', '/animais', { form: cadastroAnimal({}, d[4], foto) })
  conferir('a mesma foto não pode ser cadastrada de novo', r.status === 409, `status ${r.status} ${r.dados?.mensagem}`)

  console.log('\n4. Pedido de adoção (só aqui entram dados pessoais)')
  r = await api('POST', '/adocoes', { json: pedidoAdocao({ animalId, aceiteLgpd: false }, d[5]) })
  conferir('sem o aceite da LGPD é recusado', r.status === 400 && !!r.dados?.campos?.aceiteLgpd, `status ${r.status}`)

  r = await api('POST', '/adocoes', { json: pedidoAdocao({ animalId, telefone: '(77) 99999-9999' }, d[5]) })
  conferir('telefone inventado é recusado', r.status === 400 && !!r.dados?.campos?.telefone, `status ${r.status} ${JSON.stringify(r.dados)}`)

  r = await api('POST', '/adocoes', { json: pedidoAdocao({ animalId, website: 'http://spam.exemplo' }, d[6]) })
  conferir('robô que preenche a isca recebe "sucesso" falso e nada é gravado', r.status === 201 && r.dados?.protocolo === 0, `status ${r.status} ${JSON.stringify(r.dados)}`)

  r = await api('POST', '/adocoes', { json: pedidoAdocao({ animalId }, d[7]) })
  conferir('pedido válido devolve 201 com protocolo', r.status === 201 && r.dados?.protocolo > 0, `status ${r.status} ${JSON.stringify(r.dados)}`)

  const novo = await novoDesafio()
  await esperar(4500)
  r = await api('POST', '/adocoes', { json: pedidoAdocao({ animalId }, novo) })
  conferir('o mesmo telefone não pode pedir o mesmo animal duas vezes', r.status === 409, `status ${r.status} ${r.dados?.mensagem}`)

  console.log('\n5. Área da ONG / admin')
  r = await api('GET', '/admin/adocoes')
  conferir('sem login, a lista de pedidos dá 401', r.status === 401, `status ${r.status}`)

  r = await api('POST', '/auth/login', { json: ADMIN })
  conferir('login do admin', r.status === 200 && !!r.dados?.token, `status ${r.status} (confira ADMIN_EMAIL / ADMIN_SENHA)`)
  const token = r.dados?.token
  if (!token) { resumo(); return }

  r = await api('GET', '/admin/adocoes', { token })
  const pedido = r.dados?.find?.((s) => s.animalId === animalId)
  conferir('o pedido aparece para o admin, com telefone só em dígitos', pedido?.telefone === '77981234567', JSON.stringify(pedido))
  conferir('o pedido não tem campos antigos (motivo, experiência...)', pedido && !('motivo' in pedido) && !('experienciaPrevia' in pedido))

  r = await api('PATCH', `/admin/adocoes/${pedido?.id}/status`, { token, json: { status: 'APROVADA' } })
  conferir('aprovar o pedido', r.status === 200, `status ${r.status}`)
  r = await api('GET', '/animais?size=50')
  conferir('o animal adotado sai da vitrine', !r.dados?.content?.some((a) => a.id === animalId))

  r = await api('DELETE', `/admin/animais/${animalId}`, { token })
  conferir('animal com pedidos não pode ser excluído (só ocultado)', r.status === 409, `status ${r.status}`)

  r = await api('PATCH', `/admin/adocoes/${pedido?.id}/status`, { token, json: { status: 'RECUSADA' } })
  conferir('desfazer a adoção', r.status === 200, `status ${r.status}`)
  r = await api('PATCH', `/admin/animais/${animalId}/status`, { token, json: { status: 'OCULTO' } })
  conferir('ocultar o animal de teste', r.status === 200 && r.dados?.status === 'OCULTO', `status ${r.status}`)
  r = await api('GET', '/animais?size=50')
  conferir('animal oculto não aparece na vitrine', !r.dados?.content?.some((a) => a.id === animalId))

  resumo()
}

function resumo() {
  console.log(`\n${passou} verificações ok, ${falhou} falharam.\n`)
  process.exit(falhou ? 1 : 0)
}

// Só executa quando chamado direto (permite importar gerarPng em outros testes)
if (import.meta.url === `file://${process.argv[1]}` || process.argv[1]?.endsWith('teste-integracao.mjs')) {
  main().catch((e) => { console.error('\nErro inesperado:', e); process.exit(1) })
}
