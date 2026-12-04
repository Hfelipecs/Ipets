<script setup>
import { RouterLink } from 'vue-router'
</script>

<template>
  <div class="container secao texto">
    <h1>Termo de adoção responsável</h1>
    <p class="data">Última atualização: novembro de 2026</p>

    <p>
      Adotar é um compromisso para a vida inteira do animal. Ao pedir a adoção pelo IF Pets, você declara que leu
      e concorda com os pontos abaixo. O pedido só vira adoção depois da análise da ONG e da assinatura do termo
      presencial na entrega do animal.
    </p>

    <h2>O que eu me comprometo a fazer</h2>
    <ol>
      <li>Cuidar do animal por toda a vida dele, com alimentação adequada, água fresca, abrigo seguro e carinho.</li>
      <li>Manter as vacinas e a vermifugação em dia e levar o animal ao veterinário sempre que precisar.</li>
      <li>Castrar o animal, quando ainda não for castrado e o veterinário indicar, para não contribuir com o abandono.</li>
      <li>Não deixar o animal solto na rua sem supervisão e mantê-lo com identificação (coleira com plaquinha ou microchip).</li>
      <li>Nunca abandonar, maltratar, acorrentar por longos períodos ou deixar sem cuidados. Maus-tratos são crime (Lei nº 9.605/1998, art. 32).</li>
      <li>Não vender, trocar nem repassar o animal a terceiros.</li>
      <li>Se eu não puder mais ficar com o animal, avisar a ONG e devolvê-lo a ela. Jamais abandoná-lo.</li>
      <li>Avisar a ONG caso mude de endereço ou de telefone.</li>
      <li>Aceitar que a ONG entre em contato depois da adoção para saber como o animal está.</li>
    </ol>

    <h2>Sobre o processo</h2>
    <ul>
      <li>A adoção é gratuita.</li>
      <li>Mais de uma pessoa pode pedir o mesmo animal. A ONG escolhe a família que julgar mais adequada, e essa escolha não precisa ser justificada caso a caso.</li>
      <li>Os dados que informo no pedido são tratados como descrito na <RouterLink :to="{ name: 'privacidade' }">política de privacidade</RouterLink>.</li>
    </ul>
  </div>
</template>

<style scoped>
.texto { max-width: 760px; }
.data { color: var(--verde); font-weight: 700; }
ol, ul { padding-left: 1.3rem; }
li { margin-bottom: .5rem; }
</style>
