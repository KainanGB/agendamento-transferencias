<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ApiError, previewFee, scheduleTransfer, type Transfer } from '../api/transfers'
import { formatCurrency, isValidAccount, todayIso } from '../utils/format'

const emit = defineEmits<{ scheduled: [transfer: Transfer] }>()

const today = todayIso()

const form = reactive({
  sourceAccount: '',
  destinationAccount: '',
  amount: null as number | null,
  transferDate: today,
})

const touched = reactive({ sourceAccount: false, destinationAccount: false, amount: false })
const serverFieldErrors = ref<Record<string, string>>({})
const alertMessage = ref('')
const successMessage = ref('')
const submitting = ref(false)

const fee = ref<number | null>(null)
const feeError = ref('')

const errors = computed(() => {
  const result: Record<string, string> = {}
  if (!isValidAccount(form.sourceAccount)) result.sourceAccount = 'Informe 10 dígitos.'
  if (!isValidAccount(form.destinationAccount)) result.destinationAccount = 'Informe 10 dígitos.'
  else if (form.destinationAccount === form.sourceAccount)
    result.destinationAccount = 'Deve ser diferente da conta de origem.'
  if (form.amount === null || !(form.amount > 0)) result.amount = 'Informe um valor maior que zero.'
  if (!form.transferDate) result.transferDate = 'Informe a data.'
  return result
})

const isValid = computed(() => Object.keys(errors.value).length === 0)

function fieldError(field: keyof typeof touched): string | undefined {
  return serverFieldErrors.value[field] ?? (touched[field] ? errors.value[field] : undefined)
}

function onlyDigits(field: 'sourceAccount' | 'destinationAccount', event: Event) {
  const input = event.target as HTMLInputElement
  form[field] = input.value.replace(/\D/g, '').slice(0, 10)
  input.value = form[field]
}

// Prévia da taxa vinda da API: a regra fica num lugar só (backend).
let previewTimer: ReturnType<typeof setTimeout> | undefined
watch(
  () => [form.amount, form.transferDate] as const,
  ([amount, date]) => {
    clearTimeout(previewTimer)
    fee.value = null
    feeError.value = ''
    if (amount === null || !(amount > 0) || !date) return
    previewTimer = setTimeout(async () => {
      try {
        fee.value = await previewFee(amount, date)
      } catch (error) {
        feeError.value = error instanceof ApiError ? error.message : 'Não foi possível calcular a taxa.'
      }
    }, 300)
  },
)

async function submit() {
  Object.keys(touched).forEach((key) => (touched[key as keyof typeof touched] = true))
  alertMessage.value = ''
  successMessage.value = ''
  serverFieldErrors.value = {}
  if (!isValid.value || form.amount === null) return

  submitting.value = true
  try {
    const transfer = await scheduleTransfer({
      sourceAccount: form.sourceAccount,
      destinationAccount: form.destinationAccount,
      amount: form.amount,
      transferDate: form.transferDate,
    })
    successMessage.value = `Transferência agendada. Taxa cobrada: ${formatCurrency(transfer.fee)}.`
    emit('scheduled', transfer)
    form.sourceAccount = ''
    form.destinationAccount = ''
    form.amount = null
    form.transferDate = today
    Object.keys(touched).forEach((key) => (touched[key as keyof typeof touched] = false))
  } catch (error) {
    if (error instanceof ApiError) {
      alertMessage.value = error.message
      serverFieldErrors.value = error.fieldErrors
    } else {
      alertMessage.value = 'Erro inesperado ao agendar a transferência.'
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <form class="card form" novalidate @submit.prevent="submit">
    <h2>Nova transferência</h2>

    <div class="field">
      <label for="sourceAccount">Conta de origem</label>
      <input
        id="sourceAccount"
        :value="form.sourceAccount"
        inputmode="numeric"
        placeholder="XXXXXXXXXX"
        autocomplete="off"
        :aria-invalid="!!fieldError('sourceAccount')"
        @input="onlyDigits('sourceAccount', $event)"
        @blur="touched.sourceAccount = true"
      />
      <small v-if="fieldError('sourceAccount')" class="error">{{ fieldError('sourceAccount') }}</small>
    </div>

    <div class="field">
      <label for="destinationAccount">Conta de destino</label>
      <input
        id="destinationAccount"
        :value="form.destinationAccount"
        inputmode="numeric"
        placeholder="XXXXXXXXXX"
        autocomplete="off"
        :aria-invalid="!!fieldError('destinationAccount')"
        @input="onlyDigits('destinationAccount', $event)"
        @blur="touched.destinationAccount = true"
      />
      <small v-if="fieldError('destinationAccount')" class="error">
        {{ fieldError('destinationAccount') }}
      </small>
    </div>

    <div class="row">
      <div class="field">
        <label for="amount">Valor (R$)</label>
        <input
          id="amount"
          v-model.number="form.amount"
          type="number"
          min="0.01"
          step="0.01"
          placeholder="0,00"
          :aria-invalid="!!fieldError('amount')"
          @blur="touched.amount = true"
        />
        <small v-if="fieldError('amount')" class="error">{{ fieldError('amount') }}</small>
      </div>

      <div class="field">
        <label for="transferDate">Data da transferência</label>
        <input id="transferDate" v-model="form.transferDate" type="date" :min="today" />
      </div>
    </div>

    <p class="fee" aria-live="polite">
      <span>Taxa</span>
      <strong v-if="fee !== null" data-test="fee">{{ formatCurrency(fee) }}</strong>
      <span v-else-if="feeError" class="error" data-test="fee-error">{{ feeError }}</span>
      <span v-else class="muted">informe valor e data</span>
    </p>

    <div v-if="alertMessage" class="alert alert-error" role="alert">{{ alertMessage }}</div>
    <div v-if="successMessage" class="alert alert-success" role="status">{{ successMessage }}</div>

    <button type="submit" :disabled="submitting">
      {{ submitting ? 'Agendando…' : 'Agendar transferência' }}
    </button>
  </form>
</template>
