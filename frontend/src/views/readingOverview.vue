<script setup>
import {ref} from 'vue';
import {getFilteredReadings, getReadingById, updateReading, deleteReading, createReading, importReadings} from '../api/readingApi.js';
import ReadingDetail from './readingDetail.vue';
import CreateReading from './createReading.vue';
import {useToast} from 'primevue/usetoast';

import InputGroup from 'primevue/inputgroup';
import InputGroupAddon from 'primevue/inputgroupaddon';
import InputText from 'primevue/inputtext';
import InputMask from 'primevue/inputmask';
import Dropdown from 'primevue/dropdown';
import Calendar from 'primevue/calendar';
import Avatar from 'primevue/avatar';
import Button from 'primevue/button';
import Message from "primevue/message";
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Toolbar from 'primevue/toolbar';
import FileUpload from 'primevue/fileupload';
import Dialog from "primevue/dialog";

import ReadingExport from './ReadingExport.vue';

const readings = ref([]);
const loading = ref(false);
const error = ref(null);
const showExportWindow = ref(false);

const showDetailDialog = ref(false);
const editingReading = ref(null);
//const toast = useToast();

const customer = ref('');
const start = ref('');
const end = ref('');
const kindOfMeter = ref('');

const newReading = ref({
    customer: {
        id: '',
        firstName: '',
        lastName: '',
        gender: '',
        birthDate: ''
    },
    dateOfReading: '',
    kindOfMeter: '',
    meterCount: '',
    meterId: '',
    comment: '',
    substitute: ''
});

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

const addReading = async () => {
    try {
        const readingData = {
            customer: {
                id: newReading.value.customer.id,
                firstName: newReading.value.customer.firstName,
                lastName: newReading.value.customer.lastName,
                gender: newReading.value.customer.gender,
                birthDate: newReading.value.customer.birthDate || null
            },
            dateOfReading: newReading.value.dateOfReading,
            kindOfMeter: newReading.value.kindOfMeter,
            meterCount: newReading.value.meterCount,
            meterId: newReading.value.meterId,
            comment: newReading.value.comment,
            substitute: newReading.value.substitute
        };
        const createdReading = await createReading(readingData);
        readings.value.push(createdReading);
        newReading.value = {
            customer: {
                id: '',
                firstName: '',
                lastName: '',
                gender: '',
                birthDate: ''
            },
            dateOfReading: '',
            kindOfMeter: '',
            meterCount: '',
            meterId: '',
            comment: '',
            substitute: ''
        }
        await fetchReadings();
    } catch (e) {
        error.value = 'Error while trying to add new reading: ' + e.message
    }
}

const deleteReadingById = async (id) => {
    try {
        await deleteReading(id);
        await fetchReadings();
    } catch (e) {
        error.value = 'Error while trying to delete reading: ' + e.message
    }
}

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

// function createReading {
//     showReadingDialog.value = true;
// }

function editReading(reading) {
    editingReading.value = {...reading};
    showDetailDialog.value = true;
}


function toggleDarkMode() {
    document.documentElement.classList.toggle('my-app-dark');
}

function confirmDeleteProduct(reading) {
    if (confirm(`Are you sure you want to delete the reading with ID ${reading.id}?`)) {
        deleteReadingById(reading.id);
    }
}

function getInitials(customer) {
    if (!customer) return '';
    const first = customer.firstName ? customer.firstName.charAt(0).toUpperCase() : '';
    const last = customer.lastName ? customer.lastName.charAt(0).toUpperCase() : '';
    return `${last}${first}`;
}

function importReadingFile() {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = '.csv, .json, .xml';

    input.onchange = async () => {
        const file = input.files[0];
        if (!file) return;

        try {
            await importReadings(file);
            await fetchReadings(); // Tabelle aktualisieren
        } catch (error) {
            alert('Import failed: ' + error.message);
        }
    };

    input.click();
}

function openExportWindow(){
    showExportWindow.value = true;
}

</script>

<template>

    <Button label="Toggle Dark Mode" @click="toggleDarkMode()"/>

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

        <div class="card flex justify-center mt-4 mb-6">
            <Button @click="fetchReadings" label="Filtern" icon="pi pi-filter" class="mr-2"/>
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
                    <!--                    <Button label="Delete" icon="pi pi-trash" severity="danger" variant="outlined"-->
                    <!--                            @click="confirmDeleteSelected" :disabled="!selectedProducts || !selectedProducts.length"/>-->
                </template>

                <template #end>
                    <Button label="Import" icon="pi pi-file-import" severity="secondary" class="mr-2"
                                    @click="importReadingFile"/>
                    <Button label="Export" icon="pi pi-upload" severity="secondary" @click="openExportWindow"/>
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
                <Column field="id" header="Id" sortable></Column>
<!--                <Column field="customer.id" header="Customer Id" sortable></Column>-->
                <Column field="customer.lastName" header="Customer" sortable>
                    <template #body="slotProps">
                        <div class="flex align-items-center gap-2">
                            <Avatar icon="pi pi-user" shape="circle" class="mr-2"/>
                            <Avatar :label="getInitials(slotProps.data.customer)" class="mr-2"/>
                            <span>{{ slotProps.data.customer.lastName }}, {{ slotProps.data.customer.firstName }}</span>
                        </div>
                    </template>
                </Column>
                <Column field="dateOfReading" header="Date Of Reading" sortable>
                    <template #body="slotProps">
                        {{ formatDate(slotProps.data.dateOfReading) }}
                    </template>
                </Column>
                <Column field="kindOfMeter" header="Kind Of Meter" sortable></Column>
                <Column field="meterCount" header="Meter Count" sortable></Column>
                <Column field="meterId" header="Meter Id" sortable></Column>
<!--                <Column field="comment" header="Comment" sortable></Column>-->
                <Column field="substitute" header="Substitute" sortable></Column>
                <Column :exportable="false">
                    <template #body="slotProps">
<!--                        <button @click="editReading(slotProps.data)" class="text-blue-600 hover:underline"-->
<!--                                style="cursor: pointer;">-->
<!--                            <i class="pi pi-pencil"></i></button>-->
                        <Button icon="pi pi-pencil" variant="outlined" rounded class="mr-0" @click="editReading(slotProps.data)" />
                    </template>
                </Column>
                <Column :exportable="false">
                    <template #body="slotProps">
<!--                        <button @click="confirmDeleteReading(slotProps.data)" class="text-red-600 hover:underline"-->
<!--                                style="cursor: pointer;">-->
<!--                            <i class="pi pi-trash"></i></button>-->
                        <Button icon="pi pi-trash" variant="outlined" rounded severity="danger" @click="confirmDeleteProduct(slotProps.data)" />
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
    <ReadingDetail v-if="editingReading" :reading="editingReading" v-model:visible="showDetailDialog"
                   @save="async (updatedReading) => { await updateReading(updatedReading); await fetchReadings(); }"
                   @cancel="() => { showDetailDialog = false; }"/>
<!--    <CreateReading v-if="createReading" v-model:visible="showReadingDialog" @save="addReading"-->
<!--                   @cancel="() => { showReadingDialog = false; }"/>-->

    <ReadingExport
        v-if="showExportWindow"
        :readings="readings"
        @close="showExportWindow=false;"
    />
</template>