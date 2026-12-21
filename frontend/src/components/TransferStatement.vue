<script setup lang="ts">
import { computed } from 'vue'
import type { Transfer } from '../api/transfers'
import { formatCurrency, formatDate } from '../utils/format'

const props = defineProps<{ transfers: Transfer[]; loading: boolean; error: string }>()
defineEmits<{ reload: [] }>()

const totals = computed(() =>
  props.transfers.reduce(
    (acc, t) => ({ amount: acc.amount + t.amount, fee: acc.fee + t.fee }),
    { amount: 0, fee: 0 },
  ),
)
</script>

<template>
  <section class="card statement">
    <header class="statement-header">
      <h2>Extrato de agendamentos</h2>
      <button type="button" class="secondary" :disabled="loading" @click="$emit('reload')">Atualizar</button>
    </header>

    <div v-if="error" class="alert alert-error" role="alert">{{ error }}</div>
    <p v-else-if="loading && transfers.length === 0" class="muted">Carregando…</p>
    <p v-else-if="transfers.length === 0" class="muted empty">Nenhuma transferência agendada ainda.</p>

    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Agendada em</th>
            <th>Transferência</th>
            <th>Origem</th>
            <th>Destino</th>
            <th class="num">Valor</th>
            <th class="num">Taxa</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in transfers" :key="t.id">
            <td>{{ formatDate(t.schedulingDate) }}</td>
            <td>{{ formatDate(t.transferDate) }}</td>
            <td class="mono">{{ t.sourceAccount }}</td>
            <td class="mono">{{ t.destinationAccount }}</td>
            <td class="num">{{ formatCurrency(t.amount) }}</td>
            <td class="num">{{ formatCurrency(t.fee) }}</td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <td colspan="4">{{ transfers.length }} agendamento(s)</td>
            <td class="num">{{ formatCurrency(totals.amount) }}</td>
            <td class="num">{{ formatCurrency(totals.fee) }}</td>
          </tr>
        </tfoot>
      </table>
    </div>
  </section>
</template>
