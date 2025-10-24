<script setup>
import {ref, computed, watch} from 'vue'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Calendar from 'primevue/calendar'
import Dropdown from 'primevue/dropdown'
import Button from 'primevue/button'

const props = defineProps({
    visible: {type: Boolean, default: false},
})

const emit = defineEmits(['close', 'save'])

const newReading = ref({
    customerId: '',
    firstName: '',
    lastName: '',
    gender: '',
    dateOfReading: null,
    kindOfMeter: '',
    meterCount: '',
    meterId: '',
    comment: '',
    substitute: ''
})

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

const formatDate = (d) => {
    if (!d) return null
    const date = new Date(d)
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${day}`
}

// computed flags
const isCustomerIdSet = computed(() => {
    return !!newReading.value.customerId && newReading.value.customerId.toString().trim() !== ''
})
const isNameSet = computed(() => {
    const fn = newReading.value.firstName && newReading.value.firstName.toString().trim() !== ''
    const ln = newReading.value.lastName && newReading.value.lastName.toString().trim() !== ''
    return fn || ln
})
const isGenderSet = computed(() => {
    return !!newReading.value.gender && newReading.value.gender.toString().trim() !== ''
})

// watchers: löschen und verhindern, dass beide Varianten gleichzeitig befüllt sind
watch(isCustomerIdSet, (val) => {
    if (val) {
        newReading.value.firstName = ''
        newReading.value.lastName = ''
        newReading.value.gender = ''
    }
})

watch(isNameSet, (val) => {
    if (val) {
        newReading.value.customerId = ''
    }
})

watch(isGenderSet, (val) => {
    if (val) {
        newReading.value.customerId = ''
    }
})


const buildReadingData = () => {
    let customer = null;

    // Fall A: bestehender Kunde (ausgewählt)
    if (newReading.value.customerId) {
        customer = {
            id: newReading.value.customerId
        };
    }

    // Fall B: neuer Kunde (manuell eingetragen)
    else if (newReading.value.firstName && newReading.value.lastName) {
        customer = {
            firstName: newReading.value.firstName,
            lastName: newReading.value.lastName,
            gender: newReading.value.gender || "U"
        };
    }

    // Objekt zusammenbauen
    return {
        customer,
        dateOfReading: newReading.value.dateOfReading,
        comment: newReading.value.comment || null,
        meterId: newReading.value.meterId,
        substitute: !!newReading.value.substitute,
        meterCount: Number(newReading.value.meterCount),
        kindOfMeter: selectedKind.value?.name?.toUpperCase() || null
    };
};

const saveReading = () => {
    const readingData = buildReadingData();

    emit('save', readingData);
    emit('close');
};


// function saveReading() {
//     emit('save', {
//         customer: {
//             id: newReading.value.customerId,
//             firstName: newReading.value.firstName,
//             lastName: newReading.value.lastName,
//             gender: newReading.value.gender || null,
//         },
//         dateOfReading: formatDate(newReading.value.dateOfReading),
//         kindOfMeter: selectedKind.value?.name?.toUpperCase() || null,
//         meterCount: newReading.value.meterCount ? Number(newReading.value.meterCount) : null,
//         meterId: newReading.value.meterId || null,
//         comment: newReading.value.comment || null,
//         substitute: typeof newReading.value.substitute === 'boolean' ? newReading.value.substitute : null,
//     })
//     emit('close')
// }
</script>

<template>
    <Dialog :visible="visible" modal header="Neue Ablesung" :style="{ width: '35rem' }" @hide="emit('close')">
        <div class="space-y-4">
            <div class="grid grid-cols-2 gap-4">
                <div>
                    <label class="block text-sm font-semibold mb-1">Kunden-ID</label>
                    <InputText v-model="newReading.customerId" placeholder="UUID" class="w-full"
                               :disabled="isNameSet || isGenderSet"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Vorname</label>
                    <InputText v-model="newReading.firstName" class="w-full" :disabled="isCustomerIdSet"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Nachname</label>
                    <InputText v-model="newReading.lastName" class="w-full" :disabled="isCustomerIdSet"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Geschlecht</label>
                    <Dropdown v-model="newReading.gender" :options="genders" optionLabel="label" optionValue="value"
                              placeholder="Geschlecht auswählen" class="w-full" :disabled="isCustomerIdSet"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Ablesedatum</label>
                    <Calendar v-model="newReading.dateOfReading" class="w-full" required/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zählertyp</label>
                    <Dropdown v-model="selectedKind" :options="kindOfMeters" optionLabel="name"
                              placeholder="Typ auswählen" class="w-full"/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zählerstand</label>
                    <InputText v-model="newReading.meterCount" class="w-full" required/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Zähler-ID</label>
                    <InputText v-model="newReading.meterId" class="w-full" required/>
                </div>
                <div>
                    <label class="block text-sm font-semibold mb-1">Ersatz</label>
                    <Dropdown v-model="newReading.substitute" :options="substituteOptions" optionLabel="label"
                              optionValue="value"
                              placeholder="Ersatz auswählen" class="w-full"/>
                </div>
                <div class="col-span-2">
                    <label class="block text-sm font-semibold mb-1">Kommentar</label>
                    <InputText v-model="newReading.comment" class="w-full"/>
                </div>
            </div>

            <div class="flex justify-end gap-2 pt-4 border-t">
                <Button label="Abbrechen" icon="pi pi-times" severity="secondary" @click="emit('close')"/>
                <Button label="Speichern" icon="pi pi-check" @click="saveReading"/>
            </div>
        </div>
    </Dialog>
</template>
