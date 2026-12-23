import { onScopeDispose, ref, watch } from 'vue'
import { ApiError, previewFee } from '../api/transfers'

const DEBOUNCE_MS = 300

/**
 * Prévia da taxa vinda da API: a regra fica num lugar só (backend).
 * Cada mudança cancela a consulta anterior, então uma resposta atrasada nunca substitui a atual.
 */
export function useFeePreview(source: () => { amount: number | null; transferDate: string }) {
  const fee = ref<number | null>(null)
  const feeError = ref('')

  let timer: ReturnType<typeof setTimeout> | undefined
  let controller: AbortController | undefined

  function cancel() {
    clearTimeout(timer)
    controller?.abort()
  }

  async function load(amount: number, transferDate: string, signal: AbortSignal) {
    try {
      const value = await previewFee(amount, transferDate, signal)
      if (!signal.aborted) fee.value = value
    } catch (error) {
      if (signal.aborted) return
      feeError.value = error instanceof ApiError ? error.message : 'Não foi possível calcular a taxa.'
    }
  }

  watch(
    () => [source().amount, source().transferDate] as const,
    ([amount, transferDate]) => {
      cancel()
      fee.value = null
      feeError.value = ''
      if (amount === null || !(amount > 0) || !transferDate) return
      const current = new AbortController()
      controller = current
      timer = setTimeout(() => load(amount, transferDate, current.signal), DEBOUNCE_MS)
    },
  )

  onScopeDispose(cancel)

  return { fee, feeError }
}
