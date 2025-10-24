<script setup>
import {ref, watch} from 'vue'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Calendar from 'primevue/calendar'
import Dropdown from 'primevue/dropdown'
import Button from 'primevue/button'

const props = defineProps({
    visible: {type: Boolean, default: false},
    reading: {type: Object, required: true},
})

const emit = defineEmits(['close', 'save'])

const localReading = ref({...props.reading})

watch(
    () => props.reading,
    (newVal) => (localReading.value = {...newVal}),
    {immediate: true}
)

const kindOfMeters = [
    {name: 'Heizung', code: 'HZ'},
    {name: 'Strom', code: 'ST'},
    {name: 'Wasser', code: 'WS'},
    {name: 'Unbekannt', code: 'UN'}
]

const selectedKind = ref(kindOfMeters.find(k => k.code === localReading.value.kindOfMeter))

function saveChanges() {
    emit('save', {...localReading.value, kindOfMeter: selectedKind.value?.code})
    emit('close')
}
</script>

<template>
    <Dialog :visible="visible" modal header="Ablesung bearbeiten" :style="{ width: '35rem' }" @hide="emit('close')">
        <div class="space-y-4">
            <div class="grid grid-cols-2 gap-4">
                <div>
                    <label class="block text-sm font-semibold mb-1">Vorname</label>
                    <InputText v-model="localReading.customer.firstName" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Nachname</label>
                    <InputText v-model="localReading.customer.lastName" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Ablesedatum</label>
                    <Calendar v-model="localReading.dateOfReading" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zählertyp</label>
                    <Dropdown v-model="selectedKind" :options="kindOfMeters" optionLabel="name" class="w-full"/>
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
                <div class="col-span-2">
                    <label class="block text-sm font-semibold mb-1">Kommentar</label>
                    <InputText v-model="localReading.comment" class="w-full"/>
                </div>
            </div>

            <div class="flex justify-end gap-2 pt-4 border-t">
                <Button label="Abbrechen" icon="pi pi-times" severity="secondary" @click="emit('close')"/>
                <Button label="Speichern" icon="pi pi-check" @click="saveChanges"/>
            </div>
        </div>
    </Dialog>
</template>
