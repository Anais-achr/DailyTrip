import axios from 'axios'
import type { Activity } from '../models/Activity'
import type { ProgramResponse } from '../models/ProgramResponse'
import type { ProgramSave } from '../models/ProgramSave'
import type { Coordinates, SearchParams, FetchResult } from '../models/Search'

// URL du back : variable VITE_API_URL en prod (Vercel), localhost en dev
export const API_BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'

export const saveProgram = async (program: ProgramSave, programId?: number | null): Promise<ProgramResponse> => {
  if (programId) {
    console.log('programId = ', programId)
    const { data } = await axios.put<ProgramResponse>(`${API_BASE_URL}/programs/${programId}`, program)
    return data
  }

  const { data } = await axios.post<ProgramResponse>(`${API_BASE_URL}/programs`, program)
  return data
}

export const fetchProgram = async (programId: number): Promise<ProgramResponse> => {
  const { data } = await axios.get<ProgramResponse>(`${API_BASE_URL}/programs/${programId}`)
  return data
}

export const getAnyActivity = async (id: number | null): Promise<Activity | null> => {
    if (!id) {
        return null
    }
    try {
        const { data } = await axios.get<Activity>(`${API_BASE_URL}/search/anyById?id=${id}`)
        return data
    } catch (error) {
        console.error(`Erreur lors de la récupération de l'activité avec ID ${id}:`, error)
        return null
    }
}

/**
 * Construit les paramètres pour la requête de localisation
 */
const buildLocationParams = (
  city?: string | null,
  latitude?: number | null,
  longitude?: number | null
): URLSearchParams => {
  const params = new URLSearchParams()
  if (city) params.append('city', city)
  if (latitude != null) params.append('latitude', latitude.toString())
  if (longitude != null) params.append('longitude', longitude.toString())
  return params
}

/**
 * Convertit les données de l'API en objet Coordinates
 */
const parseLocationData = (data: any): Coordinates | null => {
  if (data?.latitude && data?.longitude) {
    return {
      latitude: data.latitude,
      longitude: data.longitude,
      country: data.country || undefined,
      city: data.city || undefined
    }
  }
  return null
}

/**
 * Récupère les coordonnées et le pays depuis l'API
 */
export const getLocationInfo = async (
  city?: string | null,
  latitude?: number | null,
  longitude?: number | null
): Promise<Coordinates | null> => {
  try {
    const params = buildLocationParams(city, latitude, longitude)
    const { data } = await axios.get(`${API_BASE_URL}/location-info?${params.toString()}`)
    return parseLocationData(data)
  } catch (error) {
    console.error('Erreur lors de la récupération des informations de localisation:', error)
    return null
  }
}


/**
 * Convertit un label de prix en niveau de prix numérique
 */
export const getPriceLevel = (priceLabel: string | undefined): number | undefined => {
  if (!priceLabel) return undefined
  switch (priceLabel) {
    case 'pas-cher':
      return 1
    case 'intermediaire':
      return 2
    case 'haut-gamme':
      return 3
    default:
      return undefined
  }
}

/**
 * Génère des suggestions depuis l'API search/any
 */
export const generateSuggestions = async (
  limit: number,
  latitude: number,
  longitude: number,
  distance: number,
  excludeIds: number[]
): Promise<Activity[]> => {
  try {
    const url = `${API_BASE_URL}/search/any?limit=${limit}&latitude=${latitude}&longitude=${longitude}&rayon=${distance}`
    const response = await axios.get<Activity[]>(url)

    if (Array.isArray(response.data)) {
      return response.data.filter(activity => activity.id != null && !excludeIds.includes(activity.id))
    }
    return []
  } catch (err) {
    console.error('Erreur lors de la génération des suggestions:', err)
    return []
  }
}

/**
 * Ajoute les paramètres de restaurant à l'URL
 */
const addRestaurantParams = (
  urlParams: URLSearchParams,
  selectedCuisines?: string,
  selectedPrices?: string
): void => {
  if (selectedCuisines) {
    urlParams.append('cuisine', selectedCuisines)
  }
  const price = getPriceLevel(selectedPrices)
  if (price) {
    urlParams.append('price', price.toString())
  }
}

/**
 * Construit les paramètres URL de base pour la recherche
 */
const buildSearchUrlParams = (params: SearchParams): URLSearchParams => {
  const urlParams = new URLSearchParams()
  urlParams.append('limit', '50')
  urlParams.append('latitude', params.latitude!.toString())
  urlParams.append('longitude', params.longitude!.toString())
  urlParams.append('rayon', params.distance.toString())
  params.excludeIds.forEach(id => urlParams.append('exclude', id.toString()))
  return urlParams
}

/**
 * Construit l'URL de recherche manuelle
 */
export const buildManualSearchURL = (params: SearchParams): string => {
  if (!params.typeSearch || !params.latitude || !params.longitude) {
    return ''
  }

  const baseUrl = `${API_BASE_URL}/search`
  const urlParams = buildSearchUrlParams(params)

  if (params.typeSearch === 'restaurant') {
    addRestaurantParams(urlParams, params.selectedCuisines, params.selectedPrices)
    return `${baseUrl}/restaurant?${urlParams.toString()}`
  } else if (params.typeSearch === 'divertissement' || params.typeSearch === 'lieux-historique') {
    return `${baseUrl}/activity?${urlParams.toString()}`
  }

  return ''
}

/**
 * Construit les paramètres de base pour une recherche d'activités
 */
const buildBaseSearchParams = (
  latitude: number,
  longitude: number,
  distance: number,
  excludeIds: number[]
): URLSearchParams => {
  const params = new URLSearchParams()
  params.append('limit', '50')
  params.append('latitude', latitude.toString())
  params.append('longitude', longitude.toString())
  params.append('rayon', distance.toString())

  excludeIds.forEach(id => params.append('exclude', id.toString()))
  return params
}

/**
 * Construit les URLs pour rechercher les lieux historiques
 */
const buildHistoricalPlacesUrls = (
  baseParams: URLSearchParams
): { chateauUrl: string; culturalUrl: string } => {
  const baseUrl = `${API_BASE_URL}/search/activity`

  const chateauParams = new URLSearchParams(baseParams)
  chateauParams.append('type', 'Château')

  const culturalParams = new URLSearchParams(baseParams)
  culturalParams.append('type', 'Cultural')

  return {
    chateauUrl: `${baseUrl}?${chateauParams.toString()}`,
    culturalUrl: `${baseUrl}?${culturalParams.toString()}`
  }
}

/**
 * Supprime les doublons d'activités basés sur l'ID
 */
const removeDuplicates = (activities: Activity[]): Activity[] => {
  return activities.filter((activity, index, self) =>
    index === self.findIndex(a => a.id === activity.id)
  )
}

/**
 * Trie les activités par distance (croissant)
 */
const sortByDistance = (activities: Activity[]): Activity[] => {
  return [...activities].sort((a, b) => {
    const distA = (a as any).distance || 0
    const distB = (b as any).distance || 0
    return distA - distB
  })
}

/**
 * Fusionne les résultats de plusieurs requêtes
 */
const mergeHistoricalResults = (responses: any[]): Activity[] => {
  const allResults = responses.flatMap(response =>
    Array.isArray(response.data) ? response.data : []
  )
  const uniqueResults = removeDuplicates(allResults)
  const sortedResults = sortByDistance(uniqueResults)
  return sortedResults.slice(0, 50)
}

/**
 * Recherche des lieux historiques (Châteaux + Cultural)
 */
const fetchHistoricalPlaces = async (
  latitude: number,
  longitude: number,
  distance: number,
  excludeIds: number[]
): Promise<Activity[]> => {
  try {
    const baseParams = buildBaseSearchParams(latitude, longitude, distance, excludeIds)
    const { chateauUrl, culturalUrl } = buildHistoricalPlacesUrls(baseParams)

    const responses = await Promise.all([
      axios.get<Activity[]>(chateauUrl),
      axios.get<Activity[]>(culturalUrl)
    ])

    return mergeHistoricalResults(responses)
  } catch (error) {
    console.error('Erreur lors de la recherche de lieux historiques:', error)
    return []
  }
}

/**
 * Récupère ou valide les coordonnées
 */
const ensureCoordinates = async (
  latitude: number | null,
  longitude: number | null,
  searchZone: string
): Promise<{ lat: number; lon: number }> => {
  if (latitude && longitude) {
    return { lat: latitude, lon: longitude }
  }

  const coords = await getLocationInfo(searchZone)
  if (!coords) {
    throw new Error('Impossible de récupérer les coordonnées')
  }

  return { lat: coords.latitude, lon: coords.longitude }
}

/**
 * Effectue une recherche selon le type
 */
const searchByType = async (
  params: SearchParams,
  lat: number,
  lon: number
): Promise<Activity[]> => {
  if (params.typeSearch === 'lieux-historique') {
    return fetchHistoricalPlaces(lat, lon, params.distance, params.excludeIds)
  }

  const searchParams: SearchParams = { ...params, latitude: lat, longitude: lon }
  const url = buildManualSearchURL(searchParams)
  if (!url) {
    throw new Error('URL de recherche invalide')
  }

  const response = await axios.get<Activity[]>(url)
  return Array.isArray(response.data) ? response.data : []
}

/**
 * Recherche manuelle avec filtres
 */
export const fetchManualSearch = async (params: SearchParams): Promise<FetchResult> => {
  if (!params.typeSearch) {
    return { suggestions: [] }
  }

  const { lat, lon } = await ensureCoordinates(params.latitude, params.longitude, params.searchZone)
  const suggestions = await searchByType(params, lat, lon)

  return {
    suggestions,
    coordinates: { latitude: lat, longitude: lon }
  }
}

export const fetchCityData = async (
  searchZone: string,
  latitude: number | null,
  longitude: number | null,
  distance: number,
  excludeIds: number[]
): Promise<FetchResult> => {
  const { lat, lon } = await ensureCoordinates(latitude, longitude, searchZone)
  const suggestions = await generateSuggestions(50, lat, lon, distance, excludeIds)

  return {
    suggestions,
    coordinates: { latitude: lat, longitude: lon }
  }
}

