<script setup>
import { RouterLink } from 'vue-router'
</script>

<template>
  <div class="container secao texto">
    <h1>Política de privacidade</h1>
    <p class="data">Última atualização: novembro de 2026</p>

    <p>
      O IF Pets pede o mínimo possível de dados e só no momento em que eles são necessários. Este texto explica
      quais dados são coletados, para quê, por quanto tempo ficam guardados e como você pode exercer seus direitos
      previstos na Lei Geral de Proteção de Dados (Lei nº 13.709/2018).
    </p>

    <h2>Quem é o responsável pelos dados</h2>
    <p>
      A equipe do projeto IF Pets (IFBA Campus Brumado), em conjunto com a ONG responsável pelo animal que você
      escolheu. Para falar sobre seus dados, use o e-mail ou o WhatsApp do rodapé do site.
    </p>

    <h2>Quais dados coletamos e quando</h2>
    <ul>
      <li><strong>Navegar pela vitrine:</strong> nenhum dado pessoal é pedido. Não usamos ferramentas de rastreamento nem anúncios.</li>
      <li><strong>Cadastro de animal:</strong> qualquer pessoa pode cadastrar, e nenhum dado pessoal é pedido. As fotos enviadas são reprocessadas e perdem informações escondidas, como a localização gravada pelo celular.</li>
      <li><strong>Pedido de adoção:</strong> nome, telefone, e-mail (opcional), cidade e tipo de moradia. Não pedimos CPF.</li>
      <li><strong>Fale conosco:</strong> nome, e-mail, assunto e mensagem.</li>
      <li><strong>Contas de ONG e administradores:</strong> nome, e-mail e senha (guardada de forma criptografada).</li>
    </ul>

    <h2>Para que usamos</h2>
    <p>
      Os dados do pedido de adoção servem apenas para a ONG analisar o pedido, escolher a família mais adequada e
      entrar em contato com você. Os dados do Fale conosco servem para responder à sua mensagem. Não usamos seus
      dados para outra finalidade, não os vendemos e não os compartilhamos com empresas.
    </p>

    <h2>Quem tem acesso</h2>
    <p>
      Somente integrantes das ONGs e administradores do projeto, com login e senha. Os parceiros da campanha não
      recebem seus dados.
    </p>

    <h2>Por quanto tempo guardamos</h2>
    <ul>
      <li>Pedidos recusados: apagados automaticamente 90 dias depois da decisão.</li>
      <li>Pedidos aprovados: guardados por até 1 ano depois da decisão, para acompanhar a adaptação do animal, e então apagados.</li>
      <li>Mensagens do Fale conosco: apagadas após 180 dias.</li>
    </ul>

    <h2>Seus direitos</h2>
    <p>
      Você pode pedir a confirmação de que tratamos seus dados, o acesso a eles, a correção de dados errados, a
      eliminação dos dados e a retirada do consentimento a qualquer momento. Basta nos escrever pelo rodapé do
      site. Retirar o consentimento durante a análise cancela o seu pedido de adoção.
    </p>

    <h2>Seu consentimento</h2>
    <p>
      Ao marcar a caixa de consentimento na tela de adoção, você concorda com este uso dos seus dados. Sem esse
      aceite o pedido não é enviado. Veja também o <RouterLink :to="{ name: 'termo' }">termo de adoção responsável</RouterLink>.
    </p>
  </div>
</template>

<style scoped>
.texto { max-width: 760px; }
.data { color: var(--verde); font-weight: 700; }
ul { padding-left: 1.3rem; }
li { margin-bottom: .5rem; }
h2 { margin-top: 1.8rem; }
</style>
