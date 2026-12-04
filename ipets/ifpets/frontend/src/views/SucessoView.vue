<script setup>
import { RouterLink, useRoute } from 'vue-router'
const nome = useRoute().query.nome
</script>

<template>
  <div class="container secao">
    <h1>Pedido enviado</h1>
    <p>
      Recebemos o seu interesse<span v-if="nome"> em adotar o {{ nome }}</span>. A equipe da ONG vai analisar
      todos os pedidos e entrar em contato pelo telefone ou e-mail que você informou.
    </p>
    <p>Enquanto isso, o animal continua na página inicial até que uma adoção seja confirmada.</p>
    <RouterLink to="/" class="btn">Voltar para a página inicial</RouterLink>
  </div>
</template>
