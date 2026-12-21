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
  <section aria-labelledby="statement-title">
    <header class="d-flex align-items-center gap-3 mb-3" style="min-height: 46px">
      <h2 id="statement-title" class="h3 mb-0">Extrato de agendamentos</h2>
      <span v-if="transfers.length" class="badge rounded-pill bg-primary-subtle text-primary-emphasis font-monospace">
        {{ transfers.length }}
      </span>
      <button
        type="button"
        class="btn btn-link ms-auto d-inline-flex align-items-center gap-2"
        :disabled="loading"
        @click="$emit('reload')"
      >
        <Icon name="refresh" />
        <span>{{ loading ? 'Atualizando…' : 'Atualizar' }}</span>
      </button>
    </header>

    <div v-if="error" class="alert alert-danger d-flex gap-2" role="alert">
      <Icon name="alert" class="mt-1" />
      <span>{{ error }}</span>
    </div>

    <div v-else-if="transfers.length === 0" class="card text-center py-5 px-4">
      <p class="font-monospace small mb-0">
        <span class="readout__prompt" aria-hidden="true">$</span>
        {{ loading ? 'carregando extrato' : 'nenhum agendamento ainda' }}
        <span class="caret ms-1" aria-hidden="true"></span>
      </p>
      <p v-if="!loading" class="small text-body-secondary mt-2 mb-0">As transferências agendadas aparecem aqui.</p>
    </div>

    <div v-else class="card statement-table">
      <div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
          <thead>
            <tr>
              <th scope="col">Agendada em</th>
              <th scope="col">Transferência</th>
              <th scope="col">Origem</th>
              <th scope="col">Destino</th>
              <th scope="col" class="text-end">Valor</th>
              <th scope="col" class="text-end">Taxa</th>
            </tr>
          </thead>
          <tbody class="font-monospace small tabular">
            <tr v-for="t in transfers" :key="t.id">
              <td>{{ formatDate(t.schedulingDate) }}</td>
              <td class="text-body-emphasis">{{ formatDate(t.transferDate) }}</td>
              <td>{{ t.sourceAccount }}</td>
              <td>{{ t.destinationAccount }}</td>
              <td class="text-end text-body-emphasis">{{ formatCurrency(t.amount) }}</td>
              <td class="text-end fee">{{ formatCurrency(t.fee) }}</td>
            </tr>
          </tbody>
          <tfoot class="small">
            <tr>
              <th scope="row" colspan="4">Total</th>
              <td class="text-end font-monospace tabular text-body-emphasis">{{ formatCurrency(totals.amount) }}</td>
              <td class="text-end font-monospace tabular fee">{{ formatCurrency(totals.fee) }}</td>
            </tr>
          </tfoot>
        </table>
      </div>
    </div>
  </section>
</template>
