<script setup>
import {ref, watch} from 'vue';
import {updateCustomer} from "../api/customerApi.js";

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
        <div class="bg-white p-6 rounded-lg shadow-lg w-96">
            <form @submit.prevent="saveUpdatedCustomer" class="mb-6 flex flex-col gap-4">
                <input v-model="editCustomerData.lastName" placeholder="Last Name" class="border rounded p-2" required/>
                <input v-model="editCustomerData.firstName" placeholder="First Name" class="border rounded p-2" required/>
                <input v-model="editCustomerData.gender" @input="editCustomerData.gender = editCustomerData.gender.toUpperCase()"
                       placeholder="Gender(W/M/D/U)" class="border rounded p-2" maxlength="1" required/>
                <input v-model="editCustomerData.birthDate" type="date" class="border rounded p-2"/>
                <div class="flex justify-between mt-4">
                    <button @click="emit('close')" type="button"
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


