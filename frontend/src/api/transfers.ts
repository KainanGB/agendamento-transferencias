export interface Transfer {
  id: number
  sourceAccount: string
  destinationAccount: string
  amount: number
  fee: number
  transferDate: string
  schedulingDate: string
}

export interface ScheduleTransferPayload {
  sourceAccount: string
  destinationAccount: string
  amount: number
  transferDate: string
}

/** Erro devolvido pela API: mensagem geral e, quando houver, erro por campo. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message)
  }
}

const BASE_URL = '/api/transfers'

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(url, init)
  } catch {
    throw new ApiError(0, 'Não foi possível falar com o servidor. Verifique se a API está no ar.')
  }
  if (!response.ok) {
    const body = await response.json().catch(() => ({}))
    throw new ApiError(
      response.status,
      body.message ?? `Erro inesperado (HTTP ${response.status}).`,
      body.fieldErrors ?? {},
    )
  }
  return response.json() as Promise<T>
}

export function listTransfers(): Promise<Transfer[]> {
  return request<Transfer[]>(BASE_URL)
}

export function scheduleTransfer(payload: ScheduleTransferPayload): Promise<Transfer> {
  return request<Transfer>(BASE_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
}

export async function previewFee(
  amount: number,
  transferDate: string,
  signal?: AbortSignal,
): Promise<number> {
  const params = new URLSearchParams({ amount: String(amount), transferDate })
  const { fee } = await request<{ fee: number }>(`${BASE_URL}/fee?${params}`, { signal })
  return fee
}
