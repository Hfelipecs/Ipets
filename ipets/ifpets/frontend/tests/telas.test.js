import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import { createPinia } from 'pinia'

const CAPTCHA = { token: 'a.b.c.d', pergunta: 'Quanto é 3 mais 4?' }
const OPCOES = {
  racas: { CACHORRO: ['SRD (sem raça definida)', 'Poodle'], GATO: ['SRD (sem raça definida)', 'Siamês'] },
  cidades: ['Brumado', 'Outra cidade'], idadeMaximaMeses: 240, fotosMaximo: 3, tamanhoMaximoFotoMb: 5
}
const ANIMAL = { id: 5, nome: 'Thor', especie: 'CACHORRO', raca: 'Poodle', sexo: 'MACHO', porte: 'MEDIO', idadeMeses: 18, castrado: true, vacinado: false, status: 'DISPONIVEL', fotos: ['/uploads/x.jpg'] }

const http = { get: vi.fn(), post: vi.fn(), patch: vi.fn(), delete: vi.fn() }
vi.mock('../src/api/http', () => ({
  default: http,
  lerErro: (e) => ({ mensagem: e.response?.data?.mensagem || 'erro', campos: e.response?.data?.campos || {} })
}))

function router() {
  const r = createRouter({
    history: createMemoryHistory(),
    routes: ['home', 'adocao-sucesso', 'termo', 'privacidade', 'animal-novo', 'adotar'].map((name) => ({ path: '/' + name + (name === 'adotar' ? '/:id' : ''), name, component: { template: '<div/>' } }))
  })
  return r
}
const montar = async (comp, props = {}) => {
  const r = router(); await r.push('/home')
  const w = mount(comp, { props, global: { plugins: [r, createPinia()] }, attachTo: document.body })
  await flushPromises()
  return { w, r }
}

beforeEach(() => {
  vi.clearAllMocks()
  globalThis.URL.createObjectURL = vi.fn(() => 'blob:x')
  globalThis.URL.revokeObjectURL = vi.fn()
  http.get.mockImplementation(async (url) => {
    if (url === '/captcha') return { data: { ...CAPTCHA } }
    if (url === '/opcoes') return { data: OPCOES }
    if (url === '/animais/5') return { data: ANIMAL }
    throw new Error('GET inesperado ' + url)
  })
  window.scrollTo = vi.fn()
})

async function escolherFoto(w, nome = 'a.png', tipo = 'image/png', tamanho = 1000) {
  const input = w.find('#fotos')
  const arquivo = new File([new Uint8Array(tamanho)], nome, { type: tipo })
  Object.defineProperty(input.element, 'files', { value: [arquivo], configurable: true })
  await input.trigger('change')
  return arquivo
}

describe('Cadastro público de animal', () => {
  it('monta as listas fechadas a partir do servidor e a raça depende da espécie', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    const { w } = await montar(Form)
    expect(http.get).toHaveBeenCalledWith('/opcoes')
    expect(w.find('#raca').attributes('disabled')).toBeDefined()           // sem espécie, raça travada
    await w.find('#especie').setValue('CACHORRO')
    expect(w.findAll('#raca option').map((o) => o.text())).toContain('Poodle')
    await w.find('#raca').setValue('Poodle')
    await w.find('#especie').setValue('GATO')                              // trocar espécie limpa a raça
    expect(w.vm.form.raca).toBe('')
    expect(w.findAll('#raca option').map((o) => o.text())).toContain('Siamês')
    expect(w.findAll('#raca option').map((o) => o.text())).not.toContain('Poodle')
    expect(w.findAll('#especie option').map((o) => o.text())).not.toContain('Outro')
    expect(w.findAll('input[type=text]').filter((i) => i.attributes('id') !== 'website' && i.attributes('id') !== 'captcha')).toHaveLength(1) // só o nome é texto livre
  })

  it('não envia nada se o formulário estiver incompleto', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    const { w } = await montar(Form)
    await w.find('form').trigger('submit')
    expect(http.post).not.toHaveBeenCalled()
    const txt = w.text()
    expect(txt).toContain('Use de 2 a 30 letras')
    expect(txt).toContain('Escolha a espécie')
    expect(txt).toContain('Envie pelo menos uma foto')
    expect(txt).toContain('Responda à pergunta de segurança')
  })

  it('recusa nome com número no próprio navegador', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    const { w } = await montar(Form)
    await w.find('#nome').setValue('Thor123')
    await w.find('form').trigger('submit')
    expect(w.text()).toContain('Use de 2 a 30 letras')
  })

  it('recusa arquivo que não é JPG/PNG ou é grande demais', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    const { w } = await montar(Form)
    await escolherFoto(w, 'doc.pdf', 'application/pdf')
    expect(w.text()).toContain('não é JPG ou PNG')
    await escolherFoto(w, 'grande.png', 'image/png', 6 * 1024 * 1024)
    expect(w.text()).toContain('passa de 5 MB')
    expect(w.vm.fotos).toHaveLength(0)
  })

  it('envia multipart com "dados" (JSON) e "fotos", mostra sucesso e pede nova pergunta', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    http.post.mockResolvedValue({ data: { id: 9, nome: 'Thor' } })
    const { w } = await montar(Form)
    await w.find('#nome').setValue('  Thor ')
    await w.find('#especie').setValue('CACHORRO')
    await w.find('#raca').setValue('Poodle')
    await w.find('#sexo').setValue('MACHO')
    await w.find('#porte').setValue('MEDIO')
    await w.find('#anos').setValue('1')
    await w.find('#meses').setValue('6')
    await w.find('input[type=checkbox]').setValue(true)                      // castrado
    await escolherFoto(w)
    await w.find('#captcha').setValue('7')
    const antes = http.get.mock.calls.filter((c) => c[0] === '/captcha').length
    await w.find('form').trigger('submit')
    await flushPromises()

    expect(http.post).toHaveBeenCalledTimes(1)
    const [url, fd] = http.post.mock.calls[0]
    expect(url).toBe('/animais')
    expect(fd).toBeInstanceOf(FormData)
    const dados = JSON.parse(await fd.get('dados').text())
    expect(fd.get('dados').type).toBe('application/json')
    expect(dados).toMatchObject({ nome: 'Thor', especie: 'CACHORRO', raca: 'Poodle', sexo: 'MACHO', porte: 'MEDIO', idadeMeses: 18, castrado: true, vacinado: false, captchaToken: 'a.b.c.d', captchaResposta: '7', website: '' })
    expect(fd.getAll('fotos')).toHaveLength(1)
    expect(w.text()).toContain('foi cadastrado e já aparece na vitrine')
    expect(http.get.mock.calls.filter((c) => c[0] === '/captcha').length).toBe(antes + 1)   // pergunta nova depois do envio
    expect(w.vm.form.nome).toBe('')                                                         // formulário limpo
  })

  it('mostra o erro de cada campo vindo do servidor e pede nova pergunta', async () => {
    const { default: Form } = await import('../src/views/AnimalFormView.vue')
    http.post.mockRejectedValue({ response: { data: { mensagem: 'Verifique os campos informados.', campos: { captchaResposta: 'Resposta incorreta. Tente a nova pergunta.' } } } })
    const { w } = await montar(Form)
    await w.find('#nome').setValue('Thor')
    await w.find('#especie').setValue('CACHORRO'); await w.find('#raca').setValue('Poodle')
    await w.find('#sexo').setValue('MACHO'); await w.find('#porte').setValue('MEDIO'); await w.find('#anos').setValue('2')
    await escolherFoto(w); await w.find('#captcha').setValue('1')
    const antes = http.get.mock.calls.filter((c) => c[0] === '/captcha').length
    await w.find('form').trigger('submit'); await flushPromises()
    expect(w.text()).toContain('Resposta incorreta')
    expect(http.get.mock.calls.filter((c) => c[0] === '/captcha').length).toBe(antes + 1)
  })
})

describe('Pedido de adoção', () => {
  it('mostra o resumo, mascara o telefone e envia só os campos decididos', async () => {
    const { default: Adocao } = await import('../src/views/AdocaoView.vue')
    http.post.mockResolvedValue({ data: { protocolo: 3 } })
    const { w, r } = await montar(Adocao, { id: '5' })
    expect(w.text()).toContain('Quero adotar Thor')
    expect(w.text()).toContain('Poodle')
    expect(w.text()).not.toMatch(/outros animais|Experiência|Por que você quer/)
    await w.find('#nome').setValue('Maria Souza')
    await w.find('#tel').setValue('77981234567')
    expect(w.find('#tel').element.value).toBe('(77) 98123-4567')
    await w.find('#cidade').setValue('Brumado')
    await w.find('#moradia').setValue('CASA')
    const checks = w.findAll('input[type=checkbox]'); await checks[0].setValue(true); await checks[1].setValue(true)
    await w.find('#captcha').setValue('7')
    await w.find('form').trigger('submit'); await flushPromises()

    expect(http.post).toHaveBeenCalledTimes(1)
    const [url, corpo] = http.post.mock.calls[0]
    expect(url).toBe('/adocoes')
    expect(Object.keys(corpo).sort()).toEqual(['aceiteLgpd', 'aceiteTermo', 'animalId', 'captchaResposta', 'captchaToken', 'cidade', 'email', 'nome', 'telefone', 'tipoMoradia', 'website'])
    expect(corpo).toMatchObject({ animalId: 5, nome: 'Maria Souza', telefone: '(77) 98123-4567', email: null, cidade: 'Brumado', tipoMoradia: 'CASA', aceiteTermo: true, aceiteLgpd: true })
    expect(r.currentRoute.value.name).toBe('adocao-sucesso')
  })

  it('exige nome completo, telefone, cidade, moradia e os dois aceites', async () => {
    const { default: Adocao } = await import('../src/views/AdocaoView.vue')
    const { w } = await montar(Adocao, { id: '5' })
    await w.find('#nome').setValue('Maria')
    await w.find('form').trigger('submit')
    expect(http.post).not.toHaveBeenCalled()
    const txt = w.text()
    for (const t of ['nome completo', 'telefone com DDD', 'Escolha sua cidade', 'tipo de moradia', 'termo de responsabilidade', 'LGPD']) expect(txt).toContain(t)
  })
})

describe('Telas de moderação', () => {
  it('lista animais, oculta e exclui', async () => {
    const { default: Admin } = await import('../src/views/AdminAnimaisView.vue')
    http.get.mockImplementation(async () => ({ data: { content: [{ ...ANIMAL, criadoEm: '2026-12-01T10:00:00' }], totalPages: 1 } }))
    http.patch.mockResolvedValue({ data: {} }); http.delete.mockResolvedValue({})
    globalThis.confirm = vi.fn(() => true)
    const { w } = await montar(Admin)
    expect(w.text()).toContain('Thor')
    await w.findAll('button').find((b) => b.text() === 'Ocultar da vitrine').trigger('click'); await flushPromises()
    expect(http.patch).toHaveBeenCalledWith('/admin/animais/5/status', { status: 'OCULTO' })
    await w.findAll('button').find((b) => b.text() === 'Excluir').trigger('click'); await flushPromises()
    expect(http.delete).toHaveBeenCalledWith('/admin/animais/5')
  })

  it('mostra pedido com telefone formatado e link do WhatsApp', async () => {
    const { default: Sol } = await import('../src/views/AdminAdocoesView.vue')
    http.get.mockImplementation(async () => ({ data: [{ id: 1, animalId: 5, animalNome: 'Thor', nome: 'Maria Souza', telefone: '77981234567', email: null, cidade: 'Brumado', tipoMoradia: 'CASA', status: 'RECEBIDA', createdAt: '2026-12-01T10:00:00' }] }))
    const { w } = await montar(Sol)
    expect(w.text()).toContain('(77) 98123-4567')
    expect(w.find('a[href^="https://wa.me/"]').attributes('href')).toBe('https://wa.me/5577981234567')
  })
})

describe('utilitários', () => {
  it('máscara e formatação de telefone', async () => {
    const { mascararTelefone, formatarTelefone, formatarIdade } = await import('../src/utils/labels')
    expect(mascararTelefone('77981234567')).toBe('(77) 98123-4567')
    expect(mascararTelefone('7798')).toBe('(77) 98')
    expect(mascararTelefone('abc')).toBe('')
    expect(formatarTelefone('7734412233')).toBe('(77) 3441-2233')
    expect(formatarIdade(18)).toBe('1 ano'); expect(formatarIdade(5)).toBe('5 meses')
  })
})
