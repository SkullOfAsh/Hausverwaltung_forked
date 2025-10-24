<script setup>
import {ref} from 'vue'
import {
    getFilteredReadings,
    deleteReading,
    createReading,
    updateReading,
    importReadings
} from '../api/readingApi.js'

import {format} from 'date-fns'

// PrimeVue Komponenten
import InputGroup from 'primevue/inputgroup'
import InputGroupAddon from 'primevue/inputgroupaddon'
import InputMask from 'primevue/inputmask'
import Dropdown from 'primevue/dropdown'
import Calendar from 'primevue/calendar'
import Avatar from 'primevue/avatar'
import Button from 'primevue/button'
import Message from 'primevue/message'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Toolbar from 'primevue/toolbar'
import Dialog from 'primevue/dialog'

// Eigene Komponenten
import ReadingDetail from './readingDetail.vue'
import ReadingCreate from './readingCreate.vue'
import ReadingEdit from './readingEdit.vue'
import ReadingExport from './ReadingExport.vue'

/* -------------------------
   State Variablen
------------------------- */
const readings = ref([])
const loading = ref(false)
const error = ref(null)

const showExportWindow = ref(false)
const selectedReading = ref(null)
const showDetailDialog = ref(false)

const editingReading = ref(null)
const showEditDialog = ref(false)
const showCreateDialog = ref(false)

/* -------------------------
   Filter Variablen
------------------------- */
const customer = ref('')
const start = ref('')
const end = ref('')
const selectedKindOfMeter = ref()

const kindOfMeters = ref([
    {name: 'Keine Auswahl', code: ''},
    {name: 'Heizung', code: 'HZ'},
    {name: 'Strom', code: 'ST'},
    {name: 'Wasser', code: 'WS'},
    {name: 'Unbekannt', code: 'UN'}
])

const uuidRegex = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
const isValidUuid = () => uuidRegex.test(customer.value)

/* -------------------------
   Hilfsfunktionen
------------------------- */
function formatDate(date) {
    if (!date) return '-'
    try {
        return format(new Date(date), 'dd.MM.yyyy')
    } catch {
        return date
    }
}

function formatDateForApi(date) {
    try {
        return format(new Date(date), 'yyyy-MM-dd')
    } catch {
        return date
    }
}

function getInitials(customer) {
    if (!customer) return ''
    const first = customer.firstName ? customer.firstName.charAt(0).toUpperCase() : ''
    const last = customer.lastName ? customer.lastName.charAt(0).toUpperCase() : ''
    return `${last}${first}`
}

/* -------------------------
   Datenaktionen
------------------------- */
const fetchReadings = async () => {
    loading.value = true
    error.value = null
    try {
        const filters = {}
        if (customer.value) filters.customer = customer.value
        if (start.value) filters.start = formatDateForApi(start.value)
        if (end.value) filters.end = formatDateForApi(end.value)
        if (selectedKindOfMeter.value && selectedKindOfMeter.value.code) {
            filters.kindOfMeter = selectedKindOfMeter.value?.name?.toUpperCase()
        }
        const response = await getFilteredReadings(filters)
        readings.value = response
    } catch (err) {
        error.value = 'Fehler beim Laden der Ablesungen: ' + err.message
    } finally {
        loading.value = false
    }
}

const deleteReadingById = async (id) => {
    try {
        await deleteReading(id)
        await fetchReadings()
    } catch (e) {
        error.value = 'Fehler beim Löschen: ' + e.message
    }
}

/* -------------------------
   Dialog-Logik
------------------------- */
function openDetailView(reading) {
    selectedReading.value = reading
    showDetailDialog.value = true
}

function editReading(reading) {
    editingReading.value = reading
    showEditDialog.value = true
}

function openExportWindow() {
    showExportWindow.value = true
}

/* -------------------------
   Create / Edit Handling
------------------------- */
const handleCreateSave = async (readingData) => {
    try {
        await createReading(readingData)
        await fetchReadings()
    } catch (e) {
        error.value = 'Fehler beim Erstellen: ' + e.message
    } finally {
        showCreateDialog.value = false
    }
}

const handleEditSave = async (updatedReading) => {
    try {
        await updateReading(updatedReading.id, updatedReading)
        await fetchReadings()
    } catch (e) {
        error.value = 'Fehler beim Aktualisieren: ' + e.message
    } finally {
        showEditDialog.value = false
    }
}

/* -------------------------
   Datei-Import
------------------------- */
const importLoading = ref(false)

async function importReadingFile() {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = '.csv, .json, .xml'

    input.onchange = async () => {
        const file = input.files[0]
        if (!file) return

        importLoading.value = true
        try {
            await importReadings(file)
            await fetchReadings()
        } catch (error) {
            alert('Import fehlgeschlagen: ' + error.message)
        } finally {
            importLoading.value = false
        }
    }

    input.click()
}
</script>

<template>
    <div class="p-6 max-w-6xl mx-auto">
        <h1 class="text-2xl font-bold mb-6">Reading Overview</h1>

        <!-- Filter -->
        <div class="card grid grid-cols-1 md:grid-cols-2 gap-4">
            <InputGroup>
                <InputGroupAddon><i class="pi pi-user"/></InputGroupAddon>
                <InputMask
                    v-model="customer"
                    mask="********-****-****-****-************"
                    placeholder="Kunden-ID"
                    class="w-full"
                />
                <p v-if="customer && !isValidUuid()" class="text-red-500 text-sm mt-1">Ungültige UUID</p>
            </InputGroup>

            <InputGroup>
                <InputGroupAddon><i class="pi pi-map"/></InputGroupAddon>
                <Dropdown
                    v-model="selectedKindOfMeter"
                    :options="kindOfMeters"
                    optionLabel="name"
                    placeholder="Zählertyp"
                    class="w-full"
                />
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

        <Message v-if="loading" severity="info" icon="pi pi-spin pi-spinner">Lade...</Message>
        <Message v-else-if="error" severity="error">{{ error }}</Message>

        <!-- Tabelle -->
        <div class="card">
            <Toolbar class="mb-4">
                <template #start>
                    <Button label="Neue Ablesung" icon="pi pi-plus" @click="showCreateDialog = true" class="mr-2"/>
                </template>
                <template #end>
                    <Button label="Import" icon="pi pi-file-import" class="mr-2" @click="importReadingFile"/>
                    <Button label="Export" icon="pi pi-file-export" @click="openExportWindow"/>
                </template>
            </Toolbar>

            <DataTable
                v-if="readings.length > 0"
                :value="readings"
                paginator
                :rows="5"
                :rowsPerPageOptions="[5, 10, 20, 50]"
                removable-sort
                tableStyle="min-width: 50rem"
                @row-click="openDetailView($event.data)"
            >
                <Column field="customer.lastName" header="Kunde">
                    <template #body="slotProps">
                        <div class="flex items-center gap-2">
                            <Avatar :label="getInitials(slotProps.data.customer)"/>
                            <span>{{ slotProps.data.customer.lastName }}, {{ slotProps.data.customer.firstName }}</span>
                        </div>
                    </template>
                </Column>

                <Column field="dateOfReading" header="Datum">
                    <template #body="slotProps">{{ formatDate(slotProps.data.dateOfReading) }}</template>
                </Column>

                <Column field="kindOfMeter" header="Typ"/>
                <Column field="meterCount" header="Zählerstand"/>
                <Column field="meterId" header="Zähler-ID"/>
                <Column field="comment" header="Kommentar"/>
                <Column field="substitute" header="Ersatzablesung"/>

                <Column>
                    <template #body="slotProps">
                        <Button icon="pi pi-pencil" rounded variant="outlined"
                                @click.stop="editReading(slotProps.data)"/>
                    </template>
                </Column>

                <Column>
                    <template #body="slotProps">
                        <Button
                            icon="pi pi-trash"
                            rounded
                            variant="outlined"
                            severity="danger"
                            @click.stop="deleteReadingById(slotProps.data.id)"
                        />
                    </template>
                </Column>
            </DataTable>

            <Message v-else severity="info">Keine Ablesungen gefunden.</Message>
        </div>
    </div>

    <!-- Dialoge -->
    <ReadingDetail
        v-if="selectedReading"
        :reading="selectedReading"
        :visible="showDetailDialog"
        @close="showDetailDialog = false"
    />

    <ReadingCreate
        v-if="showCreateDialog"
        :visible="showCreateDialog"
        @close="showCreateDialog = false"
        @save="handleCreateSave"
    />

    <ReadingEdit
        v-if="editingReading"
        :reading="editingReading"
        :visible="showEditDialog"
        @close="showEditDialog = false"
        @save="handleEditSave"
    />

    <ReadingExport v-if="showExportWindow" :readings="readings" @close="showExportWindow = false"/>
</template>
