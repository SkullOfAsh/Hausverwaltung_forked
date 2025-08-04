# Communication Protocol for Customer and Reading Management

---

## Customers

| **Path**            | **Method** | **Consumes** | **Produces** | **Response Codes**                                       | **Description**                                                                                                                                                                                              | **References**                              |
|---------------------|------------|--------------|--------------|----------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------|
| `/customers`        | `POST`     | `JSON`       | `JSON`       | **201 (Created)**, **400 (Bad Request)**                 | The server assigns a unique UUID to the submitted customer object (**if not already set**), stores it in the database, and returns it including UUID with status **201**.                                    | See **Note #1** and **JSON Schema #1**      |
| `/customers`        | `PUT`      | `JSON`       | `TEXT_PLAIN` | **200 (OK)**, **400 (Bad Request)**, **404 (Not Found)** | The server updates the stored customer object with the values of the submitted object and returns a plain text response with status **200**.                                                                 | See **Notes #1, #2** and **JSON Schema #1** |
| `/customers`        | `GET`      | –            | `JSON`       | **200 (OK)**                                             | Returns a list of **all stored customers**. If none exist, the list will be empty.                                                                                                                           | See **JSON Schema #3**                      |
| `/customers/{uuid}` | `GET`      | –            | `JSON`       | **200 (OK)**, **404 (Not Found)**                        | Returns the customer object for the given **UUID**.                                                                                                                                                          | See **Note #2** and **JSON Schema #1**      |
| `/customers/{uuid}` | `DELETE`   | –            | `JSON`       | **200 (OK)**, **404 (Not Found)**                        | Deletes the customer with the specified **UUID**. Readings remain in the database, and the `customer` attribute is set to `null`. Returns deleted customer and list of their readings with `customer: null`. | See **Note #2** and **JSON Schema #5**      |

---

## Readings

| **Path**                                                               | **Method** | **Consumes** | **Produces** | **Response Codes**                                       | **Description**                                                                                                                                                                         | **References**                              |
|------------------------------------------------------------------------|------------|--------------|--------------|----------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------|
| `/readings`                                                            | `POST`     | `JSON`       | `JSON`       | **201 (Created)**, **400 (Bad Request)**                 | The server assigns a **unique UUID (if not set)**, stores the reading, and returns it including UUID with status **201**. If the associated **customer does not exist, it is created**. | See **Note #1** and **JSON Schema #2**      |
| `/readings`                                                            | `PUT`      | `JSON`       | `TEXT_PLAIN` | **200 (OK)**, **400 (Bad Request)**, **404 (Not Found)** | Updates the stored reading object with the submitted values.                                                                                                                            | See **Notes #1, #2** and **JSON Schema #2** |
| `/readings/{uuid}`                                                     | `GET`      | –            | `JSON`       | **200 (OK)**, **404 (Not Found)**                        | Returns the reading object with the given **UUID**.                                                                                                                                     | See **Note #2** and **JSON Schema #2**      |
| `/readings/{uuid}`                                                     | `DELETE`   | –            | `JSON`       | **200 (OK)**, **404 (Not Found)**                        | Deletes the reading with the given **UUID**. Returns the deleted object.                                                                                                                | See **Note #2** and **JSON Schema #2**      |
| `/readings?customer={uuid}&start={date}&end={date}&kindOfMeter={kind}` | `GET`      | –            | `JSON`       | **200 (OK)**, **400 (Bad Request)**                      | Returns a list of readings matching the given parameters. **Filters by date range and meter type**. **Invalid date format (not yyyy-MM-dd)** returns **400**. Empty array if no match.  | See **JSON Schema #4**                      |

---

## Database

| **Path**   | **Method** | **Consumes** | **Produces** | **Response Codes** | **Description**                                                                             |
|------------|------------|--------------|--------------|--------------------|---------------------------------------------------------------------------------------------|
| `/setupDB` | `DELETE`   | –            | –            | **200 (OK)**       | For testing: Deletes and recreates the **"Customer" and "Reading" tables** in the database. |

---

## 📎 Notes & References

- **Note #1**: UUID is assigned by the server if not present in the submitted object.
- **Note #2**: If the object with the given UUID is not found, **404 Not Found** is returned.
- **JSON Schema #1**: Customer schema
- **JSON Schema #2**: Reading schema
- **JSON Schema #3**: List of customers
- **JSON Schema #4**: Filtered list of readings
- **JSON Schema #5**: Output from deleting a customer (with readings and `customer: null`)
