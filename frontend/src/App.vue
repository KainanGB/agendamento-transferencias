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
  <header class="topbar">
    <img src="/favicon.svg" alt="" width="32" height="32" />
    <h1>Agendamento de transferências</h1>
  </header>
  <main class="layout">
    <TransferForm @scheduled="load" />
    <TransferStatement :transfers="transfers" :loading="loading" :error="error" @reload="load" />
  </main>
</template>
