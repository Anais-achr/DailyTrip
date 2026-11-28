<template>
  <div class="min-vh-100 bg-gradient">
    <header>
      <div class="container py-4">
        <div class="text-center mb-4">
          <h1 class="display-2 fw-bold mb-0"
              @click="goToHome"
          >
            DailyTrip
          </h1>
        </div>
        <div class="row justify-content-center">
          <div class="col-md-3 mb-3">
            <label class="form-label fw-medium">Zone de recherche</label>
            <input type="text"
                   v-model="searchZone"
                   placeholder="Paris"
                   class="form-control form-control-lg">
          </div>
          <div class="col-md-3 mb-3">
            <label class="form-label fw-medium">Distance</label>
            <select v-model="distance" class="form-control form-control-lg">
              <option value=10>Ville</option>
              <option value=50>Région</option>
              <option value=500>Pays</option>
            </select>
          </div>
        </div>
      </div>
    </header>

    <div class="container-fluid py-4">
      <div class="row bg">
        <div class="col-lg-6">
          <div class="card h-100">
            <div class="card-body">
              <h2 class="section-title">Votre programme</h2>

              <ActivityCard
                  v-for="(activity, index) in activities"
                  :key="index"
                  :index="index"
                  :total="activities.length"
                  :activity="activity"
                  @remove="removeActivity(index)"
                  @changeOrder="changeOrderActivity(index)"
              />

              <Loader v-if="isLoadingTravelTime && !isLoadingAI" container-class="text-center mb-3" />

              <div class="mb-4">
                <Loader v-if="isLoadingAI" container-class="text-center mb-3" />
                <div v-else class="row g-2">
                  <div class="col-6">
                    <button @click="addRestaurantFromAI" class="btn btn-animated-rgb btn-lg w-100">
                      <i class="fas fa-plus me-1"></i>
                      <i class="fas fa-utensils me-2"></i>
                      ajouter un restaurant
                    </button>
                  </div>
                  <div class="col-6">
                    <button @click="addActivityFromAI" class="btn btn-animated-rgb btn-lg w-100">
                      <i class="fas fa-plus me-1"></i>
                      <i class="bi bi-person-walking"></i>
                      ajouter une activité
                    </button>
                  </div>
                </div>
              </div>
                <h3 class="section-title">Informations sur la journée</h3>
                  <RouteMap :activities="activities"/>
                  <div class="d-flex gap-2 justify-content-end mt-3">
                    <button class="btn btn-primary">Partager</button>
                    <button class="btn btn-danger">Exporter en PDF</button>
                  </div>
            </div>
          </div>
        </div>

        <div class="col-lg-6">
          <div class="card mb-4">
            <div class="card-body">
              <h3 class="section-title">Recherche manuelle</h3>


              <div class="mb-3">
                <div class="d-flex flex-wrap gap-2">
                  <div v-for="(search, index) in searchTabs" :key="search.id" class="flex-fill">
                    <input
                        type="radio"
                        class="btn-check"
                        :id="'search-' + index"
                        :value="search.id"
                        v-model="typeSearch"
                        autocomplete="off"
                    >
                    <label class="btn btn-outline-primary btn-lg w-100 text-center" :for="'search-' + index">
                      {{ search.name }}
                    </label>
                  </div>
                </div>
              </div>

              <div v-if="typeSearch === 'restaurant'" class="mb-3">
                <div class="mb-3">
                  <label class="form-label fw-medium">Type de cuisine</label>
                  <div class="row g-2">
                    <div class="col-6 col-md-4" v-for="cuisine in cuisineTypes" :key="cuisine.id">
                      <div class="form-check">
                        <input
                            class="form-check-input"
                            type="radio"
                            :value="cuisine.id"
                            v-model="selectedCuisines"
                            :id="'cuisine-' + cuisine.id"
                            :name="'cuisine-radio'"
                        >
                        <label class="form-check-label" :for="'cuisine-' + cuisine.id">
                          {{ cuisine.name }}
                        </label>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="mb-3">
                  <label class="form-label fw-medium">Prix</label>
                  <div class="row">
                    <div class="col-4" v-for="price in priceRanges" :key="price.id">
                      <div class="form-check">
                        <input
                            class="form-check-input"
                            type="radio"
                            :value="price.id"
                            v-model="selectedPrices"
                            :id="'price-' + price.id"
                            :name="'price-radio'"
                        >
                        <label class="form-check-label" :for="'price-' + price.id">
                          {{ price.name }}
                        </label>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <div class="text-center d-flex flex-wrap justify-content-center gap-2 mb-3">
                <button @click="fetchManualSearch()" class="btn btn-primary btn-lg px-5">
                  <i class="bi bi-lightning-charge me-2"></i>
                  Rechercher
                </button>
                <button @click="resetManualSearch()" class="btn btn-secondary btn-lg px-5">
                  <i class="bi bi-arrow-counterclockwise me-2"></i>
                  Réinitialiser
                </button>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-body">
              <div class="d-flex justify-content-between align-items-center mb-3">
                <h3 class="section-title">Suggestion de l'activité suivante</h3>
                <button @click="refreshSuggestions" class="btn btn-outline-secondary btn-sm">
                  <i class="fas fa-sync-alt"></i>
                </button>
              </div>

              <div style="max-height: 500px; overflow-y: auto;">
                <Loader v-if="isLoadingSuggestions" container-class="text-center py-4" />

                <div v-else class="row g-3">
                  <div class="col-md-6"
                       v-for="(suggestion, index) in suggestions" :key="index">
                    <SuggestionCard
                        :suggestion="suggestion"
                        @add-to-program="addSuggestionToProgram(suggestion)"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, ref, watch} from 'vue'
import {formatTime} from "../lib/services/utils.ts"
import axios from 'axios'
import ActivityCard from '@/components/ActivityCard.vue'
import SuggestionCard from '@/components/SuggestionCard.vue'
import RouteMap from '@/components/RouteMap.vue'
import Loader from '@/components/Loader.vue'
import {Activity} from "../lib/models/Activity.ts"
import {
  fetchManualSearch as fetchManualSearchUtil,
  fetchCityData as fetchCityDataUtil,
  saveProgram as saveProgramUtil,
  fetchProgram as fetchProgramUtil,
  getLocationInfo,
  getAnyActivity
} from '../lib/services/fetchUtils'
import type {SearchParams, Coordinates} from '../lib/models/Search'
import type {ProgramSave} from '../lib/models/ProgramSave'
import {getProgramIdFromCookie, setProgramIdCookie, clearProgramIdCookie} from '@/lib/services/cookies'
import {
  buildProgramRequest,
  restoreActivitiesFromJson,
  recalculateAllTravelTimes
} from '../lib/services/programService'
import { SEARCH_TABS, CUISINE_TYPES, PRICE_RANGES } from '../lib/constants/searchFilters'

const searchZone = ref('Paris')
const distance = ref(50)
const latitude = ref<number | null>(null)
const longitude = ref<number | null>(null)
const country = ref<string | null>(null)
const typeSearch = ref()
const selectedCuisines = ref<string | undefined>(undefined)
const selectedPrices = ref<string | undefined>(undefined)
const activities = ref<Activity[]>([])
const suggestionsRestaurants = ref<any[]>([])
const suggestionsActivities = ref<any[]>([])
const isLoadingTravelTime = ref(false)
const isLoadingSuggestions = ref(false)
const isLoadingAI = ref(false)
const programId = ref<number | null>(null)
const isRestoringProgram = ref(false)

const searchTabs = SEARCH_TABS
const cuisineTypes = CUISINE_TYPES
const priceRanges = PRICE_RANGES

/**
 * Computed property qui retourne le tableau de suggestions approprié
 * en fonction du type de recherche sélectionné
 */
const suggestions = computed(() => {
  if (typeSearch.value === 'restaurant') {
    return suggestionsRestaurants.value
  } else if (typeSearch.value === 'lieux-historique') {
    return suggestionsActivities.value
  }
  return suggestionsRestaurants.value.length > 0 ? suggestionsRestaurants.value : suggestionsActivities.value
})

/**
 * Applique les paramètres de recherche depuis l'URL (query parameters)
 * Lit les paramètres 'searchZone' et 'distance' depuis l'URL et les applique aux refs correspondantes
 */
const applyInitialSearchFromQuery = () => {
  const params = new URLSearchParams(window.location.search)
  const zone = params.get('searchZone')
  const distanceParam = params.get('distance')

  if (zone && zone.trim().length > 0) {
    searchZone.value = zone
  }

  if (distanceParam) {
    const parsed = Number(distanceParam)
    if (!Number.isNaN(parsed) && parsed > 0) {
      distance.value = parsed
    }
  }
}



/**
 * Construit l'objet ProgramSave à partir des activités et paramètres actuels
 */
const buildProgramRequestLocal = (): ProgramSave => {
  return buildProgramRequest(activities.value, searchZone.value, distance.value)
}

/**
 * Sauvegarde le programme actuel dans la base de données
 * Ne fait rien si un programme est en cours de restauration pour éviter les conflits
 */
const persistProgram = async () => {
  if (isRestoringProgram.value) {
    return
  }

  const program = buildProgramRequestLocal()
  const response = await saveProgramUtil(program, programId.value)
  programId.value = response.id
  setProgramIdCookie(response.id)
}


/**
 * Convertit une Activity en objet suggestion
 */
const activityToSuggestion = (act: Activity) => {
  return {
    id: act.id,
    name: act.name,
    latitude: act.latitude,
    longitude: act.longitude,
    address: act.address,
    openHours: act.openHours,
    awards: act.awards,
    vegan: act.vegan,
    gluten: act.gluten,
    vegetarian: act.vegetarian,
    avgRating: act.avgRating,
    priceLevel: act.priceLevel,
    cuisines: act.cuisines,
    phone: act.phone,
    description: act.description,
    website: act.website,
    types: act.types,
    resultType: act.resultType
  }
}

/**
 * Ajoute une activité au bon tableau de suggestions
 */
const addToSuggestions = (activity: Activity) => {
  const suggestion = activityToSuggestion(activity)
  if (activity.cuisines && activity.cuisines.length > 0) {
    suggestionsRestaurants.value.push(suggestion)
  } else {
    suggestionsActivities.value.push(suggestion)
  }
}

/**
 * Supprime une activité du programme et l'ajoute aux suggestions appropriées
 * Recalcule les temps de trajet si nécessaire
 */
const removeActivity = async (index: number) => {
  const act = activities.value[index] as Activity
  if (!act) return

  addToSuggestions(act)
  activities.value.splice(index, 1)

  if (activities.value.length > 1) {
    await recalculateAllTravelTimesLocal()
  } else if (activities.value.length === 1) {
    activities.value[0].travelTime = undefined
  }
  
  await persistProgram()
}

/**
 * Recalcule tous les temps de trajet entre les activités du programme
 * Met à jour l'état de chargement pendant le calcul
 */
const recalculateAllTravelTimesLocal = async () => {
  isLoadingTravelTime.value = true
  try {
    activities.value = await recalculateAllTravelTimes(activities.value, getTravelTime)
  } finally {
    isLoadingTravelTime.value = false
  }
}

/**
 * Change l'ordre de deux activités consécutives dans le programme
 * Échange l'activité à l'index donné avec celle qui suit
 * Recalcule les temps de trajet après l'échange
 */
const changeOrderActivity = async (index: number) => {
  if (index >= 0 && index < activities.value.length - 1) {
    activities.value.forEach(activity => {
      activity.travelTime = undefined
    })

    const temp = activities.value[index]
    activities.value[index] = activities.value[index + 1]
    activities.value[index + 1] = temp

    await recalculateAllTravelTimesLocal()
    await persistProgram()
  }
}


/**
 * Ajoute une activité au programme
 * Calcule le temps de trajet depuis la dernière activité si le programme n'est pas vide
 */
const addActivityToProgram = async (entry: Activity) => {
  if (activities.value.length >= 1) {
    const act = activities.value[activities.value.length - 1]
    const actCoord: Coordinates = {latitude: act.latitude, longitude: act.longitude}
    const suggestionCoord: Coordinates = {latitude: entry.latitude, longitude: entry.longitude}

    isLoadingTravelTime.value = true
    try {
      const traveltime = await getTravelTime(actCoord, suggestionCoord)
      activities.value[activities.value.length - 1].travelTime = formatTime(traveltime)
    } finally {
      isLoadingTravelTime.value = false
    }
  }

  activities.value.push({
    ...entry,
    travelTime: undefined
  })
  await persistProgram()
}

/**
 * Ajoute une suggestion au programme et la retire des listes de suggestions
 * @param {any} suggestion - La suggestion à ajouter au programme
 */
const addSuggestionToProgram = async (suggestion: any) => {
  await addActivityToProgram(suggestion as Activity)
  
  const filterFn = (s: any) => {
    if (s.id && suggestion.id) {
      return s.id !== suggestion.id
    }
    return !(s.name === suggestion.name && 
             s.latitude === suggestion.latitude && 
             s.longitude === suggestion.longitude)
  }
  
  suggestionsRestaurants.value = suggestionsRestaurants.value.filter(filterFn)
  suggestionsActivities.value = suggestionsActivities.value.filter(filterFn)
}


/**
 * Calcule le temps de trajet entre deux points géographiques
 */
const getTravelTime = async (start: Coordinates, end: Coordinates) => {
  if (!start || !end) {
    return;
  }
  const url = `http://localhost:8080/api/travel-time?startLatitude=${start.latitude}&startLongitude=${start.longitude}&endLatitude=${end.latitude}&endLongitude=${end.longitude}`
  const {data} = await axios.get(url)
  return data.time
}

/**
 * Vérifie et met à jour la localisation si nécessaire
 */
const isLocationOk = async () => {
  if (!latitude.value || !longitude.value || !country.value) {
    await updateLocation()
  }
  if (!searchZone.value || !country.value) {
    console.error('Ville ou pays non défini')
    return false
  }
  return true
}

/**
 * Récupère les coordonnées d'une activité générée par l'IA
 */
const fetchActivityCoordinates = async (activityName: string) => {
  const params = new URLSearchParams()
  params.append('name', activityName)
  params.append('city', searchZone.value)
  params.append('country', country.value!)
  const { data } = await axios.get(`http://localhost:8080/api/coordinates/activity?${params.toString()}`)
  return data
}

/**
 * Fonction factory pour créer un objet Activity avec des valeurs par défaut
 */
const createEmptyActivity = (options: {
  name: string
  latitude: number
  longitude: number
  description?: string
  types?: string[]
  resultType?: string
}): Activity => {
  return {
    name: options.name,
    latitude: options.latitude,
    longitude: options.longitude,
    address: '',
    openHours: '',
    awards: '',
    vegan: false,
    gluten: false,
    vegetarian: false,
    avgRating: 0,
    priceLevel: 0,
    cuisines: [],
    phone: '',
    description: options.description || '',
    website: '',
    types: options.types || ['touristic'],
    resultType: options.resultType || 'ai-generated',
    travelTime: undefined
  }
}

/**
 * Crée un objet Activity depuis les données IA
 */
const createActivityFromAI = (activityData: any, coords: any): Activity => {
  return createEmptyActivity({
    name: activityData.name,
    latitude: coords.latitude,
    longitude: coords.longitude,
    description: activityData.type || '',
    types: [activityData.type || 'touristic'],
    resultType: 'ai-generated'
  })
}

/**
 * Récupère les activités générées par l'IA depuis l'API
 */
const fetchAIActivitiesData = async (count: number) => {
  const params = new URLSearchParams()
  params.append('quantity', Math.min(count, 5).toString())
  params.append('city', searchZone.value)
  params.append('country', country.value!)

  const url = `http://localhost:8080/api/ai/activity?${params.toString()}`
  const { data } = await axios.get(url)
  
  return data && Array.isArray(data) ? data : []
}

/**
 * Convertit les données IA en objets Activity avec coordonnées
 */
const processAIActivitiesData = async (activitiesData: any[]) => {
  const generatedActivities: Activity[] = []
  for (const activityData of activitiesData) {
      const coords = await fetchActivityCoordinates(activityData.name)
      generatedActivities.push(createActivityFromAI(activityData, coords))
    }
  return generatedActivities
}

/**
 * Génère plusieurs activités via l'IA et remplace les suggestions
 */
const generateActivitiesFromAI = async (count: number = 7) => {
  isLoadingSuggestions.value = true
  try {
    if (!await isLocationOk()) return

    const activitiesData = await fetchAIActivitiesData(count)
    if (activitiesData.length === 0) return

    const generatedActivities = await processAIActivitiesData(activitiesData)
    suggestionsActivities.value = generatedActivities.filter(a => a.resultType === 'ai-generated')
  } finally {
    isLoadingSuggestions.value = false
  }
}

/**
 * Construit les paramètres de recherche pour la requête
 */
const buildSearchParams = (): SearchParams => {
  const excludeIds = activities.value
    .map((a: Activity) => a.id)
    .filter((id: number | undefined): id is number => id != null)

  return {
    latitude: null,
    longitude: null,
    distance: distance.value,
    searchZone: searchZone.value,
    typeSearch: typeSearch.value,
    selectedCuisines: selectedCuisines.value,
    selectedPrices: selectedPrices.value,
    excludeIds
  }
}

/**
 * Effectue une recherche de restaurants et met à jour les suggestions
 */
const searchRestaurants = async () => {
  isLoadingSuggestions.value = true
  try {
    const searchParams = buildSearchParams()
    const result = await fetchManualSearchUtil(searchParams)
    
    suggestionsRestaurants.value = result.suggestions
    
    if (result.coordinates) {
      await updateLocation(result.coordinates)
    }
  } catch (err: any) {
    suggestionsRestaurants.value = []
  } finally {
    isLoadingSuggestions.value = false
  }
}

/**
 * Effectue une recherche manuelle avec les filtres (type, cuisine, prix)
 */
const fetchManualSearch = async (forceReload: boolean = true) => {
  if (!typeSearch.value) return

  if (typeSearch.value === 'lieux-historique') {
    if (suggestionsActivities.value.length === 0 || forceReload) {
      await generateActivitiesFromAI(7)
    }
    return
  }

  if (suggestionsRestaurants.value.length > 0 && !forceReload) {
    return
  }

  await searchRestaurants()
}

/**
 * Récupère les suggestions d'activités pour la zone de recherche actuelle
 * Met à jour les suggestions et la localisation (coordonnées et pays)
 */
const fetchCityData = async () => {
  try {
    isLoadingSuggestions.value = true

    const excludeIds = activities.value.map((a: Activity) => a.id).filter((id: number | undefined): id is number => id != null)

    const result = await fetchCityDataUtil(
        searchZone.value,
        null,
        null,
        distance.value,
        excludeIds
    )
    suggestionsRestaurants.value = result.suggestions

    if (result.coordinates) {
      await updateLocation(result.coordinates)
    }
  } finally {
    isLoadingSuggestions.value = false
  }
}

/**
 * Réinitialise les filtres de recherche manuelle et relance une recherche générale
 * Remet à zéro le type de recherche, les cuisines et les prix sélectionnés
 */
const resetManualSearch = async () => {
  typeSearch.value = undefined
  selectedCuisines.value = undefined
  selectedPrices.value = undefined
  
  suggestionsRestaurants.value = []
  suggestionsActivities.value = []

  await fetchCityData()
}

/**
 * Rafraîchit les suggestions selon le contexte actuel
 * Utilise la recherche manuelle si un type est sélectionné, sinon la recherche générale
 */
const refreshSuggestions = async () => {
  if (typeSearch.value) {
    await fetchManualSearch(true)
  } else {
    await fetchCityData()
  }
}

/**
 * Redirige l'utilisateur vers la page d'accueil
 */
const goToHome = () => {
  window.location.href = '/index.html'
}

/**
 * Met à jour les coordonnées (latitude, longitude) et le pays
 * Fonction réutilisable qui peut être appelée de différentes manières :
 * - Sans paramètre : utilise searchZone.value pour récupérer les infos
 * - Avec une ville (string) : récupère les coordonnées et le pays depuis la ville
 * - Avec des coordonnées (Coordinates) : met à jour directement depuis l'objet
 * 
 * @param {string | Coordinates | null | undefined} cityOrCoordinates - La ville, les coordonnées, ou rien (utilise searchZone)
 */
const updateLocation = async (cityOrCoordinates?: string | Coordinates | null) => {
  let locationInfo: Coordinates | null = null

  if (!cityOrCoordinates) {
    if (!searchZone.value || searchZone.value.trim().length === 0) {
      return
    }
    locationInfo = await getLocationInfo(searchZone.value)
  } else if ((cityOrCoordinates as Coordinates).latitude !== undefined) {
    locationInfo = cityOrCoordinates as Coordinates
  } else {
    locationInfo = await getLocationInfo(cityOrCoordinates as string)
  }

  if (locationInfo) {
    latitude.value = locationInfo.latitude
    longitude.value = locationInfo.longitude
    if (locationInfo.country) {
      country.value = locationInfo.country
    }
  }
}

/**
 * Récupère une activité générée par l'IA depuis l'API complète
 */
const fetchCompleteAIActivity = async () => {
  const program = buildProgramRequestLocal()
  const params = new URLSearchParams()
  params.append('city', searchZone.value)
  params.append('country', country.value!)
  params.append('json', program.activitiesJson)

  const { data } = await axios.get(`http://localhost:8080/api/ai/complet/activity?${params.toString()}`)
  return data
}

/**
 * Crée une Activity à partir des données IA et de ses coordonnées
 */
const createActivityWithCoords = async (activityData: any) => {
  const coords = await fetchActivityCoordinates(activityData.name)
  
  return createEmptyActivity({
    name: activityData.name,
    latitude: coords.latitude,
    longitude: coords.longitude,
    description: activityData.type || '',
    types: [activityData.type || 'touristic'],
    resultType: 'ai-generated'
  })
}

/**
 * Génère et ajoute une activité créée par l'IA au programme
 */
const addActivityFromAI = async () => {
  if (!country.value) return

  isLoadingAI.value = true
  try {
    const activityData = await fetchCompleteAIActivity()
    const newActivity = await createActivityWithCoords(activityData)
    await addActivityToProgram(newActivity)
  } finally {
    isLoadingAI.value = false
  }
}

/**
 * Récupère un restaurant généré par l'IA depuis l'API complète
 */
const fetchCompleteAIRestaurant = async () => {
  const program = buildProgramRequestLocal()
  const params = new URLSearchParams()
  params.append('latitude', latitude.value!.toString())
  params.append('longitude', longitude.value!.toString())
  params.append('rayon', distance.value.toString())
  params.append('program', program.activitiesJson)

  const { data } = await axios.get(`http://localhost:8080/api/ai/complet/restaurant?${params.toString()}`)
  return data
}

/**
 * Génère et ajoute un restaurant créé par l'IA au programme
 */
const addRestaurantFromAI = async () => {
  if (!latitude.value || !longitude.value) return

  isLoadingAI.value = true
  try {
    const restaurantData = await fetchCompleteAIRestaurant()
    if (!restaurantData.id) return

    const restaurant = await getAnyActivity(restaurantData.id)
    if (!restaurant) return

    await addActivityToProgram(restaurant)
  } finally {
    isLoadingAI.value = false
  }
}

/**
 * Restaure le programme sauvegardé depuis le cookie
 * Récupère l'ID du programme depuis le cookie, puis charge les activités et paramètres sauvegardés
 * Met à jour searchZone, distance et activities
 */
const restoreProgramFromCookie = async () => {
  const storedId = getProgramIdFromCookie()
  if (!storedId) {
    return
  }

  isRestoringProgram.value = true
  try {
    const saved = await fetchProgramUtil(storedId)
    programId.value = saved.id

    if (saved.searchZone) {
      searchZone.value = saved.searchZone
    }

    distance.value = saved.distance

    if (saved.activitiesJson) {
      activities.value = await restoreActivitiesFromJson(saved.activitiesJson)
    } else {
      activities.value = []
    }
  } catch (error) {
    clearProgramIdCookie()
    programId.value = null
  } finally {
    isRestoringProgram.value = false
  }
}

onMounted(async () => {
  await restoreProgramFromCookie()
  applyInitialSearchFromQuery()

  await updateLocation()

  if (!programId.value) {
    const emptyProgram = await saveProgramUtil({
      searchZone: searchZone.value?.trim() ?? '',
      distance: Number(distance.value) || 0,
      activitiesJson: "[]"
    })
    programId.value = emptyProgram.id
    setProgramIdCookie(emptyProgram.id)
  }
  await fetchCityData()
})

watch(activities, () => {
  persistProgram()
}, {deep: true})

watch(distance, () => {
  persistProgram()
})

watch(searchZone, async () => {
  await updateLocation()
  await persistProgram()
})

watch(typeSearch, async () => {
  if (typeSearch.value) {
    await fetchManualSearch(false)
  }
})

defineExpose({
  distance,
  searchZone,
})
</script>


<style scoped>
.section-title {
  font-family: 'Poppins', 'Segoe UI', 'Roboto', 'Helvetica Neue', Arial, sans-serif;
  font-weight: 500;
  font-size: 1.625rem;
  line-height: 1.4;
  color: #212529;
  margin-bottom: 1.5rem;
  padding-bottom: 0.875rem;
  border-bottom: 2px solid #e9ecef;
  position: relative;
  letter-spacing: 0.01em;
  text-transform: none;
}

.section-title::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  width: 80px;
  height: 2px;
  background: linear-gradient(90deg, rgba(127, 255, 212, 0.85) 0%, rgba(215, 181, 255, 0.85) 50%, rgba(255, 200, 170, 0.85) 100%);
  border-radius: 2px;
}

.section-title:first-child {
  margin-top: 0;
}

.btn-outline-secondary.btn-sm {
  border-color: #f2c0d9 !important;
  color: #e8a4c1 !important;
}

.btn-outline-secondary.btn-sm:hover {
  background-color: #f2c0d9 !important;
  border-color: #f2c0d9 !important;
  color: #fff !important;
}
</style>

