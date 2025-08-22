<script setup>
import {ref} from 'vue';
import {getFilteredReadings} from '../api/readingApi.js';

const readings = ref([]);
const loading = ref(false);
const error = ref(null);

const customer = ref('');
const start = ref('');
const end = ref('');
const kindOfMeter = ref('');

//TODO: Unexpected error: Failed to load resource: the server responded with a status of 400 (Bad Request) AxiosError: Request failed with status code 400
// The Function might be Fixed but needs to be tested with the backend again
//TODO: 400 Bad Request: The request was invalid or cannot be served. Better UI Explanation with Error Message

const fetchReadings = async () => {
    loading.value = true;
    error.value = null;
    try {
        const filters = {};
        if (customer.value) filters.customer = customer.value;
        if (start.value) filters.start = start.value;
        if (end.value) filters.end = end.value;
        if (kindOfMeter.value) filters.kindOfMeter = kindOfMeter.value;

        const response = await getFilteredReadings(filters);
        readings.value = response;
    } catch (err) {
        error.value = 'Error loading readings: ' + err.message;
    } finally {
        loading.value = false;
    }
};
</script>

<template>
    <div class="p-6 max-w-6xl mx-auto">
        <h1 class="text-2xl font-bold mb-6">Reading Overview</h1>

        <div class="mb-6 flex flex-col gap-2">
            <input v-model="customer" type="text" placeholder="Customer UUID" class="border p-2 rounded"/>
            <input v-model="start" type="date" placeholder="Startdatum" class="border p-2 rounded"/>
            <input v-model="end" type="date" placeholder="Enddatum" class="border p-2 rounded"/>
            <input v-model="kindOfMeter" type="text" placeholder="Art des Zählers" class="border p-2 rounded"/>
            <button @click="fetchReadings" class="bg-blue-600 text-white px-4 py-2 rounded">Filtern</button>
        </div>

        <div v-if="loading" class="text-gray-500">Lade...</div>
        <div v-else-if="error" class="text-red-600">{{ error }}</div>

        <table v-else class="min-w-full divide-y divide-gray-200 shadow rounded-lg overflow-hidden">
            <thead class="bg-gray-50">
            <tr>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">ID</th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Customer ID
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Date</th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Value</th>
            </tr>
            </thead>
            <tbody class="bg-white divide-y divide-gray-200">
            <tr
                v-for="(reading, index) in readings"
                :key="reading.id"
                :class="index % 2 === 0 ? 'bg-white' : 'bg-gray-50'"
                class="hover:bg-blue-50 transition-colors"
            >
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.id }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.customerId }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.date }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.value }}</td>
            </tr>
            </tbody>
        </table>
    </div>
</template>