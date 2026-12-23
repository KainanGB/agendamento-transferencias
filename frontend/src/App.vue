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
    <nav class="navbar">
      <div class="container-xl px-3 px-md-5">
        <span class="navbar-brand d-flex align-items-center gap-2 fs-6 fw-semibold text-body-emphasis">
          <span class="wordmark__mark" aria-hidden="true">TM</span>
          Transferências
        </span>
      </div>
    </nav>
  </header>

  <main class="container-xl px-3 px-md-5 pb-5">
    <section class="py-5">
      <h1 class="display-headline mb-3">Agende uma transferência <em>e veja a taxa antes.</em></h1>
      <p class="lede mb-0">
        A taxa depende de quantos dias faltam até a transferência.
        Informe o valor e a data para ver quanto custa.
      </p>
    </section>

    <div class="row g-4 g-xl-5 align-items-start">
      <div class="col-lg-5 col-xl-4">
        <TransferForm @scheduled="load" />
      </div>
      <div class="col-lg-7 col-xl-8">
        <TransferStatement :transfers="transfers" :loading="loading" :error="error" @reload="load" />
      </div>
    </div>
  </main>
</template>
