<template>
  <div class="modal fade show d-block" tabindex="-1" style="background-color: rgba(0,0,0,0.5);">
    <div class="modal-dialog modal-dialog-centered">
      <div class="modal-content">
        <div class="modal-header justify-content-center">
          <h5 class="modal-title">{{ suggestion.name }}</h5>
        </div>
        <div class="modal-body">
          <div class="row">
            <div class="col-12">
              <p class="card-text">{{ suggestion.description || 'Aucune description disponible.' }}</p>
            </div>
          </div>

          <div class="row mt-3">
            <div class="col-12">
              <div class="d-flex align-items-center gap-5">
                <div class="d-flex align-items-center">
                  <template v-for="_ in starCount" :key="_">
                    <i class="fas fa-star text-warning me-2"></i>
                  </template>
                  <span v-if="suggestion.avgRating" class="ms-3 small text-muted">
                    ({{ suggestion.avgRating.toFixed(1) }})
                  </span>
                </div>
                <div class="d-flex align-items-center">
                  <template v-for="_ in priceLevelCount" :key="_">
                    <i class="bi bi-currency-euro me-2"></i>
                  </template>
                </div>
              </div>
            </div>
          </div>

          <div class="row mt-3">
            <div class="col-12">
              <div class="d-flex align-items-center">
                <i class="fas fa-map-marker-alt text-danger me-2"></i>
                <span class="fs-6">{{ suggestion.address }}</span>
              </div>
            </div>
          </div>

          <div class="row mt-3" v-if="suggestion.cuisines && suggestion.cuisines.length > 0">
            <div class="col-12">
              <div class="d-flex align-items-center flex-wrap">
                <i class="fas fa-utensils text-primary me-2"></i>
                <span v-for="cuisine in suggestion.cuisines" :key="cuisine"
                      class="badge bg-secondary me-1 mb-1">{{ cuisine }}</span>
              </div>
            </div>
          </div>

          <div class="row mt-3">
            <div class="col-12">
              <div class="d-flex align-items-center flex-wrap">
                <span v-if="suggestion.vegan" class="badge bg-success me-1 mb-1">Vegan</span>
                <span v-if="suggestion.vegetarian" class="badge bg-info me-1 mb-1">Vegetarian</span>
                <span v-if="suggestion.gluten" class="badge bg-warning me-1 mb-1">Gluten-free</span>
              </div>
            </div>
          </div>

          <div class="row mt-3" v-if="suggestion.phone || suggestion.website">
            <div class="col-6" v-if="suggestion.phone">
              <div class="d-flex align-items-center">
                <i class="fas fa-phone text-success me-2"></i>
                <span class="small">{{ suggestion.phone }}</span>
              </div>
            </div>
            <div class="col-5" v-if="suggestion.website">
              <div class="d-flex align-items-center">
                <i class="fas fa-globe text-primary me-2"></i>
                <a
                    :href="suggestion.website"
                    target="_blank"
                    class="small text-decoration-none website-link"
                >
                  {{ suggestion.website }}
                </a>

              </div>
            </div>

            <div class="col-12 mt-3" v-if="suggestion.openHours">
              <div class="d-flex text-start">
                <i class="fas fa-clock text-primary me-2 mt-1"></i>
                <div class="flex-grow-1 small text-muted">
                  <div v-if="!isOpenedHours">
                    <strong>{{ todayHours[0] }}</strong> :
                    {{ todayHours[1] }} - {{ todayHours[2] }}
                  </div>

                  <button
                      class="btn btn-outline-primary btn-sm text-decoration-none d-inline-block mt-1"
                      data-bs-toggle="collapse"
                      href="#collapseOpenHours"
                      role="button"
                      @click="isOpenedHours = !isOpenedHours"
                  >
                    {{ isOpenedHours ? "Masquer les horaires" : "Voir tous les horaires" }}
                  </button>

                  <div class="collapse mt-2" id="collapseOpenHours">
                    <div
                        v-for="(hour, index) in formattedOpenHours"
                        :key="index"
                        class="text-start"
                    >
                      <strong>{{ hour[0] }}</strong> :
                      {{ hour[1] }} - {{ hour[2] }}
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button @click="$emit('closeMoreInformation')" type="button" class="btn btn-secondary">Fermer</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from "vue"
import type { Activity } from "@/lib/models/Activity.ts"

const { suggestion } = defineProps<{ suggestion: Activity }>()
defineEmits<{
  'closeMoreInformation': []
}>()

const isOpenedHours = ref(false)

const formattedOpenHours = computed(() =>
    formatOpenHours(suggestion.openHours)
)

const starCount = computed(() => {
  const rating = suggestion.avgRating || 0
  return Math.round(rating)
})

const priceLevelCount = computed(() => {
  return suggestion.priceLevel || 0
})

const today = new Date().toLocaleString("en-US", { weekday: "long" })

const todayHours = computed(() => {
  const found = formattedOpenHours.value.find(
      h => h[0].toLowerCase() === today.toLowerCase()
  )
  return found ?? ["Today", "Closed", ""]
})

const formatOpenHours = (openHours: string): [string, string, string][] => {
  if (!openHours) return []

  const cleaned = openHours.replace(/^\[|\]$/g, "").replace(/'/g, "")
  const lines = cleaned.split(",").map(s => s.trim())

  return lines.map(line => {
    const [day, times] = line.split(":").map(x => x.trim())
    if (!times) return [day, "", ""] as [string, string, string]

    const [start, end] = times.split("-").map(x => x.trim())
    const formatHour = (h: string) => {
      const clean = h.replace(/\D/g, "")
      if (clean.length === 3) return `${clean.slice(0, 1)}:${clean.slice(1)}`
      if (clean.length === 4) return `${clean.slice(0, 2)}:${clean.slice(2)}`
      return h
    }

    return [day, formatHour(start), formatHour(end)] as [string, string, string]
  })
}
</script>


<style scoped>
.modal {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 1055;
}

.website-link {
  word-break: break-all;
  overflow-wrap: anywhere;
}
</style>