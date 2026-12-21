<script setup lang="ts">
import { computed } from 'vue'
import type { Transfer } from '../api/transfers'
import { formatCurrency, formatDate } from '../utils/format'
import Icon from './Icon.vue'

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
  <section class="statement" aria-labelledby="statement-title">
    <header class="statement__header">
      <h2 id="statement-title">Extrato de agendamentos</h2>
      <span v-if="transfers.length" class="pill mono">{{ transfers.length }}</span>
      <button
        type="button"
        class="btn btn--subtle statement__reload"
        :disabled="loading"
        @click="$emit('reload')"
      >
        <Icon name="refresh" />
        <span>{{ loading ? 'Atualizando…' : 'Atualizar' }}</span>
      </button>
    </header>

    <div v-if="error" class="notice notice--error" role="alert">
      <Icon name="alert" />
      <span>{{ error }}</span>
    </div>

    <div v-else-if="transfers.length === 0" class="empty">
      <p class="empty__line mono">
        <span class="readout__prompt" aria-hidden="true">$</span>
        {{ loading ? 'carregando extrato' : 'nenhum agendamento ainda' }}
        <span class="readout__caret" aria-hidden="true"></span>
      </p>
      <p v-if="!loading" class="empty__hint">As transferências agendadas aparecem aqui.</p>
    </div>

    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th scope="col">Agendada em</th>
            <th scope="col">Transferência</th>
            <th scope="col">Origem</th>
            <th scope="col">Destino</th>
            <th scope="col" class="num">Valor</th>
            <th scope="col" class="num">Taxa</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in transfers" :key="t.id">
            <td class="mono">{{ formatDate(t.schedulingDate) }}</td>
            <td class="mono strong">{{ formatDate(t.transferDate) }}</td>
            <td class="mono">{{ t.sourceAccount }}</td>
            <td class="mono">{{ t.destinationAccount }}</td>
            <td class="mono num strong">{{ formatCurrency(t.amount) }}</td>
            <td class="mono num fee">{{ formatCurrency(t.fee) }}</td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <th scope="row" colspan="4">Total</th>
            <td class="mono num strong">{{ formatCurrency(totals.amount) }}</td>
            <td class="mono num fee">{{ formatCurrency(totals.fee) }}</td>
          </tr>
        </tfoot>
      </table>
    </div>
  </section>
</template>
