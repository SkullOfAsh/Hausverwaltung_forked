<script setup>
import {ref, onMounted} from 'vue';
import {getCustomers, createCustomer, deleteCustomer, getCustomerById, updateCustomer} from "../api/customerApi.js";

const customers = ref([]);
const loading = ref(true);
const error = ref(null);
const showEditWindow = ref(false);
const customerToEdit = ref(null);

const newCustomer = ref({
    firstName: '',
    lastName: '',
    gender: '',
    birthDate: ''
});

const editCustomerData = ref({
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
            //solving date problem: 2025-09-02 instead of [2025, 09, 02]-->
            await loadCustomers();
        }
        return;
    }catch(e){
        error.value = 'Error while trying to add new customer: ' + e.message
    }
}

async function openEditWindow(customer){
    try{
        customerToEdit.value = { ...customer };
        editCustomerData.value = { ...customer };
        showEditWindow.value = true;
    }catch(e){
        error.value = 'Error while trying to edit customer: ' + e.message
    }
}

async function saveUpdatedCustomer(){
    try{
        if(checkGender(editCustomerData.value.gender)){
            console.log("Updating customer ID:", customerToEdit.value.id);
            const customerWithId = {
                //taking data of update-formular (... = Spread Syntax)
                ...editCustomerData.value,
                //taking id of customerToEdit since I can't take it from the formular
                id: customerToEdit.value.id
            };

            await updateCustomer(customerWithId);
            showEditWindow.value = false;
            await loadCustomers();
        }
        return;
    }catch(e){
        error.value = 'Error while trying to edit customer: ' + e.message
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

</script>

<template>
    <div class="p-6 max-w-6xl mx-auto">
        <h1 class="text-2xl font-bold mb-6">Customer Overview</h1>



        <form @submit.prevent="addCustomer" class="mb-6 flex flex-wrap gap-4">
            <input v-model="newCustomer.firstName" placeholder="First Name" required/>
            <input v-model="newCustomer.lastName" placeholder="Last Name" required/>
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

        <table v-else class="min-w-full divide-y divide-gray-200 shadow rounded-lg overflow-hidden">
            <thead class="bg-gray-50">
            <tr>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    ID
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    First Name
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    Last Name
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    Gender
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    Birthdate
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    EDIT
                </th>
                <th class="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                    Delete
                </th>

            </tr>
            </thead>
            <tbody class="bg-white divide-y divide-gray-200">
            <tr
                v-for="(customer, index) in customers"
                :key="customer.id"
                :class="index % 2 === 0 ? 'bg-white' : 'bg-gray-50'"
                class="hover:bg-blue-50 transition-colors"
            >
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ customer.id }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ customer.firstName }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ customer.lastName }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ customer.gender }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">{{ customer.birthDate }}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                    <button @click="openEditWindow(customer)" class="text-blue-600
                    hover:underline" style="cursor: pointer;">EDIT</button>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                    <button @click="removeCustomer(customer.id)" class="text-red-600
                    hover:underline" style="cursor: pointer;">DELETE</button>
                </td>
            </tr>
            </tbody>
        </table>
    </div>

    <div v-if="showEditWindow" class="fixed inset-0 flex items-center justify-center"
        style="background-color: rgba(0, 0, 0, 0.3);">
      <div class="bg-white p-6 rounded-lg shadow-lg w-96">

        <form @submit.prevent="saveUpdatedCustomer" class="mb-6">
        <input v-model="editCustomerData.firstName" placeholder="First Name" class="border rounded p-2" required/>
        <input v-model="editCustomerData.lastName" placeholder="Last Name" class="border rounded p-2" required/>
        <input v-model="editCustomerData.gender" @input="editCustomerData.gender = editCustomerData.gender.toUpperCase()"
        placeholder="Gender(W/M/D/U)" class="border rounded p-2" maxlength="1" required/>
        <input v-model="editCustomerData.birthDate" type="date" placeholder="Birthdate" class="border rounded p-2" />
        <div class="flex justify-between mt-4">
          <button @click="showEditWindow = false" type="button"
                  class="bg-gray-400 text-white px-4 py-2 rounded" style="cursor: pointer;">
            Cancel
          </button>
          <button type="submit" class="bg-blue-600 text-white px-4 py-2 rounded" style="cursor: pointer;">
            Update
          </button>
        </div>
        </form>
      </div>
    </div>
</template>