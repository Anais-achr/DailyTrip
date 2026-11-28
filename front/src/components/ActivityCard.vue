<template>
  <div class="card mb-1">
    <div class="card-body">
      <div class="d-flex align-items-start mb-2">
        <div class="bg-secondary text-white rounded-3 d-flex align-items-center justify-content-center me-3"
             style="width: 50px; height: 50px;">
          <i :class="getActivityIcon(activity.types)" class="fs-5"></i>
        </div>
        <div class="flex-grow-1">
          <h5 class="card-title mb-1">{{ activity.name }}</h5>
          <p class="text-muted small mb-1">{{ activity.address }}</p>
        </div>
        <div class="d-flex flex-column align-items-start gap-2">
          <button
              class="btn btn-outline-secondary btn-sm"
              @click="displayMoreInformation = true">
            <i class="bi bi-info-circle"></i>
          </button>

          <button class="btn btn-outline-danger btn-sm mb-2" @click="$emit('remove')">
            <i class="fas fa-trash"></i>
          </button>
        </div>
      </div>
    </div>
  </div>

  <MoreInformation v-if="displayMoreInformation" :suggestion="activity"
                   @closeMoreInformation="displayMoreInformation = false"/>

  <div v-if="activity.travelTime !== undefined && index < total - 1" class="d-flex align-items-center justify-content-between py-3 px-3">
    <div class="d-flex align-items-center">
      <span class="travel-time fw-medium small me-2">{{ activity.travelTime }}</span>
      <div class="d-flex flex-column align-items-center travel-bar">
        <div class="rounded-circle mb-1" style="width: 8px; height: 8px;"></div>
        <div style="width: 2px; height: 30px;"></div>
        <div class="rounded-circle mt-1" style="width: 8px; height: 8px;"></div>
      </div>
    </div>
    <button class="btn btn-outline-secondary btn-sm" @click="$emit('changeOrder')">
      <i class="fas fa-arrows-alt-v"></i>
    </button>
  </div>
  
  <div v-if="activity.travelTime === undefined || index === total - 1" class="d-flex align-items-center justify-content-end p-3">
    <button v-if="index !== total - 1" class="btn btn-outline-secondary btn-sm" @click="$emit('changeOrder')">
      <i class="fas fa-arrows-alt-v"></i>
    </button>
  </div>
</template>

<script setup lang="ts">
import type { Activity } from "@/lib/models/Activity.ts"
import MoreInformation from "@/components/MoreInformation.vue";
import {ref} from "vue";

const { activity, total, index } = defineProps<{ activity: Activity, total: number, index:number }>()
const displayMoreInformation = ref(false)

defineEmits<{
  remove: []
  showInfo: []
  changeOrder: []
}>()

const getActivityIcon = (types: string[]) => {
  if (!types || !Array.isArray(types)) {
    return 'fas fa-map-marker-alt'
  }
  
  if (types.includes('restaurant') || types.includes('food')) {
    return 'fas fa-utensils'
  } else if (types.includes('museum') || types.includes('historical')) {
    return 'fas fa-building'
  } else if (types.includes('park') || types.includes('nature')) {
    return 'fas fa-tree'
  } else {
    return 'fas fa-map-marker-alt'
  }
}
</script>


<style scoped>
.btn-outline-secondary.btn-sm {
  border-color: #f2c0d9 !important;
  color: #e8a4c1 !important;
}

.btn-outline-secondary.btn-sm:hover {
  background-color: #f2c0d9 !important;
  border-color: #f2c0d9 !important;
  color: #fff !important;
}

.btn-outline-danger.btn-sm {
  border-color: #c82333 !important;
  color: #bd2130 !important;
}

.btn-outline-danger.btn-sm:hover {
  background-color: #c82333 !important;
  border-color: #c82333 !important;
  color: #fff !important;
}

.travel-time {
  color: #9d7fd9 !important;
}

.travel-bar > div {
  background-color: #9d7fd9 !important;
}
</style>
