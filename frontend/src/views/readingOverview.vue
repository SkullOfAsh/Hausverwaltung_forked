<script setup>
import {ref} from 'vue';
import {getFilteredReadings} from '../api/readingApi.js';

import InputGroup from 'primevue/inputgroup';
import InputGroupAddon from 'primevue/inputgroupaddon';
import InputText from 'primevue/inputtext';
import InputMask from 'primevue/inputmask';
import Dropdown from 'primevue/dropdown';
import Calendar from 'primevue/calendar';
import Button from 'primevue/button';
import Message from "primevue/message";
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Toolbar from 'primevue/toolbar';
import FileUpload from 'primevue/fileupload';

const readings = ref([]);
const loading = ref(false);
const error = ref(null);

const customer = ref('');
const start = ref('');
const end = ref('');
const kindOfMeter = ref('');

const fetchReadings = async () => {
    loading.value = true;
    error.value = null;
    try {
        const filters = {};
        if (customer.value) filters.customer = customer.value;
        if (start.value) filters.start = formatDateForApi(start.value);
        if (end.value) filters.end = formatDateForApi(end.value);
        if (selectedKindOfMeter.value && selectedKindOfMeter.value.code) {
            filters.kindOfMeter = selectedKindOfMeter.value.code;
        }
        const response = await getFilteredReadings(filters);
        readings.value = response;
    } catch (err) {
        error.value = 'Error loading readings: ' + err.message;
    } finally {
        loading.value = false;
    }
};

function formatDateForApi(date) {
    if (!date) return '';
    if (typeof date === 'string') return date;
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function formatDate(arr) {
    if (!Array.isArray(arr) || arr.length < 3) return '';
    const [year, month, day] = arr;
    return `${String(day).padStart(2, '0')}.${String(month).padStart(2, '0')}.${year}`;
}

const selectedKindOfMeter = ref();
const kindOfMeters = ref([
    {name: 'Keine Auswahl', code: ''},
    {name: 'Heizung', code: 'HZ'},
    {name: 'Strom', code: 'ST'},
    {name: 'Wasser', code: 'WS'},
    {name: 'Unbekannt', code: 'UN'}
]);

const uuidRegex =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const isValidUuid = () => uuidRegex.test(customer.value);
</script>

<template>
    <div class="p-6 max-w-6xl mx-auto">
        <h1 class="text-2xl font-bold mb-6">Reading Overview</h1>

        <!--        <div class="mb-6 flex flex-col gap-2">-->
        <!--            <input v-model="customer" type="text" placeholder="Customer UUID" class="border p-2 rounded"/>-->
        <!--            <input v-model="start" type="date" placeholder="Startdatum" class="border p-2 rounded"/>-->
        <!--            <input v-model="end" type="date" placeholder="Enddatum" class="border p-2 rounded"/>-->
        <!--            <input v-model="kindOfMeter" type="text" placeholder="Art des Zählers" class="border p-2 rounded"/>-->
        <!--            <button @click="fetchReadings" class="bg-blue-600 text-white px-4 py-2 rounded">Filtern</button>-->
        <!--        </div>-->

        <div class="card grid grid-cols-1 md:grid-cols-2 gap-4">
            <InputGroup>
                <InputGroupAddon>
                    <i class="pi pi-user"></i>
                </InputGroupAddon>
                <!--<InputText v-model="customer" placeholder="Customer ID" style="width: 100%"/>-->
                <InputMask
                    v-model="customer"
                    mask="********-****-****-****-************"
                    placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
                    class="p-inputtext p-component w-full"
                />
                <p
                    v-if="customer && !isValidUuid()"
                    class="flex items-center gap-2 bg-red-50 border border-red-200 text-red-600 rounded px-3 py-2 mt-2 text-sm"
                >
                    <i class="pi pi-exclamation-triangle"></i>
                    \(0-9, a-f\)\.
                </p>
            </InputGroup>
            <InputGroup>
                <InputGroupAddon>
                    <i class="pi pi-map"></i>
                </InputGroupAddon>
                <Dropdown v-model="selectedKindOfMeter" :options="kindOfMeters" checkmark :highlightOnSelect="false"
                          optionLabel="name" placeholder="Kind Of Meter"/>
            </InputGroup>
            <InputGroup>
                <InputGroupAddon>
                    <i class="pi pi-calendar"></i>
                </InputGroupAddon>
                <Calendar v-model="start" placeholder="Start Date"/>
            </InputGroup>
            <InputGroup>
                <InputGroupAddon>
                    <i class="pi pi-calendar"></i>
                </InputGroupAddon>
                <Calendar v-model="end" placeholder="End Date"/>
            </InputGroup>
        </div>

        <div class="card flex justify-center mt-4">
            <Button
                @click="fetchReadings"
                label="Filtern"
                severity="secondary"
                unstyled
                class="bg-gray-800 text-white font-semibold px-8 py-3 rounded-lg shadow-lg hover:bg-gray-900 transition-all duration-300 border-0"
                style="font-size: 1.2rem;"
                icon="pi pi-filter"
            />
        </div>

        <Message v-if="loading" severity="info" icon="pi pi-spin pi-spinner" class="mb-4">
            Lade...
        </Message>
        <Message v-else-if="error" severity="error" icon="pi pi-times-circle" class="mb-4">
            {{ error }}
        </Message>

        <div class="card">

            <Toolbar class="mb-6">
                <template #start>
                    <Button label="New" icon="pi pi-plus" class="mr-2" @click="openNew"/>
                    <Button label="Delete" icon="pi pi-trash" severity="danger" variant="outlined"
                            @click="confirmDeleteSelected" :disabled="!selectedProducts || !selectedProducts.length"/>
                </template>

                <template #end>
                    <FileUpload mode="basic" accept="image/*" :maxFileSize="1000000" label="Import" customUpload
                                chooseLabel="Import" class="mr-2" auto :chooseButtonProps="{ severity: 'secondary' }"/>
                    <Button label="Export" icon="pi pi-upload" severity="secondary" @click="exportCSV($event)"/>
                </template>
            </Toolbar>

<!--            TODO: Edit & Delete Functionality Popup-->

            <DataTable
                :value="readings"
                paginator :rows="5"
                :rowsPerPageOptions="[5, 10, 20, 50]"
                removable-sort tableStyle="min-width: 50rem"
                v-if="readings.length > 0"
            >
                <Column field="id" header="Id" sortable style="width: 25%"></Column>
                <Column field="customer.id" header="Customer Id" sortable style="width: 25%"></Column>
                <Column field="dateOfReading" header="Date Of Reading" sortable style="width: 25%">
                    <template #body="slotProps">
                        {{ formatDate(slotProps.data.dateOfReading) }}
                    </template>
                </Column>
                <Column :exportable="false" style="min-width: 12rem">
                    <template #body="slotProps">
                        <Button icon="pi pi-pencil" variant="outlined" rounded class="mr-2"
                                @click="editProduct(slotProps.data)"/>
                        <Button icon="pi pi-trash" variant="outlined" rounded severity="danger"
                                @click="confirmDeleteProduct(slotProps.data)"/>
                    </template>
                </Column>
            </DataTable>
            <Message v-else severity="info" icon="pi pi-info-circle" class="mt-4">
                Basierend auf den mitgegebenen Parametern konnten keine geeigneten Ablesungen gefunden werden.
            </Message>
        </div>


        <!--        <table v-else class="min-w-full divide-y divide-gray-200 shadow rounded-lg overflow-hidden">-->
        <!--            <thead class="bg-gray-50">-->
        <!--            <tr>-->
        <!--                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">ID</th>-->
        <!--                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Customer ID-->
        <!--                </th>-->
        <!--                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Date</th>-->
        <!--                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Value</th>-->
        <!--            </tr>-->
        <!--            </thead>-->
        <!--            <tbody class="bg-white divide-y divide-gray-200">-->
        <!--            <tr-->
        <!--                v-for="(reading, index) in readings"-->
        <!--                :key="reading.id"-->
        <!--                :class="index % 2 === 0 ? 'bg-white' : 'bg-gray-50'"-->
        <!--                class="hover:bg-blue-50 transition-colors"-->
        <!--            >-->
        <!--                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.id }}</td>-->
        <!--                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.customerId }}</td>-->
        <!--                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.date }}</td>-->
        <!--                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ reading.value }}</td>-->
        <!--            </tr>-->
        <!--            </tbody>-->
        <!--        </table>-->
    </div>
</template>