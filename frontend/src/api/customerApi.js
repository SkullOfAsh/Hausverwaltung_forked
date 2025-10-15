import axios from "axios";

const api = axios.create({
    baseURL: "http://localhost:8080/test/ressources",
});

export const getCustomers = async () => {
    try {
        const response = await api.get("/customers");
        return response.data;
    } catch (error) {
        console.error("Error fetching customers:", error);
        throw error;
    }
};
export const getCustomerById = async (id) => {
    try {
        const response = await api.get(`/customers/${id}`);
        return response.data;
    } catch (error) {
        console.error(`Error fetching customer with ID ${id}:`, error);
        throw error;
    }
};
export const createCustomer = async (customerData) => {
    try {
        //wrapper since customer.json needs "required": ["customer"] -> API looks for it
        const wrapper = {customer: customerData};
        const response = await api.post("/customers", wrapper);
        return response.data;
    } catch (error) {
        console.error("Error creating customer:", error);
        throw error;
    }
}
export const updateCustomer = async (customerData) => {
    try {
        const wrapper = {customer: customerData};
        const response = await api.put("/customers", wrapper);
        return response.data;
    } catch (error) {
        console.error(`Error updating customer with ID ${customerData.id}:`, error);
        throw error;
    }
}
export const deleteCustomer = async (id) => {
    try {
        const response = await api.delete(`/customers/${id}`);
        return response.data;
    } catch (error) {
        console.error(`Error deleting customer with ID ${id}:`, error);
        throw error;
    }
}


export const exportCustomer = async (format) => {
    try {
        const response = await api.get('/customers/export', {
            params: { format: format.toLowerCase() },
            //blob because we need to download file
            responseType: 'blob'
        });

        const blob = new Blob([response.data], { type: response.headers['content-type'] });
        const url = window.URL.createObjectURL(blob);

        const link = document.createElement('a');
        link.href = url;
        link.download = `customers.${format.toLowerCase()}`;
        document.body.appendChild(link);
        link.click();

        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
    } catch (error) {
        console.error(`Error exporting customers (${format}):`, error);
        alert("Export failed: " + error.message);
    }
};

export const importCustomer = async (file) => {
    const formData = new FormData();
    formData.append('file', file);
    //pop takes last name of array filename.json -> json
    const format = file.name.split('.').pop().toLowerCase();
    //'format' is key name; format is actual format
    formData.append('format', format);

    try {
        await api.post('/customers/import', formData, {
        //server needs to recognize file correctly
            headers: { 'Content-Type': 'multipart/form-data' }
        });
    } catch (error) {
        console.error("Error importing customers:", error);
        throw error;
    }
};





