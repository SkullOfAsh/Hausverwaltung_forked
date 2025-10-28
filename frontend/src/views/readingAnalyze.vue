<script setup>
import Chart from 'primevue/chart';
import Dropdown from 'primevue/dropdown';
import {ref, onMounted, watch, inject} from "vue";
import {getFilteredReadings} from "../api/readingApi.js";

//inject dark mode setting from parent (used to adjust chart colors)
const isDark = inject('isDark')

const searchQuery = ref('');
const showCharts = ref(false);

const errorMessage = ref('');

//called when user clicks the "Search" button
//-> validates the input, retrieves measurements from the backend and displays charts
const searchCustomer = async () => {
    errorMessage.value = '';  //reset any previous error
    showCharts.value = false; //hide charts initially

    if (!searchQuery.value) {
        errorMessage.value = 'Bitte geben Sie eine Kunden-ID ein.';
        return;
    }

    try {
        //fetch readings from backend with current filters
        await fetchReadings();

        //if no readings were found, show error
        if (!readings.value || readings.value.length === 0) {
            errorMessage.value = 'Kein Kunde gefunden oder keine Daten vorhanden.';
            return;
        }

        //show charts only if data is available
        showCharts.value = true;
    } catch (err) {
        console.error(err);
        errorMessage.value = 'Fehler beim Abrufen der Daten.';

    }
};

//dropdown options for meter types
const kindOfMeters = [
    {name: 'Alle', code: ''},
    {name: 'Strom', code: 'STROM'},
    {name: 'Wasser', code: 'WASSER'},
    {name: 'Heizung', code: 'HEIZUNG'}
];
const selectedKindOfMeter = ref(kindOfMeters[0]);

//dropdown options for period aggregation
const periodOptions = [
    {name: 'Monat', code: 'month'},
    {name: 'Jahr', code: 'year'}
];

const selectedPeriod = ref(periodOptions[0]);

//stores all readings retrieved from API
const readings = ref([]);

//fetches readings from backend API based on selected filters
//->uses the API helper getFilteredReadings from readingApi.js
const fetchReadings = async () => {
    const filters = {};
    if (selectedKindOfMeter.value.code) {
        filters.kindOfMeter = selectedKindOfMeter.value.code;
    }
    if (searchQuery.value) {
        filters.customer = searchQuery.value;
    } else {
        readings.value = [];
        return;
    }

    //request filtered readings via API helper
    const allReadings = await getFilteredReadings(filters);
    readings.value = allReadings;
};


// 1. Time Series Line Chart
//Creates a line chart (time series) of measured values for the selected meter type
//->Data is sorted chronologically and displayed with the date as a label
function getLineChartData() {
    //sort readings chronologically by date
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

//Line chart options (colors, axes, etc.)
//→ automatically adapts to dark/light mode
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


// 2. Aggregated Comparison by Month/Year
//Creates a bar chart to display monthly/annual consumption differences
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

//bar chart options (same as line chart)
//Uses the same visual options as the line chart
function getBarChartOptions() {
    return getLineChartOptions();
}

//helper: Groups measured values by month/year
//-> Calculates the difference between the last and second-to-last measurement of each period
//-> Useful for displaying consumption trends
function aggregateByPeriod(readings, period) {
    //sort all readings by date
    const sortedReadings = [...readings].sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));

    //group by month or year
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
        //take last reading of month chronological
        const lastReading = arr.sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading)).slice(-1)[0];
        const last = lastReading.meterCount;

        const diff = lastMeterCount !== null ? last - lastMeterCount : 0;
        lastMeterCount = last;

        //set lable right
        const label = lastKey
            ? `${lastKey} → ${key}`
            : key; //first bar: just first month/year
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

// 3. Pie Chart for Meter Type Distribution
//Creates a pie chart to display the percentage distribution by meter type
//->Sums all measured values by type (e.g., electricity, water, heating)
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

//->ensures legible legend colors in dark/light mode
function getPieChartOptions() {
    const textColor = isDark.value ? '#f9fafb' : '#333';
    return {plugins: {legend: {labels: {color: textColor}}}};
}

// 4. Interval Consumption Differences
//Creates a bar chart with differences between consecutive readings
//->shows consumption within individual time periods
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

//helper:
//Calculates the sum of all differences between readings for each period (month/year)
//->serves as the basis for getColumnChartData()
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

// 5. Multi-Line Comparison per Meter Type
//Creates a line chart with separate lines for electricity, water, and heating
//->shows consumption trends per meter type over time
function getMultiLineChartData() {
    const allKinds = ['STROM', 'WASSER', 'HEIZUNG']; //all kind of meter that should always be shown
    const meterGroups = {};

    //initialize group
    allKinds.forEach(kind => {
        meterGroups[kind] = [];
    });

    //sort readings chronological
    const sortedReadings = [...readings.value].sort((a, b) => new Date(a.dateOfReading) - new Date(b.dateOfReading));

    //all unique date labels (chronological)
    const labels = Array.from(new Set(sortedReadings.map(r => formatDate(r.dateOfReading))));

    //fill records
    allKinds.forEach(kind => {
        const dataMap = {};
        sortedReadings
            .filter(r => r.kindOfMeter === kind)
            .forEach(r => {
                dataMap[formatDate(r.dateOfReading)] = r.meterCount;
            });

        //fill missing values with previous value (or 0)
        let lastValue = 0;
        meterGroups[kind] = labels.map(l => {
            if (dataMap[l] !== undefined) lastValue = dataMap[l];
            return lastValue;
        });
    });

    //datasets for Chart.js
    const datasets = allKinds.map((kind, idx) => ({
        label: kind,
        data: meterGroups[kind],
        fill: false,
        borderColor: ['#42A5F5', '#66BB6A', '#FFA726', '#AB47BC'][idx % 4],
        tension: 0.4
    }));

    return { labels, datasets };
}

//helper: Format date for chart labels (dd.mm.yyyy)
function formatDate(dateStr) {
    const d = new Date(dateStr);
    return `${d.getDate().toString().padStart(2, '0')}.${(d.getMonth() + 1).toString().padStart(2, '0')}.${d.getFullYear()}`;
}

//Measurement values are loaded immediately upon initialization
//and re-retrieved when changes are made to the dropdowns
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
