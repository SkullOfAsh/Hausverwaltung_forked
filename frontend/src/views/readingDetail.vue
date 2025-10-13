<script setup>
import {ref, watch} from 'vue';
import Dialog from "primevue/dialog";
import InputText from "primevue/inputtext";
import Button from "primevue/button";

import {updateReading} from "../api/readingApi.js";

const customer = ref('');
const props = defineProps({reading: Object});
const emit = defineEmits(['close']);

const localReading = ref({...props.reading});

watch(() => props.reading, (newVal) => {
    localReading.value = {...newVal};
});

const saveUpdatedReading = async () => {
    try {
        await updateReading(localReading.value.id, localReading.value);
        emit('close');
    } catch (e) {
        alert('Error while trying to edit reading: ' + e.message);
    }
}

const uuidRegex =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const isValidUuid = () => uuidRegex.test(customer.value);

</script>

<template>
    <div class="fixed inset-0 flex items-center justify-center" style="background-color: rgba(0, 0, 0, 0.3);">
        <div class="bg-white dark:bg-gray-800 p-6 rounded-lg shadow-lg w-96">
            <form @submit.prevent="saveUpdatedReading" class="mb-6 flex flex-col gap-4">
                <InputText v-model="localReading.customer.id"
                           @input="customer = localReading.customer.id"
                           placeholder="Customer ID (UUID)" class="border rounded p-2 w-full" required/>
                <div v-if="customer && !isValidUuid()" class="text-red-500 text-sm">Invalid UUID format</div>
                <InputText v-model="localReading.dateOfReading" type="date" class="border rounded p-2 w-full" required/>
                <InputText v-model="localReading.kindOfMeter" placeholder="Kind of Meter" class="border rounded p-2 w-full" required/>
                <InputText v-model="localReading.meterCount" placeholder="MeterCount" class="border rounded p-2 w-full" required/>
                <InputText v-model="localReading.meterId" placeholder="MeterId" class="border rounded p-2 w-full" required/>
                <InputText v-model="localReading.substitute" placeholder="Substitute" class="border rounded p-2 w-full" required/>

                <div class="flex justify-between mt-4">
                    <Button @click="emit('close')" type="button" label="Cancel" class="p-button-secondary"/>
                    <Button :disabled="!isValidUuid()" type="submit" label="Update" class="p-button-primary"/>
                </div>
            </form>
        </div>
    </div>
</template>