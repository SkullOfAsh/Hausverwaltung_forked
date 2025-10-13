<script setup>
import {ref, onMounted} from 'vue';
import {getCustomers, createCustomer, deleteCustomer, importCustomer as importCustomerApi} from "../api/customerApi.js";
import axios from 'axios';

import CustomerDetail from './CustomerDetail.vue';
import CustomerExport from './CustomerExport.vue';

//PrimeVue Components import
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import InputIcon from 'primevue/inputicon';
import IconField from 'primevue/iconfield';
import LoadingOverlay from './loadingWindow.vue'

import 'primeicons/primeicons.css';


const customers = ref([]);
const loading = ref(true);
const error = ref(null);
const showDetailWindow = ref(false);
const selectedCustomer = ref(null);
const showExportWindow = ref(false);

const newCustomer = ref({
    firstName: '',
    lastName: '',
    gender: '',
    birthDate: ''
});

onMounted(async () => {
    await loadCustomers();
});

async function loadCustomers(){
    try {
        const response = await getCustomers();
        customers.value = response.customers;
    } catch (err) {
        error.value = 'Failed to load customers: ' + err.message;
    } finally {
        loading.value = false;
    }
}

function checkGender(gender) {
    if (!["M","W","U","D"].includes(gender)) {
        alert("Gender has to be M, W, U or D");
        return false;
    }
    return true;
}

async function addCustomer(){
    try{
        if(checkGender(newCustomer.value.gender)){
            const CustomerData={
                firstName: newCustomer.value.firstName,
                lastName: newCustomer.value.lastName,
                gender: newCustomer.value.gender,
                birthDate: newCustomer.value.birthDate || null
            }

            const createdCustomer = await createCustomer(CustomerData);
            customers.value.push(createdCustomer);
            newCustomer.value = { firstName: '', lastName: '', gender: '', birthDate: '' };
            await loadCustomers();
        }
    }catch(e){
        error.value = 'Error while trying to add new customer: ' + e.message
    }
}

async function removeCustomer(id){
    try{
        await deleteCustomer(id);
        await loadCustomers();
    }catch(e){
        error.value = 'Error while trying to delete customer: ' + e.message
    }
}

function openEdit(customer){
    selectedCustomer.value = customer;
    showDetailWindow.value = true;
}

const filters = ref({
    global: { value: null, matchMode: 'contains' }
});

const clearFilter = () => {
    filters.value.global.value = null;
};

function openExportWindow(){
    showExportWindow.value = true;
}

const importLoading = ref(false);

async function importCustomer() {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = '.json, .xml, .csv';

    input.onchange = async () => {
        const file = input.files[0];
        if (!file){
            return;
        }

        importLoading.value = true;
        try {
            await importCustomerApi(file);
            await loadCustomers();
        } catch (error) {
            alert('Import failed: ' + error.message);
        }finally{
            importLoading.value = false;
        }
    };

    input.click();
}

function formatDate(dateStr) {
    if (!dateStr) return '';
    const date = new Date(dateStr);
    const day = String(date.getDate()).padStart(2, '0');
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const year = date.getFullYear();
    return `${day}.${month}.${year}`;
}

</script>

<template>
<div class="p-6 max-w-6xl mx-auto ">
    <div class="flex justify-end items-center mb-6 gap-4">
        <Button type="button" icon="pi pi-file-import" label="Import (CSV)" severity="secondary" @click="importCustomer()" />
        <Button type="button" icon="pi pi-file-export" label="Export" severity="secondary" @click="openExportWindow()" />
    </div>

    <div class="flex justify-between items-center mb-6">
        <h1 class="text-2xl font-bold mb-6">Customer Overview</h1>
    </div>

    <form @submit.prevent="addCustomer" class="mb-6 flex flex-wrap gap-4">
        <InputText v-model="newCustomer.lastName" placeholder="Last Name" required />
        <InputText v-model="newCustomer.firstName" placeholder="First Name" required />
        <InputText v-model="newCustomer.gender" placeholder="Gender(W/M/D/U)" maxlength="1" @input="newCustomer.gender = newCustomer.gender.toUpperCase()" />
        <InputText v-model="newCustomer.birthDate" type="date" placeholder="Birthdate" />
        <Button type="submit" label="Add" severity="secondary" class="px-4 py-2" />
    </form>

    <div v-if="loading" class="flex justify-center items-center h-screen">
        <ProgressSpinner />
    </div>

    <div v-else-if="error">
        <span class="text-red-600 dark:text-red-400">{{ error }}</span>
    </div>

    <DataTable v-else :value="customers" sortField="lastName" :sortOrder="1" :filters="filters" tableStyle="min-width: 50rem"
    :globalFilterFields="['id', 'lastName', 'firstName', 'gender', 'birthDate']" paginator :rows="5"
    :rowsPerPageOptions="[5, 10, 20, 50]" removable-sort>
        <template #header>
            <div class="flex justify-end gap-4">
                <Button type="button" icon="pi pi-filter-slash" label="Clear" severity="secondary" @click="clearFilter()" />
                <IconField>
                    <InputIcon>
                        <i class="pi pi-search" />
                    </InputIcon>
                    <InputText v-model="filters['global'].value" placeholder="Search" />
                </IconField>
            </div>
        </template>
        <template #empty> No customers found. </template>
        <template #loading> Loading customers data. Please wait. </template>
        <Column field="id" header="ID" sortable></Column>
        <Column field="lastName" header="Last Name" sortable></Column>
        <Column field="firstName" header="First Name" sortable></Column>
        <Column field="gender" header="Gender" sortable></Column>
        <Column field="birthDate" header="Birthdate" sortable>
          <template #body="slotProps">
            {{ formatDate(slotProps.data.birthDate) }}
          </template>
        </Column>

        <Column header="EDIT">
            <template #body="slotProps">
                <Button icon="pi pi-pencil" class="p-button-text" @click="openEdit(slotProps.data)" />
            </template>
        </Column>
        <Column header="DELETE">
            <template #body="slotProps">
                <Button icon="pi pi-trash" class="p-button-text p-button-danger" @click="removeCustomer(slotProps.data.id)" />
            </template>
        </Column>
    </DataTable>

</div>

<CustomerDetail v-if="showDetailWindow" :customer="selectedCustomer" @close="showDetailWindow=false; loadCustomers()"/>
<CustomerExport v-if="showExportWindow" @close="showExportWindow=false;"/>

<LoadingOverlay :visible="importLoading" message="Importing customers, please wait..." />
</template>
