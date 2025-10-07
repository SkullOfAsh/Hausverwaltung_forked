    import axios from "axios";

    const api = axios.create({
        baseURL: "http://localhost:8080",
        headers: {
            "Content-Type": "application/json",
            "Access-Control-Allow-Origin": "*",
        }
    });

    // --- Readings CRUD ---
    export const getReadings = async () => {
        try {
            const response = await api.get("/readings");
            return response.data;
        } catch (error) {
            console.error("Error fetching readings:", error);
            throw error;
        }
    };

    export const getFilteredReadings = async ({ customer, start, end, kindOfMeter }) => {
        try {
            const params = {};
            if (customer) params.customer = customer;
            if (start) params.start = start;
            if (end) params.end = end;
            if (kindOfMeter) params.kindOfMeter = kindOfMeter;

            const response = await api.get("/readings", { params });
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
            const wrapper = { reading: readingData };
            const response = await api.post("/readings", wrapper);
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

    // --- Import/Export ---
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
    };

    // frontend/src/api/readingApi.js

    export const exportReading = ({ readings, format }) => {
        if (!readings || readings.length === 0) {
            alert("Keine Ablesungen zum Exportieren vorhanden!");
            return;
        }

        let dataStr;
        let mimeType;
        let filename = `readings_export.${format}`;

        switch(format.toLowerCase()) {
            case 'json':
                dataStr = JSON.stringify(readings, null, 2);
                mimeType = 'application/json';
                break;
            case 'csv':
                dataStr = readingsToCsv(readings);
                mimeType = 'text/csv';
                break;
            case 'xml':
                dataStr = readingsToXml(readings);
                mimeType = 'application/xml';
                break;
            default:
                alert("Unbekanntes Format: " + format);
                return;
        }

        const blob = new Blob([dataStr], { type: mimeType });
        const url = URL.createObjectURL(blob);

        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();

        URL.revokeObjectURL(url);
    };

    const readingsToCsv = (readings) => {
        const dateFormatter = (d) => {
            const date = new Date(d);
            return `${String(date.getDate()).padStart(2,'0')}.${String(date.getMonth()+1).padStart(2,'0')}.${date.getFullYear()}`;
        };

        let csv = '';
        readings.forEach(r => {
            csv += `"Kunde";"${r.customer.id}"\n`;
            csv += `"Zählernummer";"${r.meterId}"\n`;
            csv += `;;\n`;
            csv += `"Datum";"Zählerstand in MWh";"Kommentar"\n`;
            csv += `${dateFormatter(r.dateOfReading)};${r.meterCount};${r.comment || ''}\n\n`;
        });

        return csv;
    };

    const readingsToXml = (readings) => {
        const dateFormatter = (d) => {
            const date = new Date(d);
            return `${String(date.getDate()).padStart(2,'0')}.${String(date.getMonth()+1).padStart(2,'0')}.${date.getFullYear()}`;
        };

        let xml = `<?xml version="1.0" encoding="UTF-8"?>\n<readings>\n`;
        readings.forEach(r => {
            xml += `  <reading>\n`;
            xml += `    <customerId>${r.customer.id}</customerId>\n`;
            xml += `    <meterId>${r.meterId}</meterId>\n`;
            xml += `    <date>${dateFormatter(r.dateOfReading)}</date>\n`;
            xml += `    <meterCount>${r.meterCount}</meterCount>\n`;
            xml += `    <comment>${r.comment || ''}</comment>\n`;
            xml += `    <substitute>${r.substitute}</substitute>\n`;
            xml += `    <kindOfMeter>${r.kindOfMeter}</kindOfMeter>\n`;
            xml += `  </reading>\n`;
        });
        xml += `</readings>`;
        return xml;
    };



