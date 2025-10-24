<script setup>
import {ref, watch} from 'vue'
import Dialog from 'primevue/dialog'
import Avatar from 'primevue/avatar'
import Tag from 'primevue/tag'
import Button from 'primevue/button'
import Divider from 'primevue/divider'
import {format} from 'date-fns'

const props = defineProps({
    reading: {type: Object, required: true},
    visible: {type: Boolean, default: false}
})

const emit = defineEmits(['close'])

const localReading = ref({...props.reading})
watch(
    () => props.reading,
    (newVal) => {
        localReading.value = {...newVal}
    },
    {immediate: true}
)

function formatDate(date) {
    if (!date) return '-'
    try {
        return format(new Date(date), 'dd.MM.yyyy')
    } catch {
        return date
    }
}

function getKindSeverity(kind) {
    switch (kind) {
        case 'STROM':
            return 'success'
        case 'HEIZUNG':
            return 'danger'
        case 'WASSER':
            return 'info'
        default:
            return 'secondary'
    }
}
</script>

<template>
    <Dialog
        :visible="visible"
        modal
        header="Reading Details"
        :style="{ width: '35rem' }"
        @hide="emit('close')"
    >
        <div class="space-y-5">
            <div class="flex items-center gap-4 border-b pb-3">
                <Avatar
                    icon="pi pi-user"
                    size="large"
                    class="bg-blue-100 text-blue-600"
                    shape="circle"
                />
                <div>
                    <div class="font-semibold text-lg">
                        {{ localReading.customer?.lastName }}, {{ localReading.customer?.firstName }}
                    </div>
                    <div class="text-gray-500 text-sm">
                        {{ localReading.customer?.id }}
                    </div>
                </div>
            </div>

            <div class="text-sm">
                <span class="font-semibold block mb-1">ID</span>
                <div class="text-gray-500 text-sm">
                    {{ localReading.id }}
                </div>
            </div>

            <div class="grid grid-cols-2 gap-4 text-sm">
                <div>
                    <span class="font-semibold block mb-1">Ablesedatum</span>
                    <span>{{ formatDate(localReading.dateOfReading) }}</span>
                </div>

                <div>
                    <span class="font-semibold block mb-1">Zählertyp</span>
                    <Tag
                        :value="localReading.kindOfMeter || '-'"
                        :severity="getKindSeverity(localReading.kindOfMeter)"
                    />
                </div>

                <div>
                    <span class="font-semibold block mb-1">Zählerstand</span>
                    <span>{{ localReading.meterCount }}</span>
                </div>

                <div>
                    <span class="font-semibold block mb-1">Zähler-ID</span>
                    <span>{{ localReading.meterId }}</span>
                </div>

                <div>
                    <span class="font-semibold block mb-1">Ersatz</span>
                    <span>{{ localReading.substitute || '-' }}</span>
                </div>

                <div>
                    <span class="font-semibold block mb-1">Kommentar</span>
                    <span>{{ localReading.comment || '-' }}</span>
                </div>
            </div>

            <Divider/>

            <!-- Footer -->
            <div class="flex justify-end">
                <Button
                    label="Schließen"
                    icon="pi pi-times"
                    severity="secondary"
                    @click="emit('close')"
                />
            </div>
        </div>
    </Dialog>
</template>

<style scoped>
/* Optionales Styling für bessere Lesbarkeit */
.p-dialog .p-dialog-header {
    background-color: #f8fafc;
    font-weight: 600;
}
</style>
