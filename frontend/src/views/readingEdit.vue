<script setup>
import {ref, watch} from 'vue'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Dropdown from 'primevue/dropdown'
import Calendar from 'primevue/calendar'
import Button from 'primevue/button'
import Message from 'primevue/message'
import {updateReading} from '../api/readingApi.js'

const props = defineProps({
    reading: Object,
    visible: Boolean
})
const emit = defineEmits(['close', 'save'])

const localReading = ref({
    customer: {id: ''},
    dateOfReading: null,
    kindOfMeter: null,
    meterCount: '',
    meterId: '',
    substitute: false,
    comment: ''
})
const error = ref(null)
const saving = ref(false)

const kindOfMeters = [
    {name: 'Heizung', code: 'HEIZUNG'},
    {name: 'Strom', code: 'STROM'},
    {name: 'Wasser', code: 'WASSER'},
    {name: 'Unbekannt', code: 'UNBEKANNT'}
]

watch(
    () => props.reading,
    (val) => {
        if (!val) return
        const copy = JSON.parse(JSON.stringify(val))
        if (!copy.customer) copy.customer = {id: ''}
        copy.dateOfReading = copy.dateOfReading ? new Date(copy.dateOfReading) : null
        localReading.value = copy
    },
    {immediate: true}
)

const uuidRegex = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const isValidUuid = () => uuidRegex.test(localReading.value.customer?.id || '')

function formatDateForApi(date) {
    if (!date) return null
    const d = new Date(date)
    const y = d.getFullYear()
    const m = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    return `${y}-${m}-${day}`
}

async function saveUpdatedReading() {
    if (!isValidUuid()) {
        error.value = 'Ungültige UUID'
        return
    }

    saving.value = true
    error.value = null
    try {
        const payload = {...localReading.value}
        payload.dateOfReading = formatDateForApi(payload.dateOfReading)
        await updateReading(payload.id, payload)
        emit('save')
        emit('close')
    } catch (e) {
        error.value = e.message
    } finally {
        saving.value = false
    }
}
</script>

<template>
    <Dialog :visible="visible" modal header="Reading bearbeiten" :style="{ width: '30rem' }" @hide="emit('close')">
        <div class="flex flex-col gap-3">
            <Message v-if="error" severity="error">{{ error }}</Message>

            <div>
                <label class="block text-sm font-semibold mb-1">Customer ID</label>
                <InputText v-model="localReading.customer.id" class="w-full"/>
                <small v-if="!isValidUuid()" class="text-red-500">Ungültige UUID</small>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Ablesedatum</label>
                <Calendar v-model="localReading.dateOfReading" showIcon dateFormat="yy-mm-dd" class="w-full"
                          :readonlyInput="true"/>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Zählertyp</label>
                <Dropdown v-model="localReading.kindOfMeter" :options="kindOfMeters" optionLabel="name"
                          optionValue="code" class="w-full"/>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Zählerstand</label>
                <InputText v-model="localReading.meterCount" class="w-full"/>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Zähler-ID</label>
                <InputText v-model="localReading.meterId" class="w-full"/>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Ersatz</label>
                <InputText v-model="localReading.substitute" class="w-full"/>
            </div>

            <div>
                <label class="block text-sm font-semibold mb-1">Kommentar</label>
                <InputText v-model="localReading.comment" class="w-full"/>
            </div>

            <div class="flex justify-end gap-2 mt-4">
                <Button label="Abbrechen" severity="secondary" @click="emit('close')"/>
                <Button label="Speichern" icon="pi pi-check" :loading="saving" :disabled="!isValidUuid()"
                        @click="saveUpdatedReading"/>
            </div>
        </div>
    </Dialog>
</template>
