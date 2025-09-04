<script setup>
import {ref, onMounted} from 'vue';
import {getCustomers, createCustomer, deleteCustomer} from "../api/customerApi.js";
import CustomerDetail from './CustomerDetail.vue';

//PrimeVue Components import
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';

const customers = ref([]);
const loading = ref(true);
const error = ref(null);
const showDetailWindow = ref(false);
const selectedCustomer = ref(null);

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

function openDetail(customer){
    selectedCustomer.value = customer;
    showDetailWindow.value = true;
}


</script>

<template>
<div class="p-6 max-w-6xl mx-auto">
    <div class="flex justify-between items-center mb-6">
        <h1 class="text-2xl font-bold mb-6">Customer Overview</h1>
        <input v-model="newCustomer.firstName" placeholder="Search" class="border rounded px-3 py-2 w-64"/>
    </div>

    <form @submit.prevent="addCustomer" class="mb-6 flex flex-wrap gap-4">
        <input v-model="newCustomer.lastName" placeholder="Last Name" required/>
        <input v-model="newCustomer.firstName" placeholder="First Name" required/>
        <input v-model="newCustomer.gender" @input="newCustomer.gender = newCustomer.gender.toUpperCase()"
               placeholder="Gender(W/M/D/U)" maxlength="1" required/>
        <input v-model="newCustomer.birthDate" type="date" placeholder="Birthdate" />
        <button type="submit" class="bg-blue-600 text-white px-4 py-2 rounded" style="cursor: pointer;">Add</button>
    </form>

    <div v-if="loading" class="text-gray-500">
        <div class="flex justify-center items-center h-screen">
            <div class="flex flex-row gap-2">
                <div class="w-4 h-4 rounded-full bg-blue-700 animate-bounce"></div>
                <div class="w-4 h-4 rounded-full bg-blue-700 animate-bounce [animation-delay:-.3s]"></div>
                <div class="w-4 h-4 rounded-full bg-blue-700 animate-bounce [animation-delay:-.5s]"></div>
            </div>
        </div>
    </div>
    <div v-else-if="error" class="text-red-600">{{ error }}</div>

    <DataTable v-else :value="customers" sortField="lastName" :sortOrder="1" tableStyle="min-width: 50rem">
        <Column field="id" header="ID" sortable></Column>
        <Column field="lastName" header="Last Name" sortable></Column>lastName
        <Column field="firstName" header="First Name" sortable></Column>
        <Column field="gender" header="Gender" sortable></Column>
        <Column field="birthDate" header="Birthdate" sortable></Column>
        <Column header="EDIT">
            <template #body="slotProps">
                <button @click="openDetail(slotProps.data)" class="text-blue-600 hover:underline" style="cursor: pointer;"
                >EDIT✏️</button>
            </template>
        </Column>
        <Column header="DELETE">
            <template #body="slotProps">
                <button @click="removeCustomer(slotProps.data.id)" class="text-red-600 hover:underline" style="cursor: pointer;"
                >DELETE🗑️</button>
            </template>
        </Column>
    </DataTable>


</div>

<CustomerDetail v-if="showDetailWindow" :customer="selectedCustomer" @close="showDetailWindow=false; loadCustomers()"/>
</template>
