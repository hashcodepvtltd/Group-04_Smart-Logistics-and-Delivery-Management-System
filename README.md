# Group-04: Smart Logistics and Delivery Management System (LogiFlow)

[![Spring Boot 3.2.5](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud Gateway](https://img.shields.io/badge/Spring%20Cloud%20Gateway-2023.0.1-blue.svg)](https://spring.io/projects/spring-cloud-gateway)
[![React 18](https://img.shields.io/badge/React-18.3.1-61dafb.svg)](https://react.dev)
[![Keycloak](https://img.shields.io/badge/Keycloak-24.0%20(OIDC%2FPKCE)-purple.svg)](https://www.keycloak.org)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.12%20(AMQP%200--9--1)-orange.svg)](https://www.rabbitmq.com)
[![MySQL 8](https://img.shields.io/badge/MySQL-8.0-blue.svg)](https://www.mysql.com)

An enterprise-grade, distributed Event-Driven Microservices supply chain and logistics platform developed for the **Microservices Architecture Assignment**.

---

## 🏗️ System Architecture & Technology Topology

![LogiFlow Updated Enterprise Architecture Diagram](docs/updated_architecture_diagram.png)

> **High-Fidelity Formats:**  
> • Vector SVG: [docs/updated_architecture_diagram.svg](docs/updated_architecture_diagram.svg)  
> • Print-Ready Vector PDF: [docs/updated_architecture_diagram.pdf](docs/updated_architecture_diagram.pdf)  
> • Interactive Web View: [docs/updated_architecture_diagram.html](docs/updated_architecture_diagram.html)  
> • Full 21-Page Engineering & Viva Manual: [docs/LogiFlow_System_Architecture_and_Engineering_Guide.pdf](docs/LogiFlow_System_Architecture_and_Engineering_Guide.pdf)

---

## 👥 Group Member Service Allocation & Ownership Matrix

The system consists of **11 Domain Microservices + 1 Reactive Edge Gateway + Frontend Telemetry Portal**, partitioned among the **3 group members** into cohesive business domains:

| Member | Student ID | Domain Responsibility | Assigned Microservices | Dedicated Git Branches |
| :--- | :--- | :--- | :--- | :--- |
| **Member 1** | *[Student ID 1]* | **Catalog, Customer & Ingestion**<br>• Product catalog & SKU management<br>• Customer master data<br>• Multi-warehouse inventory verification<br>• Reactive Edge API Gateway routing | • `api-gateway` (`:8080`)<br>• `customer-service` (`:8081`)<br>• `product-service` (`:8082`)<br>• `inventory-service` (`:8083`) | • `features/api-gateway`<br>• `features/customer-service`<br>• `features/product-service`<br>• `features/inventory-service` |
| **Member 2** | *[Student ID 2]* | **Order, Warehouse & Billing**<br>• Order placement & atomic reservations<br>• Warehouse pick & pack fulfillment<br>• Financial invoicing & payment records<br>• RabbitMQ notification fan-out | • `order-service` (`:8084`)<br>• `warehouse-service` (`:8085`)<br>• `billing-service` (`:8088`)<br>• `notification-service` (`:8089`) | • `features/order-service`<br>• `features/warehouse-service`<br>• `features/billing-service`<br>• `features/notification-service` |
| **Member 3** | *[Student ID 3]* | **Dispatch, Tracking & Frontend Portal**<br>• Delivery scheduling & driver assignment<br>• Live GPS tracking & checkpoint telemetry<br>• Vehicle fleet management<br>• Route calculation & React 18 SPA | • `delivery-service` (`:8086`)<br>• `tracking-service` (`:8087`)<br>• `route-service` (`:8091`)<br>• `fleet-service` (`:8092`)<br>• `frontend/` (`:5178`) | • `features/delivery-service`<br>• `features/tracking-service`<br>• `features/route-service`<br>• `features/fleet-service`<br>• `features/frontend-portal` |

---

## 🔌 Infrastructure Port Map

| Component / Microservice | Port | Protocol | Database Schema | Primary Role |
| :--- | :--- | :--- | :--- | :--- |
| **Frontend Web Portal** | `5178` | HTTP (Vite/React) | *None* | Single Page Application & Live Telemetry |
| **API Gateway** | `8080` | HTTP (WebFlux/Netty) | *None* | Reverse Proxy, JWT Validation, Global CORS |
| **Keycloak IAM** | `8090` | HTTP / OIDC | `keycloak` | Identity Management, User Roles, Token Issuance |
| **RabbitMQ AMQP** | `5672` | AMQP 0-9-1 | *Broker* | Event Exchange (`logiflow.exchange`) |
| **RabbitMQ Dashboard** | `15672` | HTTP Management | *Dashboard* | Queue monitoring (guest / guest) |
| **MySQL Engine** | `3307` | TCP Socket | *11 Schemas* | Relational Data Storage (root / root) |
| **Customer Service** | `8081` | REST (Tomcat) | `logiflow_customer` | Customer profiles & accounts |
| **Product Service** | `8082` | REST (Tomcat) | `logiflow_product` | Product catalog & SKU management |
| **Inventory Service** | `8083` | REST (Tomcat) | `logiflow_inventory` | Real-time stock counts & reservation |
| **Order Service** | `8084` | REST (Tomcat) | `logiflow_order` | Order placement & saga initiation |
| **Warehouse Service** | `8085` | REST (Tomcat) | `logiflow_warehouse` | Storage zones & pick-pack fulfillment |
| **Delivery Service** | `8086` | REST (Tomcat) | `logiflow_delivery` | Driver assignments & dispatching |
| **Tracking Service** | `8087` | REST (Tomcat) | `logiflow_tracking` | GPS checkpoints & telemetry |
| **Billing Service** | `8088` | REST (Tomcat) | `logiflow_billing` | Invoicing & payment reconciliation |
| **Notification Service** | `8089` | REST (Tomcat) | `logiflow_notification` | Outbound customer notification logs |
| **Route Service** | `8091` | REST (Tomcat) | `logiflow_route` | Route calculations & distance matrices |
| **Fleet Service** | `8092` | REST (Tomcat) | `logiflow_fleet` | Vehicle fleet status & maintenance |

---

## 🚀 Quick Start Guide

### 1. Start Core Infrastructure (MySQL, RabbitMQ, Keycloak)
```bash
docker compose up -d
```
Verify containers are healthy:
* MySQL: `localhost:3307`
* RabbitMQ Management: `http://localhost:15672`
* Keycloak Realm: `http://localhost:8090/realms/logiflow`

### 2. Build & Run Services
```bash
# Build monorepo
mvn clean install -DskipTests

# Run API Gateway
java -jar services/api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar
```

### 3. Start Frontend
```bash
cd frontend
npm install
npm run dev
```
Open **`http://localhost:5178`** in your browser. Default login credentials:
* **Username:** `admin` / `driver` / `customer`
* **Password:** `admin123` / `driver123` / `customer123`

---

*Developed by Group-04 for the Microservices Architecture & Distributed Systems Academic Assessment.*
