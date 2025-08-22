<template>
    <div class="flex justify-center">
        <div class="w-1/2 bg-white p-4 rounded-lg shadow">
            <Bar
                id="my-chart-id"
                :options="chartOptions"
                :data="chartData"
            />
        </div>
    </div>
</template>

<script>
import {Bar} from 'vue-chartjs'
import {Chart as ChartJS, Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale} from 'chart.js'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale)

export default {
    name: 'BarChart',
    components: {Bar},
    data() {
        return {
            chartData: {
                labels: ['January', 'February', 'March'],
                datasets: [{data: [40, 20, 12]}]
            },
            chartOptions: {
                responsive: true
            }
        }
    }
}
</script>