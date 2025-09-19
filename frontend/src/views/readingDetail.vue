<script setup>
import {ref, watch} from 'vue';
import Dialog from "primevue/dialog";
import InputText from "primevue/inputtext";
//import StepperPanel from 'primevue/stepperpanel';
import Stepper from 'primevue/stepper';
import StepList from 'primevue/steplist';
import StepPanels from 'primevue/steppanels';
import StepItem from 'primevue/stepitem';
import Step from 'primevue/step';
import StepPanel from 'primevue/steppanel';
import Button from "primevue/button";

import Select from 'primevue/select';


import DatePicker from 'primevue/datepicker';


import InputGroup from 'primevue/inputgroup';
import InputGroupAddon from 'primevue/inputgroupaddon';

import {updateReading} from "../api/readingApi.js";
import InputMask from "primevue/inputmask";

const customer = ref('');
const props = defineProps({reading: Object});
const emit = defineEmits(['close']);

const localReading = ref({...props.reading});
const activeStep = ref(0);

watch(() => props.reading, (newVal) => {
    localReading.value = {...newVal};
});

const saveUpdatedReading = async () => {
    try {
        await updateReading(localReading.value);
        emit('close');
    } catch (e) {
        alert('Error while trying to edit reading: ' + e.message);
    }
}

const uuidRegex =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

const isValidUuid = () => uuidRegex.test(customer.value);

</script>

<template>
    <Dialog header="Reading Bearbeiten" :modal="true" :closable="false">
        <div class="card">
            <Stepper value="1">
                <StepItem value="1">
                    <Step>Kunde</Step>
                    <StepPanel v-slot="{ activateCallback }">
                        <div class="flex flex-col h-48">
                            <div
                                class="border-2 border-dashed border-surface-200 dark:border-surface-700 rounded bg-surface-50 dark:bg-surface-950 flex-auto flex justify-center items-center font-medium">
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-user"></i>
                                    </InputGroupAddon>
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
                            </div>
                        </div>
                        <div class="py-6">
                            <Button label="Next" @click="activateCallback('2')"/>
                        </div>
                    </StepPanel>
                </StepItem>
                <StepItem value="2">
                    <Step>Date of Reading</Step>
                    <StepPanel v-slot="{ activateCallback }">
                        <div class="flex flex-col h-48">
                            <div
                                class="border-2 border-dashed border-surface-200 dark:border-surface-700 rounded bg-surface-50 dark:bg-surface-950 flex-auto flex justify-center items-center font-medium">
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-calendar"></i>
                                    </InputGroupAddon>
                                    <DatePicker v-model="w"/>
                                </InputGroup>
                            </div>
                        </div>
                        <div class="flex py-6 gap-2">
                            <Button label="Back" severity="secondary" @click="activateCallback('1')"/>
                            <Button label="Next" @click="activateCallback('3')"/>
                        </div>
                    </StepPanel>
                </StepItem>
                <StepItem value="3">
                    <Step>Header III</Step>
                    <StepPanel v-slot="{ activateCallback }">
                        <div class="flex flex-col h-48">
                            <div
                                class="border-2 border-dashed border-surface-200 dark:border-surface-700 rounded bg-surface-50 dark:bg-surface-950 flex-auto flex justify-center items-center font-medium">
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-check"></i>
                                    </InputGroupAddon>
                                    <Select
                                        v-model="localReading.kindOfMeter"
                                        :options="[{label: 'Strom', value: 'Strom'}, {label: 'Wasser', value: 'Wasser'}, {label: 'Gas', value: 'Gas'}]"
                                        :placeholder="localReading.kindOfMeter ? localReading.kindOfMeter : 'Art des Zählers wählen'"
                                        option-label="label"
                                        option-value="value"
                                        class="p-inputtext p-component w-full"
                                    />
                                </InputGroup>
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-check"></i>
                                    </InputGroupAddon>
                                    <InputText v-model="localReading.meterCount" placeholder="Value"
                                               class="p-inputtext p-component w-full"/>
                                </InputGroup>
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-check"></i>
                                    </InputGroupAddon>
                                    <InputText v-model="localReading.meterId" placeholder="Value"
                                               class="p-inputtext p-component w-full" required/>
                                </InputGroup>
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-check"></i>
                                    </InputGroupAddon>
                                    <InputText v-model="localReading.comment" placeholder="Comment"
                                               class="p-inputtext p-component w-full"/>
                                </InputGroup>
                                <InputGroup>
                                    <InputGroupAddon>
                                        <i class="pi pi-check"></i>
                                    </InputGroupAddon>
                                    <!--                                    <InputText v-model="localReading.substitute" placeholder="Value"-->
                                    <!--                                               class="p-inputtext p-component w-full"/>-->
                                    <Select
                                        v-model="localReading.substitute"
                                        :options="[{label: 'Ja', value: true}, {label: 'Nein', value: false}]"
                                        :placeholder="localReading.substitute === true ? 'Ja' : (localReading.substitute === false ? 'Nein' : 'Substitute wählen')"
                                        option-label="label"
                                        option-value="value"
                                        class="p-inputtext p-component w-full"
                                    />
                                </InputGroup>
                            </div>
                        </div>
                        <div class="py-6">
                            <Button label="Back" severity="secondary" @click="activateCallback('2')"/>
                        </div>
                    </StepPanel>
                </StepItem>
            </Stepper>
        </div>

        <!--        <div class="flex flex-col gap-6">-->
        <!--            <div>-->
        <!--                <label class="block font-bold mb-3">Customer ID</label>-->
        <!--                <InputText v-if="localReading.customer" v-model="localReading.customer.id" disabled/>-->
        <!--                <InputText v-else value="" disabled/>-->
        <!--            </div>-->
        <!--            <div>-->
        <!--                <label class="block font-bold mb-3">Date Of Reading</label>-->
        <!--                <InputText v-model="localReading.dateOfReading"/>-->
        <!--            </div>-->
        <!--            <div>-->
        <!--                <label class="block font-bold mb-3">Kind Of Meter</label>-->
        <!--                <InputText v-model="localReading.kindOfMeter"/>-->
        <!--            </div>-->
        <!--            <div>-->
        <!--                <label class="block font-bold mb-3">Value</label>-->
        <!--                <InputText v-model="localReading.value"/>-->
        <!--            </div>-->
        <!--        </div>-->
        <!--        <template #footer>-->
        <!--            <Button label="Abbrechen" icon="pi pi-times" text @click="cancel"/>-->
        <!--            <Button label="Speichern" icon="pi pi-check" @click="save"/>-->
        <!--        </template>-->
    </Dialog>
</template>