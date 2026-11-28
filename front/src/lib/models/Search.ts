import type { Activity } from './Activity'

export interface Coordinates {
  latitude: number
  longitude: number
  country?: string
  city?: string
}

export interface SearchParams {
  latitude: number | null
  longitude: number | null
  distance: number
  searchZone: string
  typeSearch?: string
  selectedCuisines?: string
  selectedPrices?: string
  excludeIds: number[]
}

export interface FetchResult {
  suggestions: Activity[]
  coordinates?: Coordinates
}

