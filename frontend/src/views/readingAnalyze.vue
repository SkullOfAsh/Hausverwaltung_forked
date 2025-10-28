<script setup>
import Chart from 'primevue/chart';
import Dropdown from 'primevue/dropdown';
import {ref, onMounted, watch, inject} from "vue";
import {getFilteredReadings} from "../api/readingApi.js";

const isDark = inject('isDark')

const searchQuery = ref('');
const showCharts = ref(false);

const errorMessage = ref('');

const searchCustomer = async () => {
    errorMessage.value = '';  // Reset
    showCharts.value = false; // Charts erstmal verstecken

    if (!searchQuery.value) {
        errorMessage.value = 'Bitte geben Sie eine Kunden-ID ein.';
        return;
    }

    try {
        await fetchReadings();

        if (!readings.value || readings.value.length === 0) {
            errorMessage.value = 'Kein Kunde gefunden oder keine Daten vorhanden.';
            return;
        }

        showCharts.value = true; // Charts nur zeigen, wenn Daten vorhanden
    } catch (err) {
        console.error(err);
        errorMessage.value = 'Fehler beim Abrufen der Daten.';
    }
};





const kindOfMeters = [
    {name: 'Alle', code: ''},
    {name: 'Strom', code: 'STROM'},
    {name: 'Wasser', code: 'WASSER'},
    {name: 'Heizung', code: 'HEIZUNG'}
];
const selectedKindOfMeter = ref(kindOfMeters[0]);

const periodOptions = [
    {name: 'Monat', code: 'month'},
    {name: 'Jahr', code: 'year'}
];
const selectedPeriod = ref(periodOptions[0]);

const readings = ref([]);

const fetchReadings = async () => {
    const filters = {};
    if (selectedKindOfMeter.value.code) {
        filters.kindOfMeter = selectedKindOfMeter.value.code;
    }
    if (searchQuery.value) {
        filters.customer = searchQuery.value; // hier an Backend angepasst
    } else {
        readings.value = [];
        return;
    }


    const allReadings = await getFilteredReadings(filters);
    readings.value = allReadings;
};


// 1. Zeitreihe
function getLineChartData() {
    const sorted = [...readings.value].sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));
    return {
        labels: sorted.map(r => formatDate(r.dateOfReading)),
        datasets: [{
            label: selectedKindOfMeter.value.name === 'Alle' ? 'Alle Zählerarten' : selectedKindOfMeter.value.name,
            data: sorted.map(r => r.meterCount),
            fill: false,
            borderColor: '#42A5F5',
            tension: 0.4
        }]
    };
}

function getLineChartOptions() {
    const textColor = isDark.value ? '#f9fafb' : '#333';
    const gridColor = isDark.value ? 'rgba(249, 250, 251, 0.2)' : '#eee';
    return {
        maintainAspectRatio: false,
        aspectRatio: 0.6,
        plugins: {legend: {labels: {color: textColor}}},
        scales: {
            x: {ticks: {color: textColor}, grid: {color: gridColor}},
            y: {ticks: {color: textColor}, grid: {color: gridColor}}
        }
    };
}


// 2. Summenvergleich pro Monat/Jahr
function getBarChartData() {
    const data = aggregateByPeriod(readings.value, selectedPeriod.value.code);
    return {
        labels: data.map(d => d.period),
        datasets: [{
            label: 'Differenz Monate',
            data: data.map(d => d.value),
            backgroundColor: '#42A5F5'
        }]
    };
}

function getBarChartOptions() {
    return getLineChartOptions();
}

function aggregateByPeriod(readings, period) {
    // Sortiere alle Ablesungen nach Datum
    const sortedReadings = [...readings].sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));

    // Gruppiere nach Monat oder Jahr
    const groups = {};
    sortedReadings.forEach(r => {
        const date = new Date(r.dateOfReading);
        const key = period === 'year'
            ? date.getFullYear().toString()
            : `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
        if (!groups[key]) groups[key] = [];
        groups[key].push(r);
    });

    let lastMeterCount = null;
    let lastKey = null;

    return Object.entries(groups).map(([key, arr]) => {
        // Nimm die letzte Ablesung des Monats chronologisch
        const lastReading = arr.sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading)).slice(-1)[0];
        const last = lastReading.meterCount;

        const diff = lastMeterCount !== null ? last - lastMeterCount : 0;
        lastMeterCount = last;

        // Label richtig setzen
        const label = lastKey
            ? `${lastKey} → ${key}`
            : key; // erster Balken: einfach der erste Monat/Jahr
        lastKey = key;

        return {
            period: label,
            value: diff
        };
    });
}



function getMonthKey(key) {
    const [year, month] = key.split('-');
    return `${year}-${month}`;
}

// 3. Prozentuale Verteilung
function getPieChartData() {
    const sums = {};
    readings.value.forEach(r => {
        const key = r.kindOfMeter || 'Unbekannt';
        sums[key] = (sums[key] || 0) + Number(r.meterCount);
    });
    return {
        labels: Object.keys(sums),
        datasets: [{
            data: Object.values(sums),
            backgroundColor: ['#42A5F5', '#66BB6A', '#FFA726', '#AB47BC']
        }]
    };
}

function getPieChartOptions() {
    const textColor = isDark.value ? '#f9fafb' : '#333';
    return {plugins: {legend: {labels: {color: textColor}}}};
}

// 4. Verbrauch pro Intervall (Differenzen)
function getColumnChartData() {
    const data = aggregateIntervalDiffs(readings.value, selectedPeriod.value.code);
    return {
        labels: data.map(d => d.period),
        datasets: [{
            label: 'Ablesungs-Differenz',
            data: data.map(d => d.value),
            backgroundColor: '#FFA726'
        }]
    };
}

function aggregateIntervalDiffs(readings, period) {
    const groups = {};
    readings.forEach(r => {
        const date = new Date(r.dateOfReading);
        const key = period === 'year'
            ? date.getFullYear()
            : `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
        if (!groups[key]) groups[key] = [];
        groups[key].push(r);
    });
    return Object.entries(groups).map(([key, arr]) => {
        const sorted = arr.sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));
        let diffs = [];
        for (let i = 1; i < sorted.length; i++) {
            diffs.push(sorted[i].meterCount - sorted[i - 1].meterCount);
        }
        return {period: key, value: diffs.reduce((a, b) => a + b, 0)};
    });
}

// 5. Kundenspezifischer Vergleich (Multi-Line)
function getMultiLineChartData() {
    const allKinds = ['STROM', 'WASSER', 'HEIZUNG']; // alle Zählerarten, die immer angezeigt werden sollen
    const meterGroups = {};

    // Initialisiere Gruppen
    allKinds.forEach(kind => {
        meterGroups[kind] = [];
    });

    // Sortiere Ablesungen chronologisch
    const sortedReadings = [...readings.value].sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));

    // Alle eindeutigen Datumslabels (chronologisch)
    const labels = Array.from(new Set(sortedReadings.map(r => formatDate(r.dateOfReading))));

    // Datensätze füllen
    allKinds.forEach(kind => {
        const dataMap = {};
        sortedReadings
            .filter(r => r.kindOfMeter === kind)
            .forEach(r => {
                dataMap[formatDate(r.dateOfReading)] = r.meterCount;
            });

        // Fehlende Werte mit vorherigem Wert füllen (oder 0)
        let lastValue = 0;
        meterGroups[kind] = labels.map(l => {
            if (dataMap[l] !== undefined) lastValue = dataMap[l];
            return lastValue;
        });
    });

    // Datasets für Chart.js
    const datasets = allKinds.map((kind, idx) => ({
        label: kind,
        data: meterGroups[kind],
        fill: false,
        borderColor: ['#42A5F5', '#66BB6A', '#FFA726', '#AB47BC'][idx % 4],
        tension: 0.4
    }));

    return { labels, datasets };
}


function formatDate(dateStr) {
    const d = new Date(dateStr);
    return `${d.getDate().toString().padStart(2, '0')}.${(d.getMonth() + 1).toString().padStart(2, '0')}.${d.getFullYear()}`;
}

onMounted(fetchReadings);
watch([selectedKindOfMeter, selectedPeriod], fetchReadings);


</script>

<template>
    <div class="p-6 max-w-6xl mx-auto">
        <div class="card mb-4 flex gap-4 items-center">
            <input type="text" v-model="searchQuery" placeholder="Kunden-ID suchen" class="p-2 border rounded"/>
            <button
                @click="searchCustomer"
                :disabled="!searchQuery"
                class="px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 disabled:opacity-50
                disabled:cursor-not-allowed cursor-pointer">
                Suchen
            </button>
            <Dropdown v-model="selectedKindOfMeter" :options="kindOfMeters" optionLabel="name"
                      placeholder="Zählerart wählen"/>
            <Dropdown v-model="selectedPeriod" :options="periodOptions" optionLabel="name"
                      placeholder="Zeitraum wählen"/>
        </div>
        <div class="text-red-500 mt-2" v-if="errorMessage">
            {{ errorMessage }}
        </div>
        <div v-if="showCharts">
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6 flex-box">
                <div class="card">
                    <h2 class="mb-2 font-bold">Zeitreihe</h2>
                    <Chart type="line" :data="getLineChartData()" :options="getLineChartOptions()" class="h-[20rem]"/>
                </div>
                <div class="card">
                    <h2 class="mb-2 font-bold">Summe-Differenz</h2> <!--Summenvergleich-->
                    <Chart type="bar" :data="getBarChartData()" :options="getBarChartOptions()" class="h-[20rem]"/>
                </div>
                <div class="card">
                    <h2 class="mb-2 font-bold">Prozentuale Verteilung</h2>
                    <Chart type="pie" :data="getPieChartData()" :options="getPieChartOptions()" class="h-[20rem]"/>
                </div>
                <div class="card">
                    <h2 class="mb-2 font-bold">Differenz zwischen mehreren Ablesungen im gleichen Zeitraum</h2> <!--Verbrauch pro Intervall-->
                    <Chart type="bar" :data="getColumnChartData()" :options="getBarChartOptions()" class="h-[20rem]"/>
                </div>
                <div class="card">
                    <h2 class="mb-2 font-bold">Zählerspezifischer Vergleich</h2>
                    <Chart type="line" :data="getMultiLineChartData()" :options="getLineChartOptions()" class="h-[20rem]"/>
                </div>
            </div>
        </div>
        <div v-else class="text-center text-gray-500">
            Bitte geben Sie eine Kunden-ID ein und klicken Sie auf „Suchen“, um Daten anzuzeigen.
        </div>
    </div>
</template>
