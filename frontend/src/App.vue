<script setup lang="ts">
import { onMounted, ref } from 'vue'
import TransferForm from './components/TransferForm.vue'
import TransferStatement from './components/TransferStatement.vue'
import { ApiError, listTransfers, type Transfer } from './api/transfers'

const transfers = ref<Transfer[]>([])
const loading = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    transfers.value = await listTransfers()
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : 'Não foi possível carregar o extrato.'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <header class="masthead">
    <div class="shell masthead__inner">
      <span class="wordmark">
        <span class="wordmark__mark" aria-hidden="true">TM</span>
        Transferências
      </span>
    </div>
  </header>

  <main class="shell">
    <section class="intro">
      <h1 class="intro__title">Agende uma transferência <em>e veja a taxa antes.</em></h1>
      <p class="intro__lede">
        A taxa depende de quantos dias faltam até a transferência.
        Datas de hoje até 50 dias à frente.
      </p>
    </section>

    <div class="workspace">
      <TransferForm @scheduled="load" />
      <TransferStatement :transfers="transfers" :loading="loading" :error="error" @reload="load" />
    </div>
  </main>
</template>
