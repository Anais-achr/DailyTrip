import type { Activity } from '../models/Activity'
import type { ProgramSave } from '../models/ProgramSave'
import { getAnyActivity } from './fetchUtils'
import { formatTime } from './utils'

/**
 * Construit l'objet JSON pour une activité existante en BDD
 */
const buildExistingActivityJson = (activity: Activity, index: number) => {
  const entryType = activity.resultType === 'restaurant' ? 'restaurant' : 'activity'
  return {
    position: index,
    entryType,
    id: activity.id,
    placeId: activity.id,
    ...(activity.activityId && { activityId: activity.activityId }),
    ...(activity.travelTime && { travelTime: activity.travelTime })
  }
}

/**
 * Construit l'objet JSON pour une activité générée par IA
 */
const buildAiActivityJson = (activity: Activity, index: number) => {
  const entryType = activity.resultType === 'restaurant' ? 'restaurant' : 'activity'
  return {
    position: index,
    entryType,
    name: activity.name,
    latitude: activity.latitude,
    longitude: activity.longitude,
    address: activity.address,
    ...(activity.travelTime && { travelTime: activity.travelTime })
  }
}

/**
 * Construit le JSON des activités pour la sauvegarde
 */
export const buildActivitiesJson = (activities: Activity[]): string => {
  const jsonActivities = activities.map((activity, index) =>
    activity.id ? buildExistingActivityJson(activity, index) : buildAiActivityJson(activity, index)
  )
  return JSON.stringify(jsonActivities)
}


export const buildProgramRequest = (
  activities: Activity[],
  searchZone: string,
  distance: number
): ProgramSave => {
  return {
    searchZone: searchZone.trim(),
    distance: Number(distance) || 0,
    activitiesJson: buildActivitiesJson(activities)
  }
}

/**
 * Extrait l'ID de l'activité depuis les données
 */
const extractActivityId = (activityData: any): number | null => {
  return activityData.id || activityData.placeId || activityData.activityId || null
}

/**
 * Restaure une activité qui existe en base de données (avec ID)
 */
export const restoreActivityWithId = async (
    activityData: any,
): Promise<Activity | null> => {
    try {
        const activityIdToFetch = extractActivityId(activityData)
        
        if (!activityIdToFetch) {
            console.warn('Aucun ID trouvé dans activityData')
            return null
        }

        const foundActivity = await getAnyActivity(activityIdToFetch)
        console.log("found = ", foundActivity)

        if (!foundActivity) {
            console.warn(`Activité avec ID ${activityIdToFetch} non trouvée`)
            return null
        }

        return { ...foundActivity as Activity, travelTime: activityData.travelTime }
    } catch (error) {
        console.error(`Erreur lors de la récupération de l'activité:`, error)
        return null
    }
}


/**
 * Crée les valeurs par défaut pour une activité vide
 */
const createEmptyActivityDefaults = () => ({
  id: 0,
  openHours: '',
  awards: '',
  vegan: false,
  gluten: false,
  vegetarian: false,
  avgRating: 0,
  priceLevel: 0,
  cuisines: [],
  phone: '',
  description: '',
  website: '',
  types: []
})

/**
 * Restaure une activité générée par IA (sans ID)
 */
export const restoreAiActivity = (activityData: any): Activity => {
  return {
    ...createEmptyActivityDefaults(),
    name: activityData.name || '',
    latitude: activityData.latitude || 0,
    longitude: activityData.longitude || 0,
    address: activityData.address || '',
    resultType: activityData.entryType || 'activity',
    travelTime: activityData.travelTime
  }
}

/**
 * Transforme les résultats en activités avec positions
 */
const mapResultsToActivities = (
  results: PromiseSettledResult<Activity | null>[],
  parsedActivities: any[]
) => {
  return results
    .map((result, index) => {
      if (result.status === 'fulfilled' && result.value) {
        return { activity: result.value, position: parsedActivities[index]?.position ?? index }
      }
      return null
    })
    .filter((item): item is { activity: Activity; position: number } => item !== null)
}

/**
 * Restaure une seule activité selon son type
 */
const restoreActivity = (activityData: any): Promise<Activity | null> => {
  return activityData.id 
    ? restoreActivityWithId(activityData)
    : Promise.resolve(restoreAiActivity(activityData))
}

/**
 * Parse et restaure les activités depuis le JSON
 */
export const restoreActivitiesFromJson = async (
  activitiesJson: string,
): Promise<Activity[]> => {
  try {
    const parsedActivities = JSON.parse(activitiesJson)
    const promises = parsedActivities.map(restoreActivity)
    const results = await Promise.allSettled(promises)
    
    const restoredActivities = mapResultsToActivities(results, parsedActivities)
    restoredActivities.sort((a, b) => a.position - b.position)
    
    return restoredActivities.map(({ activity }) => activity)
  } catch (parseError) {
    console.error('Erreur lors du parsing du JSON:', parseError)
    return []
  }
}

/**
 * Réinitialise les temps de trajet de toutes les activités
 */
const resetTravelTimes = (activities: Activity[]): void => {
  activities.forEach(activity => {
    activity.travelTime = undefined
  })
}

/**
 * Calcule le temps de trajet entre deux activités
 */
const calculateTravelTimeBetween = async (
  current: Activity,
  next: Activity,
  getTravelTime: (start: { latitude: number; longitude: number }, end: { latitude: number; longitude: number }) => Promise<number | undefined>
): Promise<string | undefined> => {
  if (!current.latitude || !current.longitude || !next.latitude || !next.longitude) {
    return undefined
  }

  try {
    const duration = await getTravelTime(
      { latitude: current.latitude, longitude: current.longitude },
      { latitude: next.latitude, longitude: next.longitude }
    )
    return duration !== undefined ? formatTime(String(duration)) : undefined
  } catch (error) {
    console.error('Erreur lors du calcul du temps de trajet:', error)
    return undefined
  }
}

/**
 * Recalcule tous les temps de trajet entre les activités
 */
export const recalculateAllTravelTimes = async (
  activities: Activity[],
  getTravelTime: (start: { latitude: number; longitude: number }, end: { latitude: number; longitude: number }) => Promise<number | undefined>
): Promise<Activity[]> => {
  if (activities.length < 2) {
    resetTravelTimes(activities)
    return activities
  }

  const updatedActivities = [...activities]
  resetTravelTimes(updatedActivities)

  for (let i = 0; i < updatedActivities.length - 1; i++) {
    const travelTime = await calculateTravelTimeBetween(updatedActivities[i], updatedActivities[i + 1], getTravelTime)
    if (travelTime) {
      updatedActivities[i].travelTime = travelTime
    }
  }

  return updatedActivities
}

