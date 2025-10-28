# Property Management Application – Installation & Startup Guide

This guide explains all the necessary steps to set up and run the Property Management application locally using **IntelliJ IDEA**.

---

## 1 Prerequisites

Make sure the following tools are installed on your system:

- **Java Development Kit (JDK)**
  - Download and run the installer from [Oracle](https://www.oracle.com/de/java/technologies/downloads/#jdk21-windows) or another trusted source.
- **Docker**
  - Install Docker Desktop from [https://www.docker.com/products/docker-desktop](https://www.docker.com/products/docker-desktop).
- **Node.js**
  - Download and install from [https://nodejs.org](https://nodejs.org) (includes npm for package management).

---

## 2 Clone the Project

1. Open **IntelliJ IDEA**.
2. Go to **File → New → Project from Version Control → Git**.
3. Paste the repository URL and clone the project.
4. Wait for IntelliJ to download and install all required project dependencies.

> 💡 If IntelliJ prompts you to install Docker integration at the bottom-right corner, click it and follow the instructions.

---

## 3 Start Backend Services

Open a terminal in the project root:

```bash
cd .\infrastructure
docker compose up
```

Keep this terminal open — closing it will stop the database container.

You can access the database via your browser at: http://localhost:8081/

---

## 4 Install Apache Maven

1. Download Maven from [https://maven.apache.org/download.cgi](https://maven.apache.org/download.cgi).  
2. Extract the folder to a location of your choice.  
3. Add the `bin` folder to your system’s `PATH` environment variable:  
   - **Windows:**  
     - Open: `Control Panel → System → Advanced System Settings → Environment Variables`  
     - Edit the `Path` variable and add the path to Maven’s `bin` folder.  
4. Verify the installation in a new terminal:

```bash
mvn -version
```

---

## 5 Run Tests

Open a **new terminal** in the project root and execute the following command:

```bash
mvn clean install site
```

---

## 6 Start Backend Server

Open a **new terminal** in the project root and run:

```bash
mvn exec:java@run-server
```

The backend API will be available at: http://localhost:8080/test/resources/

---

## 7 Start Frontend Development Server

Open another **new terminal** and navigate to the frontend directory:

```bash
cd .\frontend
npm install
npm run dev
```

The frontend will be available at: http://localhost:5173

## 8 Sequence diagramm for create Customer

![Sequenzdiagramm Creating Customer](./images/SequenzCreateCustomer.drawio.png)
