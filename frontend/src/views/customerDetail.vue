<script setup>
import {ref, watch} from 'vue';
import {updateCustomer} from "../api/customerApi.js";
import InputText from 'primevue/inputtext';
import Button from 'primevue/button';

const props = defineProps({ customer: Object });
const emit = defineEmits(['close']);

const editCustomerData = ref({ ...props.customer });

watch(() => props.customer, (newVal) => {
    editCustomerData.value = { ...newVal };
});

function checkGender(gender) {
    if (!["M","W","U","D"].includes(gender)) {
        alert("Gender has to be M, W, U or D");
        return false;
    }
    return true;
}

async function saveUpdatedCustomer(){
    try{
        if(checkGender(editCustomerData.value.gender)){
            await updateCustomer(editCustomerData.value);
            emit('close');
        }
    }catch(e){
        alert('Error while trying to edit customer: ' + e.message);
    }
}
</script>

<template>
    <div class="fixed inset-0 flex items-center justify-center" style="background-color: rgba(0, 0, 0, 0.3);">
        <div class="bg-white dark:bg-gray-800 p-6 rounded-lg shadow-lg w-96">
            <form @submit.prevent="saveUpdatedCustomer" class="mb-6 flex flex-col gap-4">
                <InputText v-model="editCustomerData.lastName" placeholder="Last Name" class="border rounded p-2 w-full" required/>
                <InputText v-model="editCustomerData.firstName" placeholder="First Name" class="border rounded p-2 w-full" required/>
                <InputText v-model="editCustomerData.gender"
                           @input="editCustomerData.gender = editCustomerData.gender.toUpperCase()"
                           placeholder="Gender(W/M/D/U)" class="border rounded p-2 w-full" maxlength="1" required/>
                <InputText v-model="editCustomerData.birthDate" type="date" class="border rounded p-2 w-full"/>

                <div class="flex justify-between mt-4">
                    <Button @click="emit('close')" type="button" label="Cancel" class="p-button-secondary" />
                    <Button type="submit" label="Update" class="p-button-primary" />
                </div>
            </form>
        </div>
    </div>
</template>

