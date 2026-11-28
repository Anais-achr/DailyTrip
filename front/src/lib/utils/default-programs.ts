export interface DefaultProgram {
  id: number
  flag: string
  title: string
  activityCount: number
  duration: string
  searchZone: string
  distance: number
  activities: Array<{
    name: string
    latitude: number
    longitude: number
  }>
}

export const defaultPrograms: DefaultProgram[] = [
  {
    id: 1,
    flag: '🇪🇸',
    title: 'Espagne - Madrid',
    activityCount: 5,
    duration: '3 jours',
    searchZone: 'Madrid',
    distance: 50,
    activities: [
      { name: 'Palais royal', latitude: 40.418, longitude: -3.714 },
      { name: 'Musée du Prado', latitude: 40.414, longitude: -3.692 },
      { name: 'Parc du Retiro', latitude: 40.415, longitude: -3.683 }
    ]
  },
  {
    id: 2,
    flag: '🇧🇬',
    title: 'Bulgarie - Sofia',
    activityCount: 4,
    duration: '2 jours',
    searchZone: 'Sofia',
    distance: 50,
    activities: [
      { name: 'Cathédrale', latitude: 42.697, longitude: 23.332 },
      { name: 'Musée', latitude: 42.696, longitude: 23.334 }
    ]
  },
  {
    id: 3,
    flag: '🇳🇴',
    title: 'Norvège - Oslo',
    activityCount: 6,
    duration: '4 jours',
    searchZone: 'Oslo',
    distance: 50,
    activities: [
      { name: 'Musée Viking', latitude: 59.904, longitude: 10.685 },
      { name: 'Palais royal', latitude: 59.917, longitude: 10.727 }
    ]
  },
  {
    id: 4,
    flag: '🇫🇷',
    title: 'France - Paris',
    activityCount: 7,
    duration: '5 jours',
    searchZone: 'Paris',
    distance: 50,
    activities: [
      { name: 'Tour Eiffel', latitude: 48.858, longitude: 2.294 },
      { name: 'Louvre', latitude: 48.861, longitude: 2.337 },
      { name: 'Notre-Dame', latitude: 48.853, longitude: 2.349 }
    ]
  },
  {
    id: 5,
    flag: '🇵🇹',
    title: 'Portugal - Lisbonne',
    activityCount: 5,
    duration: '3 jours',
    searchZone: 'Lisbonne',
    distance: 50,
    activities: [
      { name: 'Belém', latitude: 38.698, longitude: -9.206 },
      { name: 'Alfama', latitude: 38.712, longitude: -9.133 }
    ]
  }
]

