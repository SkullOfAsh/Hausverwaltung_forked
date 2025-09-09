import axios from "axios";

const api = axios.create({
    baseURL: "http://localhost:8080",
    headers: {
        "Content-Type": "application/json",
        "Access-Control-Allow-Origin": "*",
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
        console.error("Error fetching readings:", error);
        throw error;
    }
};
export const getReadings = async () => {
    try {
        const response = await api.get("/readings");
        return response.data;
    } catch (error) {
        console.error("Error fetching readings:", error);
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
}
export const createReading = async (readingData) => {
    try {
        const wrapper = {reading: readingData};
        const response = await api.post("/readings", wrapper);
        return response.data;
    } catch (error) {
        console.error("Error creating reading:", error);
        throw error;
    }
}
export const updateReading = async (id, readingData) => {
    try {
        const response = await api.put(`/readings/${id}`, readingData);
        return response.data;
    } catch (error) {
        console.error(`Error updating reading with ID ${id}:`, error);
        throw error;
    }
}
export const deleteReading = async (id) => {
    try {
        const response = await api.delete(`/readings/${id}`);
        return response.data;
    } catch (error) {
        console.error(`Error deleting reading with ID ${id}:`, error);
        throw error;
    }
}