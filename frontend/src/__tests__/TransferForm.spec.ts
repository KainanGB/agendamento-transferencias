import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import TransferForm from '../components/TransferForm.vue'

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

async function fillForm(wrapper: ReturnType<typeof mount>, date = '2099-01-01') {
  await wrapper.find('#sourceAccount').setValue('1234567890')
  await wrapper.find('#destinationAccount').setValue('0987654321')
  await wrapper.find('#amount').setValue('100')
  await wrapper.find('#transferDate').setValue(date)
}

describe('TransferForm', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.useRealTimers()
  })

  it('não chama a API quando os campos são inválidos', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)
    const wrapper = mount(TransferForm)

    await wrapper.find('#sourceAccount').setValue('123')
    await wrapper.find('form').trigger('submit')

    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Informe 10 dígitos.')
  })

  it('mostra alerta e não agenda quando não há taxa aplicável', async () => {
    const message = 'Não há taxa aplicável para uma transferência daqui a 60 dia(s).'
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse(422, { status: 422, message })))
    const wrapper = mount(TransferForm)

    await fillForm(wrapper)
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe(message)
    expect(wrapper.emitted('scheduled')).toBeUndefined()
  })

  it('avisa quando a data está vazia', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)
    const wrapper = mount(TransferForm)

    await fillForm(wrapper, '')
    await wrapper.find('form').trigger('submit')

    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Informe a data.')
  })

  it('ignora a prévia antiga que chega depois da nova', async () => {
    vi.useFakeTimers()
    const respond: ((response: Response) => void)[] = []
    vi.stubGlobal('fetch', vi.fn(() => new Promise<Response>((resolve) => respond.push(resolve))))
    const wrapper = mount(TransferForm)

    await wrapper.find('#amount').setValue('100')
    await vi.advanceTimersByTimeAsync(300)
    await wrapper.find('#amount').setValue('1000')
    await vi.advanceTimersByTimeAsync(300)
    respond[1](jsonResponse(200, { fee: 28 }))
    await vi.advanceTimersByTimeAsync(1)
    respond[0](jsonResponse(200, { fee: 5.5 }))
    await vi.advanceTimersByTimeAsync(1)

    expect(wrapper.find('[data-test="fee"]').text()).toContain('28,00')
  })

  it('emite o agendamento criado', async () => {
    const created = {
      id: 1,
      sourceAccount: '1234567890',
      destinationAccount: '0987654321',
      amount: 100,
      fee: 12,
      transferDate: '2099-01-01',
      schedulingDate: '2098-12-25',
    }
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse(201, created)))
    const wrapper = mount(TransferForm)

    await fillForm(wrapper)
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.emitted('scheduled')?.[0]).toEqual([created])
    expect(wrapper.find('[role="status"]').text()).toContain('R$')
  })
})
