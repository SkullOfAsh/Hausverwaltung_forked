<script setup>
import {ref, computed, watch} from 'vue'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Calendar from 'primevue/calendar'
import Dropdown from 'primevue/dropdown'
import Button from 'primevue/button'

const props = defineProps({
    visible: {type: Boolean, default: false},
    reading: {type: Object, required: true} // das Reading, das bearbeitet wird
})

const emit = defineEmits(['close', 'save'])

// Lokales Reactive Objekt für Bearbeitung
const editingReading = ref({
    customerId: '',
    firstName: '',
    lastName: '',
    gender: '',
    dateOfReading: null,
    kindOfMeter: '',
    meterCount: '',
    meterId: '',
    comment: '',
    substitute: false
})

// Dropdown-Optionen
const kindOfMeters = [
    {name: 'Heizung', code: 'HZ'},
    {name: 'Strom', code: 'ST'},
    {name: 'Wasser', code: 'WS'},
    {name: 'Unbekannt', code: 'UN'}
]

const genders = [
    {label: 'Männlich', value: 'M'},
    {label: 'Weiblich', value: 'W'},
    {label: 'Divers', value: 'D'},
    {label: 'Unbekannt', value: 'U'}
]

const substituteOptions = [
    {label: 'Ja', value: true},
    {label: 'Nein', value: false}
]

const selectedKind = ref(null)

// Felder beim Öffnen des Dialogs setzen
watch(
    () => props.reading,
    (newVal) => {
        if (!newVal) return

        // Datum in Date-Objekt konvertieren
        const readingDate = newVal.dateOfReading
            ? new Date(newVal.dateOfReading) // ISO-String in Date umwandeln
            : null

        editingReading.value.customerId = newVal.customer?.id || ''
        editingReading.value.firstName = newVal.customer?.firstName || ''
        editingReading.value.lastName = newVal.customer?.lastName || ''
        editingReading.value.gender = newVal.customer?.gender || ''
        editingReading.value.dateOfReading = readingDate
        editingReading.value.meterCount = newVal.meterCount
        editingReading.value.meterId = newVal.meterId
        editingReading.value.comment = newVal.comment || ''
        editingReading.value.substitute = !!newVal.substitute

        selectedKind.value = kindOfMeters.find(
            k => k.name.toUpperCase() === (newVal.kindOfMeter || '').toUpperCase()
        ) || null
    },
    {immediate: true}
)

// computed flags wie beim Create-Dialog
const isCustomerIdSet = computed(() => editingReading.value.customerId.trim() !== '')
const isNameSet = computed(() => editingReading.value.firstName.trim() !== '' || editingReading.value.lastName.trim() !== '')
const isGenderSet = computed(() => editingReading.value.gender.trim() !== '')

// verhindern, dass beide Varianten gleichzeitig befüllt sind
watch(isCustomerIdSet, (val) => {
    if (val) {
        editingReading.value.firstName = '';
        editingReading.value.lastName = '';
        editingReading.value.gender = ''
    }
})
watch(isNameSet, (val) => {
    if (val) editingReading.value.customerId = ''
})
watch(isGenderSet, (val) => {
    if (val) editingReading.value.customerId = ''
})

const buildReadingData = () => {
    let customer = null;
    if (editingReading.value.customerId) {
        customer = {id: editingReading.value.customerId}
    } else if (editingReading.value.firstName && editingReading.value.lastName) {
        customer = {
            firstName: editingReading.value.firstName,
            lastName: editingReading.value.lastName,
            gender: editingReading.value.gender || "U"
        }
    }

    return {
        id: props.reading.id,
        customer,
        dateOfReading: editingReading.value.dateOfReading,
        meterCount: Number(editingReading.value.meterCount),
        meterId: editingReading.value.meterId,
        comment: editingReading.value.comment || null,
        substitute: !!editingReading.value.substitute,
        kindOfMeter: selectedKind.value?.name?.toUpperCase() || null
    }
}

const saveReading = () => {
    const updatedData = buildReadingData()
    emit('save', updatedData)
    emit('close')
}
</script>

<template>
    <Dialog :visible="visible" modal header="Ablesung bearbeiten" :style="{ width: '35rem' }" @hide="emit('close')">
        <div class="space-y-4">
            <div class="grid grid-cols-2 gap-4">
                <div>
                    <label class="block text-sm font-semibold mb-1">Kunden-ID</label>
                    <InputText v-model="editingReading.customerId" :disabled="isNameSet || isGenderSet" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Vorname</label>
                    <InputText v-model="editingReading.firstName" :disabled="isCustomerIdSet" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Nachname</label>
                    <InputText v-model="editingReading.lastName" :disabled="isCustomerIdSet" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Geschlecht</label>
                    <Dropdown v-model="editingReading.gender" :options="genders" optionLabel="label" optionValue="value"
                              :disabled="isCustomerIdSet" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Ablesedatum</label>
                    <Calendar v-model="editingReading.dateOfReading" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zählertyp</label>
                    <Dropdown v-model="selectedKind" :options="kindOfMeters" optionLabel="name" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zählerstand</label>
                    <InputText v-model="editingReading.meterCount" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zähler-ID</label>
                    <InputText v-model="editingReading.meterId" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Ersatz</label>
                    <Dropdown v-model="editingReading.substitute" :options="substituteOptions" optionLabel="label"
                              optionValue="value" class="w-full"/>
                </div>
                <div class="col-span-2">
                    <label class="block text-sm font-semibold mb-1">Kommentar</label>
                    <InputText v-model="editingReading.comment" class="w-full"/>
                </div>
            </div>

            <div class="flex justify-end gap-2 pt-4 border-t">
                <Button label="Abbrechen" icon="pi pi-times" severity="secondary" @click="emit('close')"/>
                <Button label="Speichern" icon="pi pi-check" @click="saveReading"/>
            </div>
        </div>
    </Dialog>
</template>
