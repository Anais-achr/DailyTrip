<template>
  <div class="card h-100 position-relative">
    <div class="card-body text-center d-flex flex-column">
      <h5 class="card-title">{{ suggestion.name }}</h5>
      <button
          @click="displayMoreInformation = true"
          class="btn text-primary small mb-3">
        info en plus
      </button>
      <button
          @click="$emit('add-to-program')"
          class="btn btn-primary mt-auto">
        <i class="fas fa-plus me-1"></i>
        Ajouter au programme
      </button>
    </div>

    <MoreInformation v-if="displayMoreInformation" :suggestion="suggestion"
                     @closeMoreInformation="displayMoreInformation = false"/>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type {Activity} from "@/lib/models/Activity.ts"
import MoreInformation from "@/components/MoreInformation.vue";

const {suggestion} = defineProps<{ suggestion: Activity }>()

defineEmits<{
  'add-to-program': []
}>()

const displayMoreInformation = ref(false)
</script>

<style scoped>
</style>
