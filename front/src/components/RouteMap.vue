<template>
  <div :id="mapId" :style="`height: ${preview ? '100%' : '350px'}; width: 100%;`"></div>
</template>

<script setup lang="ts">
import {onMounted, onUnmounted, ref, watch, nextTick} from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {Activity} from '../lib/models/Activity.ts'

interface ActivityPreview {
  name: string
  latitude: number
  longitude: number
}

const props = defineProps<{ 
  activities: Activity[] | ActivityPreview[]
  preview?: boolean 
}>()

const preview = props.preview ?? false

const mapId = ref(`${preview ? 'preview-map' : 'route-map'}-${Math.random().toString(36).substring(2, 11)}`)

let map: L.Map | null = null
let markers: L.Marker[] = []
let polyline: L.Polyline | null = null

const initMap = () => {
  if (map) return
  if (preview && props.activities.length === 0) return

  if (preview && props.activities.length > 0) {
    const centerLat = props.activities.reduce((sum, a) => sum + (a.latitude || 0), 0) / props.activities.length
    const centerLon = props.activities.reduce((sum, a) => sum + (a.longitude || 0), 0) / props.activities.length
    map = L.map(mapId.value, { zoomControl: false }).setView([centerLat, centerLon], 12)
  } else {
    map = L.map(mapId.value, { zoomControl: false }).setView([48.8566, 2.3522], 13)
  }

  // Tuiles OpenStreetMap (gratuites, sans clé) : l'attribution est obligatoire
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(map)
}

const clearMap = () => {
  markers.forEach(marker => marker.remove())
  markers = []
  if (polyline) {
    polyline.remove()
    polyline = null
  }
}

const getMarkerColor = (index: number, total: number): string => {
  if (index === 0) return '#28a745'
  if (index === total - 1 && total > 1) return '#498fc3'
  return '#e50505'
}

const createMarker = (activity: Activity | ActivityPreview, index: number): L.Marker | null => {
  if (!activity.latitude || !activity.longitude) return null

  const latlng = L.latLng(activity.latitude, activity.longitude)
  const backgroundColor = getMarkerColor(index, props.activities.length)
  const markerSize = preview ? 20 : 30
  const fontSize = preview ? '10px' : 'inherit'

  return L.marker(latlng, {
    icon: L.divIcon({
      className: 'custom-marker',
      html: `<div style="background-color: ${backgroundColor}; color: white; border-radius: 50%; width: ${markerSize}px; height: ${markerSize}px; display: flex; align-items: center; justify-content: center; font-weight: bold; border: 2px solid white; box-shadow: 0 2px 4px rgba(0,0,0,0.3); font-size: ${fontSize};">${index + 1}</div>`,
      iconSize: [markerSize, markerSize],
      iconAnchor: [markerSize / 2, markerSize / 2],
    }),
  })
}

const addMarkers = (): L.LatLng[] => {
  const latlngs: L.LatLng[] = []

  props.activities.forEach((activity, index) => {
    const marker = createMarker(activity, index)
    if (marker && map) {
      marker.addTo(map)
      markers.push(marker)
      latlngs.push(L.latLng(activity.latitude!, activity.longitude!))
    }
  })

  return latlngs
}

const addPolyline = (latlngs: L.LatLng[]) => {
  if (latlngs.length > 1 && map) {
    polyline = L.polyline(latlngs, {
      color: '#043b50',
      weight: preview ? 2 : 3,
      opacity: 0.7,
      smoothFactor: 1,
    }).addTo(map)
  }
}

const fitBoundsToMarkers = () => {
  if (markers.length > 0 && map) {
    const group = new L.FeatureGroup(markers)
    map.fitBounds(group.getBounds().pad(0.1))
  }
}

const updateMap = () => {
  if (!map) {
    initMap()
    if (!map) return
  }

  clearMap()

  if (props.activities.length === 0) {
    if (map) map.setView([48.8566, 2.3522], 13)
    return
  }

  const latlngs = addMarkers()
  addPolyline(latlngs)
  fitBoundsToMarkers()
}

watch(() => props.activities, updateMap, { deep: true })

onMounted(async () => {
  if (preview) {
    await nextTick()
  }
  initMap()
  updateMap()
})

onUnmounted(() => {
  if (map) {
    map.remove()
    map = null
  }
})
</script>

<style scoped>
:deep([id^="route-map-"]),
:deep([id^="preview-map-"]) {
  border-radius: 8px;
  overflow: hidden;
}
</style>
