<template>
  <div class="min-vh-100" style="background-color: rgba(255,212,110,0.27)">
    <header>
      <div class="container py-4">
        <div class="text-center mb-4">
          <h1 class="display-2 fw-bold mb-0">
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
          <div class="col-md-2 mb-3 d-flex align-items-end">
            <button @click="goToCreateProgram" class="btn btn-primary btn-lg w-100">
              <i class="fas fa-search me-2"></i>
              Rechercher
            </button>
          </div>
        </div>
      </div>
    </header>

    <div class="container py-4">
      <h2 class="mb-3 fw-bold">Nos programmes du moment</h2>
      <div class="row g-4">
        <div class="col-md-4 col-lg-3" v-for="program in featuredPrograms" :key="program.id">
          <div class="card h-100 shadow-lg" style="cursor: pointer;" @click="goToCreateProgram">
            <div class="card-body p-3">
              <div class="d-flex align-items-center mb-2">
                <span class="fs-4 me-2">{{ program.flag }}</span>
                <h5 class="card-title mb-0">{{ program.title }}</h5>
              </div>
              <div style="height: 150px; background-color: #f5f5f5; border-radius: 8px; position: relative; overflow: hidden; margin-bottom: 10px;">
                <RouteMap :activities="program.activities" :preview="true" />
              </div>

            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import RouteMap from '@/components/RouteMap.vue'
import { defaultPrograms } from '../lib/utils/default-programs'

const searchZone = ref('Paris')
const distance = ref(50)

const featuredPrograms = ref(defaultPrograms)

const goToCreateProgram = () => {
  const params = new URLSearchParams({
    searchZone: searchZone.value?.trim() ?? '',
    distance: String(distance.value ?? '')
  })
  window.location.href = `/create.html?${params.toString()}`
}
</script>

<style scoped>
.card:hover {
  transform: translateY(-5px);
  transition: transform 0.2s;
}
</style>

