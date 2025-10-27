import axios from "axios";

const api = axios.create({
    baseURL: "http://localhost:8080/test/resources",
    headers: {
        "Content-Type": "application/json",
    }
});

export const getFilteredReadings = async ({customer, start, end, kindOfMeter}) => {
    try {
        const params = {};
        if (customer) params.customer = customer;
        if (start) params.start = start;
        if (end) params.end = end;
        if (kindOfMeter) params.kindOfMeter = kindOfMeter;

        const response = await api.get("/readings", {params});
        return response.data;
    } catch (error) {
        console.error("Error fetching filtered readings:", error);
        throw error;
    }
};

export const getReadingById = async (id) => {
    try {
        const response = await api.get(`/readings/${id}`);
        return response.data;
    } catch (error) {
        console.error(`Error fetching reading with ID ${id}:`, error);
        throw error;
    }
};

export const createReading = async (readingData) => {
    try {
        const response = await api.post("/readings", readingData);
        return response.data;
    } catch (error) {
        console.error("Error creating reading:", error);
        throw error;
    }
};

export const updateReading = async (id, readingData) => {
    try {
        const response = await api.put(`/readings/${id}`, readingData);
        return response.data;
    } catch (error) {
        console.error(`Error updating reading with ID ${id}:`, error);
        throw error;
    }
};

export const deleteReading = async (id) => {
    try {
        const response = await api.delete(`/readings/${id}`);
        return response.data;
    } catch (error) {
        console.error(`Error deleting reading with ID ${id}:`, error);
        throw error;
    }
};

export const exportReadings = async (format) => {
    try {
        const response = await api.get('/readings/export', {
            params: { format: format.toLowerCase() },
            responseType: 'blob'
        });

        const blob = new Blob([response.data], { type: response.headers['content-type'] });
        const url = window.URL.createObjectURL(blob);

        const link = document.createElement('a');
        link.href = url;
        link.download = `readings.${format.toLowerCase()}`;
        document.body.appendChild(link);
        link.click()

        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
    } catch (error) {
        console.error(`Error exporting readings (${format}):`, error);
        alert("Export failed: " + error.message);
    }
};

export const importReadings = async (file) => {
    const formData = new FormData();
    formData.append('file', file);
    const format = file.name.split('.').pop().toLowerCase();
    formData.append('format', format);

    try {
        await api.post('/readings/import', formData, {
            headers: { 'Content-Type': 'multipart/form-data' }
        });
    } catch (error) {
        console.error("Error importing readings:", error);
        throw error;
    }
}