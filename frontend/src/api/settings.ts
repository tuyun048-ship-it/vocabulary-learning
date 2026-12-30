import { request } from './http'
import type { UpdateSettingsPayload, UserSettings } from '@/types/api'

export function getSettings() {
  return request<UserSettings>({
    url: '/settings',
    method: 'GET',
  })
}

export function updateSettings(payload: UpdateSettingsPayload) {
  return request<UserSettings>({
    url: '/settings',
    method: 'PUT',
    data: payload,
  })
}
