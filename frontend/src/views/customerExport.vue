<script setup>
import {ref, watch} from 'vue';
import {exportCustomer} from "../api/customerApi.js";
import Button from 'primevue/button';
const emit = defineEmits(['close']);

const exportJson = () => exportCustomer('json');
const exportXml  = () => exportCustomer('xml');
const exportCsv  = () => exportCustomer('csv');


</script>



<template>
<div class="fixed inset-0 flex items-center justify-center" style="background-color: rgba(0, 0, 0, 0.3);">
    <div class="bg-white p-6 rounded-lg shadow-lg w-72 relative">
        <button @click="emit('close')" class="absolute top-2 right-2 text-gray-500
        hover:text-gray-800 text-2xl font-bold" style="cursor: pointer;">&times;</button>

        <div class="flex justify-between gap-2 mt-4">
             <Button class="flex-1 aspect-square" type="button" label="JSON" variant="outlined" @click="exportJson"
             style="color: black; border-color: black;"/>
             <Button class="flex-1 aspect-square" type="button" label="XML" variant="outlined" @click="exportXml"
             style="color: black; border-color: black;"/>
             <Button class="flex-1 aspect-square" type="button" label="CSV" variant="outlined" @click="exportCsv"
             style="color: black; border-color: black;"/>
        </div>
    </div>
</div>
</template>
