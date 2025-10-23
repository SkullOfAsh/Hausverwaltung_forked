<script setup>
import {ref, watch} from 'vue'
import {createReading} from '../api/readingApi.js'
import InputText from 'primevue/inputtext'
import Button from 'primevue/button'
import Dropdown from 'primevue/dropdown'
import Calendar from 'primevue/calendar'
import Checkbox from 'primevue/checkbox'

const props = defineProps({
    visible: Boolean
})
const emit = defineEmits(['close', 'save'])

const readingData = ref({
    customer: {firstName: '', lastName: '', gender: '', birthDate: null},
    dateOfReading: null,
    meterId: '',
    meterCount: 0,
    comment: '',
    substitute: false,
    kindOfMeter: null
})

const kindOfMeters = [
    {name: 'Heizung', code: 'HEIZUNG'},
    {name: 'Strom', code: 'STROM'},
    {name: 'Wasser', code: 'WASSER'},
    {name: 'Unbekannt', code: 'UNBEKANNT'}
]

function checkGender(gender) {
    if (!['M', 'W', 'U', 'D'].includes(gender.toUpperCase())) {
        alert('Gender has to be M, W, U or D')
        return false
    }
    return true
}

async function saveReading() {
    try {
        if (!checkGender(readingData.value.customer.gender)) return

        await createReading(readingData.value)
        emit('save')
        emit('close')
    } catch (e) {
        alert('Error creating reading: ' + e.message)
    }
}

function cancel() {
    emit('close')
}
</script>

<template>
    <div v-if="props.visible" class="fixed inset-0 flex items-center justify-center bg-black bg-opacity-30">
        <div class="bg-white dark:bg-gray-800 p-6 rounded-lg shadow-lg w-96">
            <h2 class="text-xl font-bold mb-4">Add Reading</h2>
            <form @submit.prevent="saveReading" class="flex flex-col gap-3">

                <!-- Customer -->
                <InputText v-model="readingData.customer.firstName" placeholder="First Name" required/>
                <InputText v-model="readingData.customer.lastName" placeholder="Last Name" required/>
                <InputText v-model="readingData.customer.gender" placeholder="Gender (M/W/U/D)" maxlength="1"
                           @input="readingData.customer.gender = readingData.customer.gender.toUpperCase()" required/>
                <Calendar v-model="readingData.customer.birthDate" placeholder="Birth Date" class="w-full"/>

                <!-- Reading Data -->
                <Calendar v-model="readingData.dateOfReading" placeholder="Date of Reading" required/>
                <InputText v-model="readingData.meterId" placeholder="Meter ID" required/>
                <InputText v-model="readingData.meterCount" type="number" placeholder="Meter Count" required/>
                <InputText v-model="readingData.comment" placeholder="Comment"/>
                <Checkbox v-model="readingData.substitute" label="Substitute"/>

                <Dropdown v-model="readingData.kindOfMeter" :options="kindOfMeters" optionLabel="name"
                          placeholder="Kind of Meter" required/>

                <div class="flex justify-between mt-4">
                    <Button type="button" label="Cancel" class="p-button-secondary" @click="cancel"/>
                    <Button type="submit" label="Add" class="p-button-primary"/>
                </div>
            </form>
        </div>
    </div>
</template>
