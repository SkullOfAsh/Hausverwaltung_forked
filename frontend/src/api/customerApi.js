import axios from "axios";

const api = axios.create({
  baseURL: "http://localhost:8080",
    headers: {
        "Content-Type": "application/json",
        "Access-Control-Allow-Origin": "*",
    }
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
        const wrapper = { customer: customerData };
        const response = await api.post("/customers", wrapper);
        return response.data;
    } catch (error) {
        console.error("Error creating customer:", error);
        throw error;
    }
}
export const updateCustomer = async (customerData) => {
    try {
        const wrapper = { customer: customerData };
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