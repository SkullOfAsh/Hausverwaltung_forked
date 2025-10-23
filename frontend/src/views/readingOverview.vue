<script setup>
import {ref} from 'vue';
import {
    getFilteredReadings,
    getReadingById,
    updateReading,
    deleteReading,
    createReading,
    importReadings
} from '../api/readingApi.js';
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
import LoadingOverlay from './loadingWindow.vue'

const readings = ref([]);
const loading = ref(false);
const error = ref(null);
const showExportWindow = ref(false);
const selectedReading = ref(null)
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
    editingReading.value = reading;
    showDetailDialog.value = true;
}

function openDetailView(reading) {
    selectedReading.value = reading
    showDetailDialog.value = true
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


const importLoading = ref(false);

async function importReadingFile() {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = '.csv, .json, .xml';

    input.onchange = async () => {
        const file = input.files[0];
        if (!file) return;

        importLoading.value = true;
        try {
            await importReadings(file);
            await fetchReadings(); // Tabelle aktualisieren
        } catch (error) {
            alert('Import failed: ' + error.message);
        } finally {
            importLoading.value = false;
        }
    };

    input.click();
}

function openExportWindow() {
    showExportWindow.value = true;
}

</script>
<template>
    <div class="p-6 max-w-6xl mx-auto"><h1 class="text-2xl font-bold mb-6">Reading Overview</h1> <!-- Filter -->
        <div class="card grid grid-cols-1 md:grid-cols-2 gap-4">
            <InputGroup>
                <InputGroupAddon><i class="pi pi-user"/></InputGroupAddon>
                <InputMask v-model="customer" mask="********-****-****-****-************" placeholder="Kunden-ID"
                           class="w-full"/>
                <p v-if="customer && !isValidUuid()" class="text-red-500 text-sm mt-1"> Ungültige UUID </p></InputGroup>
            <InputGroup>
                <InputGroupAddon><i class="pi pi-map"/></InputGroupAddon>
                <Dropdown v-model="selectedKindOfMeter" :options="kindOfMeters" optionLabel="name"
                          placeholder="Zählertyp" class="w-full"/>
            </InputGroup>
            <InputGroup>
                <InputGroupAddon><i class="pi pi-calendar"/></InputGroupAddon>
                <Calendar v-model="start" placeholder="Startdatum" class="w-full"/>
            </InputGroup>
            <InputGroup>
                <InputGroupAddon><i class="pi pi-calendar"/></InputGroupAddon>
                <Calendar v-model="end" placeholder="Enddatum" class="w-full"/>
            </InputGroup>
        </div>
        <div class="flex justify-center mt-4 mb-6">
            <Button label="Filtern" icon="pi pi-filter" @click="fetchReadings" severity="secondary"/>
        </div>
        <Message v-if="loading" severity="info" icon="pi pi-spin pi-spinner"> Lade...</Message>
        <Message v-else-if="error" severity="error">{{ error }}</Message>
        <div class="card">
            <Toolbar class="mb-4">
                <template #end>
                    <Button label="Import" icon="pi pi-file-import" class="mr-2" @click="importReadingFile"/>
                    <Button label="Export" icon="pi pi-file-export" @click="openExportWindow"/>
                </template>
            </Toolbar>
            <DataTable :value="readings" paginator :rows="5" :rowsPerPageOptions="[5, 10, 20, 50]" removable-sort
                       tableStyle="min-width: 50rem" v-if="readings.length > 0"
                       @row-click="openDetailView($event.data)">
                <Column field="customer.lastName" header="Kunde">
                    <template #body="slotProps">
                        <div class="flex items-center gap-2">
                            <Avatar :label="getInitials(slotProps.data.customer)"/>
                            <span> {{ slotProps.data.customer.lastName }}, {{
                                    slotProps.data.customer.firstName
                                }} </span></div>
                    </template>
                </Column>
                <Column field="dateOfReading" header="Datum">
                    <template #body="slotProps"> {{ formatDate(slotProps.data.dateOfReading) }}</template>
                </Column>
                <Column field="kindOfMeter" header="Typ"/>
                <Column field="meterCount" header="Zählerstand"/>
                <Column field="meterId" header="Zähler-ID"/>
                <Column field="comment" header="Kommentar"/>
                <Column field="substitute" header="Ersatz"/>
                <Column>
                    <template #body="slotProps">
                        <Button icon="pi pi-pencil" rounded variant="outlined"
                                @click.stop="editReading(slotProps.data)"/>
                    </template>
                </Column>
                <Column>
                    <template #body="slotProps">
                        <Button icon="pi pi-trash" rounded variant="outlined" severity="danger"
                                @click.stop="deleteReadingById(slotProps.data.id)"/>
                    </template>
                </Column>
            </DataTable>
            <Message v-else severity="info">Keine Ablesungen gefunden.</Message>
        </div>
    </div> <!-- Dialogs -->
    <ReadingDetail v-if="selectedReading" :reading="selectedReading" :visible="showDetailDialog"
                   @close="showDetailDialog = false"/>
    <ReadingEdit v-if="editingReading" :reading="editingReading" :visible="showEditDialog"
                 @close="showEditDialog = false" @save="fetchReadings"/>
    <ReadingExport v-if="showExportWindow" :readings="readings" @close="showExportWindow = false"/>
</template>