import os
import subprocess
import sys

def generate_pdf():
    docs_dir = os.path.abspath("docs")
    os.makedirs(docs_dir, exist_ok=True)
    html_file = os.path.join(docs_dir, "LogiFlow_System_Architecture_and_Engineering_Guide.html")
    pdf_file = os.path.join(docs_dir, "LogiFlow_System_Architecture_and_Engineering_Guide.pdf")

    print("[1/3] Building HTML documentation...")
    
    html_content = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>LogiFlow Smart Logistics - System Architecture & Engineering Guide</title>
<style>
  @page {
    size: A4;
    margin: 18mm 16mm 18mm 16mm;
    @bottom-right {
      content: "Page " counter(page) " of " counter(pages);
      font-size: 8pt;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      color: #64748b;
    }
  }

  * {
    box-sizing: border-box;
    -webkit-print-color-adjust: exact !important;
    print-color-adjust: exact !important;
  }

  body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
    color: #1e293b;
    background-color: #ffffff;
    line-height: 1.55;
    font-size: 9.5pt;
    margin: 0;
    padding: 0;
  }

  /* Cover Page */
  .cover-page {
    height: 100vh;
    min-height: 260mm;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    padding: 40px 30px;
    background: linear-gradient(135deg, #0f172a 0%, #1e1b4b 60%, #31104b 100%);
    color: #ffffff;
    border-radius: 8px;
    page-break-after: always;
  }

  .cover-header {
    border-bottom: 2px solid rgba(255, 255, 255, 0.15);
    padding-bottom: 20px;
  }

  .cover-brand {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .cover-logo-icon {
    width: 44px;
    height: 44px;
    background: linear-gradient(135deg, #6366f1, #3b82f6);
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    font-weight: 800;
    color: #ffffff;
    box-shadow: 0 4px 14px rgba(99, 102, 241, 0.4);
  }

  .cover-brand-text {
    font-size: 22pt;
    font-weight: 800;
    letter-spacing: -0.5px;
    background: linear-gradient(90deg, #ffffff, #93c5fd);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
  }

  .cover-badge {
    display: inline-block;
    padding: 4px 12px;
    border-radius: 20px;
    background: rgba(99, 102, 241, 0.25);
    border: 1px solid rgba(165, 180, 252, 0.4);
    color: #c7d2fe;
    font-size: 8.5pt;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.8px;
    margin-top: 15px;
  }

  .cover-body {
    margin: 60px 0;
  }

  .cover-title {
    font-size: 32pt;
    font-weight: 800;
    line-height: 1.15;
    letter-spacing: -1px;
    margin: 0 0 16px 0;
    color: #ffffff;
  }

  .cover-subtitle {
    font-size: 13pt;
    line-height: 1.5;
    color: #cbd5e1;
    font-weight: 400;
    max-width: 90%;
    margin-bottom: 30px;
  }

  .cover-meta-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 15px;
    background: rgba(255, 255, 255, 0.05);
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    padding: 20px;
    max-width: 95%;
  }

  .meta-item-label {
    font-size: 7.5pt;
    text-transform: uppercase;
    color: #94a3b8;
    letter-spacing: 0.6px;
    font-weight: 600;
  }

  .meta-item-val {
    font-size: 9.5pt;
    color: #f1f5f9;
    font-weight: 600;
    margin-top: 2px;
  }

  .cover-footer {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    border-top: 1px solid rgba(255, 255, 255, 0.15);
    padding-top: 16px;
    font-size: 8pt;
    color: #94a3b8;
  }

  /* Headings & Structure */
  h1, h2, h3, h4 {
    color: #0f172a;
    font-weight: 700;
    letter-spacing: -0.3px;
  }

  h1 {
    font-size: 18pt;
    border-bottom: 2px solid #e2e8f0;
    padding-bottom: 8px;
    margin-top: 30px;
    margin-bottom: 14px;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .h1-num {
    background: #4f46e5;
    color: #ffffff;
    font-size: 10pt;
    padding: 2px 8px;
    border-radius: 4px;
    font-weight: 800;
  }

  h2 {
    font-size: 13pt;
    margin-top: 22px;
    margin-bottom: 8px;
    color: #1e1b4b;
    border-left: 4px solid #6366f1;
    padding-left: 10px;
  }

  h3 {
    font-size: 10.5pt;
    margin-top: 16px;
    margin-bottom: 6px;
    color: #334155;
  }

  p {
    margin-top: 0;
    margin-bottom: 10px;
    text-align: justify;
  }

  ul, ol {
    margin-top: 0;
    margin-bottom: 12px;
    padding-left: 20px;
  }

  li {
    margin-bottom: 4px;
  }

  /* Tables */
  table {
    width: 100%;
    border-collapse: collapse;
    margin: 14px 0 20px 0;
    font-size: 8.5pt;
  }

  th {
    background-color: #0f172a;
    color: #ffffff;
    text-align: left;
    padding: 8px 10px;
    font-weight: 600;
    letter-spacing: 0.3px;
    border: 1px solid #1e293b;
  }

  td {
    padding: 7px 10px;
    border: 1px solid #e2e8f0;
    vertical-align: top;
  }

  tr:nth-child(even) {
    background-color: #f8fafc;
  }

  /* Badges & Tags */
  .badge {
    display: inline-block;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 7.5pt;
    font-weight: 700;
    text-transform: uppercase;
    font-family: 'Consolas', monospace;
  }

  .badge-blue { background: #dbeafe; color: #1e40af; border: 1px solid #bfdbfe; }
  .badge-green { background: #dcfce7; color: #166534; border: 1px solid #bbf7d0; }
  .badge-purple { background: #f3e8ff; color: #6b21a8; border: 1px solid #e9d5ff; }
  .badge-amber { background: #fef3c7; color: #92400e; border: 1px solid #fde68a; }
  .badge-red { background: #fee2e2; color: #991b1b; border: 1px solid #fecaca; }
  .badge-dark { background: #1e293b; color: #f8fafc; }

  /* Callout Boxes */
  .callout {
    border-left: 4px solid #3b82f6;
    background-color: #eff6ff;
    padding: 12px 16px;
    border-radius: 0 8px 8px 0;
    margin: 16px 0;
    font-size: 9pt;
  }

  .callout-title {
    font-weight: 700;
    color: #1e40af;
    margin-bottom: 4px;
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .callout-amber {
    border-left-color: #f59e0b;
    background-color: #fffbeb;
  }
  .callout-amber .callout-title { color: #b45309; }

  .callout-green {
    border-left-color: #10b981;
    background-color: #ecfdf5;
  }
  .callout-green .callout-title { color: #065f46; }

  .callout-purple {
    border-left-color: #8b5cf6;
    background-color: #f5f3ff;
  }
  .callout-purple .callout-title { color: #5b21b6; }

  /* Code & Syntax */
  code {
    font-family: 'Consolas', 'Fira Code', 'Courier New', monospace;
    font-size: 8pt;
    background: #f1f5f9;
    color: #0f172a;
    padding: 1px 4px;
    border-radius: 3px;
    border: 1px solid #e2e8f0;
  }

  pre {
    background: #0f172a;
    color: #f8fafc;
    padding: 12px 14px;
    border-radius: 6px;
    font-family: 'Consolas', monospace;
    font-size: 8pt;
    line-height: 1.45;
    overflow-x: auto;
    margin: 12px 0;
  }

  pre code {
    background: transparent;
    color: #f8fafc;
    padding: 0;
    border: none;
  }

  /* Page Break Utilities */
  .page-break {
    page-break-after: always;
  }

  .avoid-break {
    page-break-inside: avoid;
    break-inside: avoid;
  }

  /* Diagrams */
  .diagram-container {
    background: #f8fafc;
    border: 1px solid #cbd5e1;
    border-radius: 8px;
    padding: 16px;
    margin: 16px 0;
    text-align: center;
  }

  .diagram-title {
    font-size: 8.5pt;
    font-weight: 700;
    color: #475569;
    text-transform: uppercase;
    letter-spacing: 0.5px;
    margin-bottom: 12px;
  }

  .viva-box {
    background: #ffffff;
    border: 1px solid #e2e8f0;
    border-left: 4px solid #6366f1;
    border-radius: 6px;
    padding: 12px 14px;
    margin-bottom: 14px;
    box-shadow: 0 1px 3px rgba(0,0,0,0.05);
  }

  .viva-q {
    font-weight: 700;
    color: #1e1b4b;
    font-size: 9.5pt;
    margin-bottom: 4px;
  }

  .viva-intent {
    font-size: 8pt;
    color: #64748b;
    font-style: italic;
    margin-bottom: 6px;
  }

  .viva-ans {
    font-size: 9pt;
    color: #334155;
    margin: 0;
  }
</style>
</head>
<body>

<!-- COVER PAGE -->
<div class="cover-page">
  <div class="cover-header">
    <div class="cover-brand">
      <div class="cover-logo-icon">&#x2699;</div>
      <div class="cover-brand-text">LogiFlow Engineering Blueprint</div>
    </div>
    <div class="cover-badge">Enterprise Distributed Architecture & Viva Guide</div>
  </div>

  <div class="cover-body">
    <h1 class="cover-title">LogiFlow Smart Logistics Platform</h1>
    <div class="cover-subtitle">
      A Comprehensive Technical Manual & University Viva Guide covering End-to-End Microservices Choreography, Spring Boot 3, Reactive Edge Gateway, Keycloak IAM, AMQP RabbitMQ Event Choreography, Database-per-Service Isolation, and React/Vite Telemetry.
    </div>

    <div class="cover-meta-grid">
      <div>
        <div class="meta-item-label">System Architecture</div>
        <div class="meta-item-val">Event-Driven Microservices (Saga Choreography)</div>
      </div>
      <div>
        <div class="meta-item-label">Backend Platform</div>
        <div class="meta-item-val">Java 17 LTS / Spring Boot 3.2.5 / Spring Cloud 2023</div>
      </div>
      <div>
        <div class="meta-item-label">Identity & Access Management</div>
        <div class="meta-item-val">Keycloak 24 (OIDC / OAuth2 with PKCE & RS256 JWKS)</div>
      </div>
      <div>
        <div class="meta-item-label">Message Broker & Bus</div>
        <div class="meta-item-val">RabbitMQ 3.12 (AMQP 0-9-1 Topic Exchange)</div>
      </div>
      <div>
        <div class="meta-item-label">Data Persistence</div>
        <div class="meta-item-val">MySQL 8.0 (11 Isolated Schemas, Database-per-Service)</div>
      </div>
      <div>
        <div class="meta-item-label">Frontend SPA & Telemetry</div>
        <div class="meta-item-val">React 18 / TypeScript 5 / Vite / TanStack Query 5</div>
      </div>
      <div>
        <div class="meta-item-label">Target Audience</div>
        <div class="meta-item-val">University Project Group, Lecturers, Viva Examiners</div>
      </div>
      <div>
        <div class="meta-item-label">Document Version</div>
        <div class="meta-item-val">v2.4.0 (Production Verified Build)</div>
      </div>
    </div>
  </div>

  <div class="cover-footer">
    <div>LogiFlow Smart Logistics Monorepo - Production-Grade Architecture</div>
    <div>Generated for University Academic Defense & Engineering Onboarding</div>
  </div>
</div>

<!-- SECTION 1: EXECUTIVE ARCHITECTURE OVERVIEW -->
<h1><span class="h1-num">01</span> Executive Architecture Overview</h1>

<p>
  <strong>LogiFlow Smart Logistics</strong> is an enterprise-grade, distributed supply-chain orchestration platform designed according to modern cloud-native architectural patterns. The platform replaces traditional monolithic ERP architectures with an <strong>Event-Driven Microservices Architecture</strong> where each functional domain operates as an autonomous, independently deployable and scalable unit.
</p>

<p>
  The architecture addresses key real-world logistics challenges: high-throughput asynchronous order processing, strict multi-warehouse stock reservation guarantees, distributed transaction consistency across autonomous services, live vehicle GPS tracking telemetry, and centralized federated security.
</p>

<div class="diagram-container avoid-break">
  <div class="diagram-title">System Architecture Topology & Communication Flow</div>
  <svg viewBox="0 0 760 380" width="100%" height="240" xmlns="http://www.w3.org/2000/svg">
    <!-- Background styling -->
    <rect width="760" height="380" fill="#f8fafc" rx="8"/>
    
    <!-- User / Client Tier -->
    <rect x="20" y="40" width="130" height="290" rx="6" fill="#1e293b" />
    <text x="85" y="65" fill="#f8fafc" font-size="11" font-weight="bold" text-anchor="middle">CLIENT TIER</text>
    <rect x="35" y="85" width="100" height="50" rx="4" fill="#3b82f6"/>
    <text x="85" y="105" fill="#ffffff" font-size="9" font-weight="bold" text-anchor="middle">React 18 SPA</text>
    <text x="85" y="120" fill="#dbeafe" font-size="7.5" text-anchor="middle">Port: 5178 (Vite)</text>
    
    <rect x="35" y="150" width="100" height="50" rx="4" fill="#6366f1"/>
    <text x="85" y="170" fill="#ffffff" font-size="9" font-weight="bold" text-anchor="middle">Keycloak JS</text>
    <text x="85" y="185" fill="#e0e7ff" font-size="7.5" text-anchor="middle">PKCE Flow</text>

    <rect x="35" y="215" width="100" height="50" rx="4" fill="#059669"/>
    <text x="85" y="235" fill="#ffffff" font-size="9" font-weight="bold" text-anchor="middle">Live Telemetry</text>
    <text x="85" y="250" fill="#d1fae5" font-size="7.5" text-anchor="middle">Axios Interceptor</text>

    <!-- Keycloak IAM Box -->
    <rect x="200" y="25" width="140" height="65" rx="6" fill="#4c1d95"/>
    <text x="270" y="48" fill="#ffffff" font-size="10" font-weight="bold" text-anchor="middle">Keycloak IAM Server</text>
    <text x="270" y="64" fill="#ddd6fe" font-size="8" text-anchor="middle">Port: 8090 | Realm: logiflow</text>
    <text x="270" y="78" fill="#c4b5fd" font-size="7" text-anchor="middle">OIDC / OAuth2 / RS256 JWKS</text>

    <!-- API Gateway Tier -->
    <rect x="200" y="115" width="140" height="215" rx="6" fill="#0f172a"/>
    <text x="270" y="140" fill="#ffffff" font-size="11" font-weight="bold" text-anchor="middle">API GATEWAY</text>
    <text x="270" y="156" fill="#94a3b8" font-size="8" text-anchor="middle">Spring Cloud Gateway</text>
    <text x="270" y="170" fill="#38bdf8" font-size="8" font-weight="bold" text-anchor="middle">Port: 8080 (Netty)</text>

    <rect x="215" y="185" width="110" height="30" rx="4" fill="#1e293b"/>
    <text x="270" y="204" fill="#f8fafc" font-size="7.5" text-anchor="middle">JWT Verification</text>

    <rect x="215" y="225" width="110" height="30" rx="4" fill="#1e293b"/>
    <text x="270" y="244" fill="#f8fafc" font-size="7.5" text-anchor="middle">Global CORS Filter</text>

    <rect x="215" y="265" width="110" height="30" rx="4" fill="#1e293b"/>
    <text x="270" y="284" fill="#f8fafc" font-size="7.5" text-anchor="middle">Path Predicate Router</text>

    <!-- Microservices Cluster -->
    <rect x="390" y="25" width="170" height="305" rx="6" fill="#ffffff" stroke="#cbd5e1" stroke-width="2"/>
    <text x="475" y="45" fill="#0f172a" font-size="10" font-weight="bold" text-anchor="middle">MICROSERVICES (11)</text>

    <g font-size="7" font-family="Consolas">
      <rect x="400" y="55" width="70" height="22" rx="3" fill="#e0f2fe"/><text x="435" y="70" text-anchor="middle" fill="#0369a1">Customer :8081</text>
      <rect x="480" y="55" width="70" height="22" rx="3" fill="#e0f2fe"/><text x="515" y="70" text-anchor="middle" fill="#0369a1">Product :8082</text>
      <rect x="400" y="85" width="70" height="22" rx="3" fill="#e0f2fe"/><text x="435" y="100" text-anchor="middle" fill="#0369a1">Inventory :8083</text>
      <rect x="480" y="85" width="70" height="22" rx="3" fill="#fef3c7"/><text x="515" y="100" text-anchor="middle" fill="#b45309">Order :8084</text>
      <rect x="400" y="115" width="70" height="22" rx="3" fill="#fef3c7"/><text x="435" y="130" text-anchor="middle" fill="#b45309">Warehouse :8085</text>
      <rect x="480" y="115" width="70" height="22" rx="3" fill="#fef3c7"/><text x="515" y="130" text-anchor="middle" fill="#b45309">Delivery :8086</text>
      <rect x="400" y="145" width="70" height="22" rx="3" fill="#fef3c7"/><text x="435" y="160" text-anchor="middle" fill="#b45309">Tracking :8087</text>
      <rect x="480" y="145" width="70" height="22" rx="3" fill="#fef3c7"/><text x="515" y="160" text-anchor="middle" fill="#b45309">Billing :8088</text>
      <rect x="400" y="175" width="70" height="22" rx="3" fill="#fef3c7"/><text x="435" y="190" text-anchor="middle" fill="#b45309">Notify :8089</text>
      <rect x="480" y="175" width="70" height="22" rx="3" fill="#e0f2fe"/><text x="515" y="190" text-anchor="middle" fill="#0369a1">Route :8091</text>
      <rect x="440" y="205" width="70" height="22" rx="3" fill="#e0f2fe"/><text x="475" y="220" text-anchor="middle" fill="#0369a1">Fleet :8092</text>
    </g>

    <rect x="400" y="240" width="150" height="75" rx="4" fill="#f1f5f9" stroke="#94a3b8"/>
    <text x="475" y="258" font-size="8" font-weight="bold" text-anchor="middle" fill="#334155">MySQL 8.0 Engine (:3307)</text>
    <text x="475" y="272" font-size="6.5" text-anchor="middle" fill="#64748b">11 Isolated Schemas</text>
    <text x="475" y="284" font-size="6.5" text-anchor="middle" fill="#64748b">logiflow_customer, logiflow_order...</text>
    <text x="475" y="296" font-size="6.5" text-anchor="middle" fill="#64748b">Database-per-Service Pattern</text>

    <!-- RabbitMQ Message Bus -->
    <rect x="610" y="40" width="130" height="290" rx="6" fill="#c2410c"/>
    <text x="675" y="65" fill="#ffffff" font-size="11" font-weight="bold" text-anchor="middle">RABBITMQ</text>
    <text x="675" y="80" fill="#fed7aa" font-size="8" text-anchor="middle">AMQP 0-9-1 Broker</text>
    <text x="675" y="93" fill="#ffedd5" font-size="7.5" text-anchor="middle">Port: 5672 | UI: 15672</text>

    <rect x="620" y="115" width="110" height="50" rx="4" fill="#7c2d12"/>
    <text x="675" y="135" fill="#ffedd5" font-size="8" font-weight="bold" text-anchor="middle">Topic Exchange</text>
    <text x="675" y="150" fill="#fdba74" font-size="7" text-anchor="middle">"logiflow.exchange"</text>

    <rect x="620" y="180" width="110" height="135" rx="4" fill="#9a3412"/>
    <text x="675" y="200" fill="#ffffff" font-size="8" font-weight="bold" text-anchor="middle">Durable Queues</text>
    <text x="675" y="218" fill="#fed7aa" font-size="6.5" text-anchor="middle">billing.order.created</text>
    <text x="675" y="234" fill="#fed7aa" font-size="6.5" text-anchor="middle">warehouse.order.created</text>
    <text x="675" y="250" fill="#fed7aa" font-size="6.5" text-anchor="middle">delivery.dispatched</text>
    <text x="675" y="266" fill="#fed7aa" font-size="6.5" text-anchor="middle">tracking.delivery.status</text>
    <text x="675" y="282" fill="#fed7aa" font-size="6.5" text-anchor="middle">notification.*.queue</text>

    <!-- Connectors -->
    <!-- Client to Gateway -->
    <line x1="150" y1="180" x2="200" y2="180" stroke="#3b82f6" stroke-width="2" stroke-dasharray="4"/>
    <!-- Client to Keycloak -->
    <line x1="135" y1="110" x2="200" y2="60" stroke="#8b5cf6" stroke-width="2"/>
    <!-- Gateway to Services -->
    <line x1="340" y1="180" x2="390" y2="180" stroke="#0ea5e9" stroke-width="2"/>
    <!-- Services to RabbitMQ -->
    <line x1="560" y1="140" x2="610" y2="140" stroke="#ea580c" stroke-width="2"/>
  </svg>
</div>

<div class="callout callout-purple avoid-break">
  <div class="callout-title">&#x1F4A1; Core Architectural Philosophy: Smart Logistics at Scale</div>
  LogiFlow enforces strict boundaries between microservices. Services never share database tables or foreign keys. Communication is divided cleanly: <strong>Synchronous REST</strong> is used for immediate, read-heavy query aggregation and atomic precondition checks (e.g., verifying warehouse stock before persisting an order), while <strong>Asynchronous AMQP (RabbitMQ)</strong> is used for order state transitions, billing emission, warehouse pick-pack dispatching, and live tracking telemetry.
</div>

<div class="page-break"></div>

<!-- SECTION 2: TECHNOLOGY STACK & ARCHITECTURAL DECISIONS -->
<h1><span class="h1-num">02</span> Technology Stack & Architectural Decisions (ADRs)</h1>

<p>
  Every technology in the LogiFlow stack was selected based on strict enterprise software engineering criteria: reliability, concurrency model, ecosystem maturity, and compliance with distributed systems standards. Below is the comprehensive technology matrix and justification records.
</p>

<table>
  <thead>
    <tr>
      <th style="width: 22%;">Technology</th>
      <th style="width: 14%;">Version</th>
      <th style="width: 26%;">Role in LogiFlow</th>
      <th style="width: 38%;">Architectural Justification (Why chosen over alternatives)</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Java LTS</strong></td>
      <td><span class="badge badge-dark">Java 17 LTS</span></td>
      <td>Backend Core Runtime</td>
      <td>Provides high performance, strong memory encapsulation, sealed classes, pattern matching, and LTS enterprise stability without premature GC overhead.</td>
    </tr>
    <tr>
      <td><strong>Spring Boot</strong></td>
      <td><span class="badge badge-blue">3.2.5</span></td>
      <td>Microservices Framework</td>
      <td>Spring Boot 3 introduces native Jakarta EE 10 specifications, enhanced observability via Micrometer, automated connection pools, and hardened security filters.</td>
    </tr>
    <tr>
      <td><strong>Spring Cloud Gateway</strong></td>
      <td><span class="badge badge-blue">2023.0.1</span></td>
      <td>Edge Reverse Proxy & Router</td>
      <td>Built on <strong>Project Reactor and Netty (Reactive WebFlux)</strong>. Unlike legacy Spring MVC gateways (Zuul/Tomcat) which allocate 1 thread per request, Netty uses non-blocking event loops, handling tens of thousands of concurrent client connections with negligible memory overhead.</td>
    </tr>
    <tr>
      <td><strong>Keycloak</strong></td>
      <td><span class="badge badge-purple">24.0 (Quarkus)</span></td>
      <td>Identity & Access Management</td>
      <td>Enterprise-grade IAM compliant with OAuth 2.0 and OpenID Connect (OIDC). Offloads password hashing, user registration, role mapping, and token lifecycle management from application code.</td>
    </tr>
    <tr>
      <td><strong>RabbitMQ</strong></td>
      <td><span class="badge badge-amber">3.12 (Erlang)</span></td>
      <td>AMQP Message Broker</td>
      <td>Provides durable, high-throughput asynchronous message routing with AMQP 0-9-1. Decouples service execution, implements event fan-out, and guarantees zero message loss through transactional broker acknowledgments.</td>
    </tr>
    <tr>
      <td><strong>MySQL</strong></td>
      <td><span class="badge badge-blue">8.0.x</span></td>
      <td>Relational Persistence</td>
      <td>ACID-compliant storage engine (InnoDB) with row-level locking, foreign key constraints within service domains, and automated indexing for high-speed retrieval.</td>
    </tr>
    <tr>
      <td><strong>React</strong></td>
      <td><span class="badge badge-green">18.3.1</span></td>
      <td>Frontend User Interface</td>
      <td>Leverages Concurrent React, Virtual DOM reconciliation, declarative component architecture, and fine-grained state management.</td>
    </tr>
    <tr>
      <td><strong>Vite</strong></td>
      <td><span class="badge badge-purple">5.4.11</span></td>
      <td>Frontend Bundler & Dev Server</td>
      <td>Replaces legacy Webpack. Uses native browser ES modules (ESM) and esbuild to deliver instantaneous Hot Module Replacement (&lt;50ms) and highly-optimized Rollup production chunks.</td>
    </tr>
    <tr>
      <td><strong>TanStack Query</strong></td>
      <td><span class="badge badge-red">v5.62.7</span></td>
      <td>Server State Management</td>
      <td>Eliminates complex Redux boilerplate. Provides automatic background cache invalidation, request deduplication, loading/error state handling, and polling.</td>
    </tr>
    <tr>
      <td><strong>Tailwind CSS</strong></td>
      <td><span class="badge badge-blue">v3.4.16</span></td>
      <td>Styling & Design System</td>
      <td>Utility-first CSS framework that compiles only the classes used. Guarantees consistent enterprise UI spacing, typography, and dark mode tokens with zero CSS bloat.</td>
    </tr>
  </tbody>
</table>

<div class="callout callout-green avoid-break">
  <div class="callout-title">&#x2696; Architectural Decision Record (ADR): WebFlux Gateway vs Spring MVC</div>
  <strong>Context:</strong> Should the Edge Gateway be built using traditional Spring MVC (Tomcat) or Spring Cloud Gateway (Netty / WebFlux)?<br>
  <strong>Decision:</strong> Spring Cloud Gateway was selected. Under the traditional Spring MVC thread-per-request model, 500 concurrent slow clients would saturate the 200-thread Tomcat pool, causing thread starvation and latency cascading across all microservices. Netty's reactive event loop model processes incoming I/O asynchronously, allowing a single 8-core CPU to proxy 20,000+ simultaneous requests without blocking.
</div>

<div class="page-break"></div>

<!-- SECTION 3: COMPLETE MICROSERVICES FLEET INVENTORY -->
<h1><span class="h1-num">03</span> Complete Microservices Fleet Inventory</h1>

<p>
  The LogiFlow backend comprises <strong>12 dedicated services</strong> (1 API Gateway + 11 Domain Services), each running on a designated port and bound to its own dedicated MySQL schema or reactive routing engine.
</p>

<table>
  <thead>
    <tr>
      <th style="width: 18%;">Service Name</th>
      <th style="width: 8%;">Port</th>
      <th style="width: 18%;">Database Schema</th>
      <th style="width: 10%;">AMQP Role</th>
      <th style="width: 46%;">Core Domain Responsibilities & Key Endpoints</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>api-gateway</strong></td>
      <td><code>:8080</code></td>
      <td><em>None (Stateless)</em></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Single entry point for all frontend traffic. Enforces JWT token validation against Keycloak, executes CORS preflight handling, rewrites paths, and proxies requests to downstream microservices.</td>
    </tr>
    <tr>
      <td><strong>customer-service</strong></td>
      <td><code>:8081</code></td>
      <td><code>logiflow_customer</code></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Manages customer profiles, corporate accounts, shipping addresses, credit limits, and contact metadata.<br><code>GET /api/customers</code>, <code>POST /api/customers</code></td>
    </tr>
    <tr>
      <td><strong>product-service</strong></td>
      <td><code>:8082</code></td>
      <td><code>logiflow_product</code></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Maintains product master catalog, SKU codes, product dimensions, weight, pricing, and category classifications.<br><code>GET /api/products</code>, <code>POST /api/products</code></td>
    </tr>
    <tr>
      <td><strong>inventory-service</strong></td>
      <td><code>:8083</code></td>
      <td><code>logiflow_inventory</code></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Tracks physical stock levels across warehouses. Performs synchronous stock availability verification and atomic reservations.<br><code>GET /api/inventory/check</code>, <code>POST /api/inventory/reserve</code></td>
    </tr>
    <tr>
      <td><strong>order-service</strong></td>
      <td><code>:8084</code></td>
      <td><code>logiflow_order</code></td>
      <td><span class="badge badge-amber">Producer</span></td>
      <td>Orchestrates order placement, calculates totals, triggers pre-order inventory verification, reserves stock, and emits <code>order.created</code> and <code>order.cancelled</code> events.<br><code>GET /api/orders</code>, <code>POST /api/orders</code></td>
    </tr>
    <tr>
      <td><strong>warehouse-service</strong></td>
      <td><code>:8085</code></td>
      <td><code>logiflow_warehouse</code></td>
      <td><span class="badge badge-purple">Cons & Prod</span></td>
      <td>Manages warehouse locations, storage zones, dock doors, pick/pack tasks. Consumes <code>order.created</code> to create picking lists, and emits <code>order.dispatched</code> on fulfillment.<br><code>GET /api/warehouses</code></td>
    </tr>
    <tr>
      <td><strong>delivery-service</strong></td>
      <td><code>:8086</code></td>
      <td><code>logiflow_delivery</code></td>
      <td><span class="badge badge-purple">Cons & Prod</span></td>
      <td>Assigns drivers and vehicles to orders. Consumes <code>order.dispatched</code>, updates delivery milestones, and emits <code>delivery.status.updated</code>.<br><code>GET /api/deliveries</code>, <code>GET /api/drivers</code></td>
    </tr>
    <tr>
      <td><strong>tracking-service</strong></td>
      <td><code>:8087</code></td>
      <td><code>logiflow_tracking</code></td>
      <td><span class="badge badge-blue">Consumer</span></td>
      <td>Maintains real-time GPS coordinates, vehicle telemetry, speed, route checkpoints, and delivery ETA calculations.<br><code>GET /api/tracking/{trackingNumber}</code></td>
    </tr>
    <tr>
      <td><strong>billing-service</strong></td>
      <td><code>:8088</code></td>
      <td><code>logiflow_billing</code></td>
      <td><span class="badge badge-purple">Cons & Prod</span></td>
      <td>Generates customer invoices, handles tax calculations, payment status updates, and emits <code>payment.completed</code> events.<br><code>GET /api/billing/invoices</code></td>
    </tr>
    <tr>
      <td><strong>notification-service</strong></td>
      <td><code>:8089</code></td>
      <td><code>logiflow_notification</code></td>
      <td><span class="badge badge-blue">Consumer</span></td>
      <td>Central communication hub. Consumes all domain events (order, delivery, billing) and dispatches customer notifications (Email, SMS, Web Push).<br><code>GET /api/notifications</code></td>
    </tr>
    <tr>
      <td><strong>route-service</strong></td>
      <td><code>:8091</code></td>
      <td><code>logiflow_route</code></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Calculates optimal multi-stop transit routes, distance estimations, toll avoidance, and estimated travel times.<br><code>GET /api/routes</code></td>
    </tr>
    <tr>
      <td><strong>fleet-service</strong></td>
      <td><code>:8092</code></td>
      <td><code>logiflow_fleet</code></td>
      <td><span class="badge badge-dark">None</span></td>
      <td>Manages logistics vehicles (vans, heavy freight trucks), fuel consumption, maintenance schedules, and license compliance.<br><code>GET /api/fleet/vehicles</code></td>
    </tr>
  </tbody>
</table>

<div class="callout callout-amber avoid-break">
  <div class="callout-title">&#x26A0; Critical Engineering Safeguard: Zero Cross-Service Database Access</div>
  No service in LogiFlow is permitted to connect to another service's database schema. If <code>order-service</code> needs to verify customer credit, it calls <code>customer-service</code> via REST. If it needs to verify inventory, it calls <code>inventory-service</code>. This guarantees that internal schema modifications (e.g. altering column types or renaming tables) never break downstream applications.
</div>

<div class="page-break"></div>

<!-- SECTION 4: DEPENDENCY & PACKAGE ENCYCLOPEDIA -->
<h1><span class="h1-num">04</span> Package & Dependency Catalog: Why Each is Used</h1>

<p>
  A frequent question in university viva evaluations is: <em>"Why is this specific dependency in your pom.xml or package.json, and what breaks if you remove it?"</em> Below is an exhaustive breakdown of every critical library used across the platform.
</p>

<h2>Backend Maven Dependencies (pom.xml)</h2>

<table>
  <thead>
    <tr>
      <th style="width: 28%;">Artifact ID / Group ID</th>
      <th style="width: 18%;">Category</th>
      <th style="width: 54%;">Engineering Purpose & Technical Justification</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>spring-boot-starter-web</code></td>
      <td><span class="badge badge-blue">Web Engine</span></td>
      <td>Provides Spring MVC REST framework and embedded Apache Tomcat. Used in all domain services to expose REST endpoints, serialize/deserialize JSON payloads via Jackson, and handle HTTP status codes.</td>
    </tr>
    <tr>
      <td><code>spring-cloud-starter-gateway</code></td>
      <td><span class="badge badge-purple">Reactive Gateway</span></td>
      <td>Provides non-blocking HTTP routing, route predicate matching, request rewriting, and global CORS filtering on top of Project Reactor and Netty. Used exclusively in <code>api-gateway</code>.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-security</code></td>
      <td><span class="badge badge-amber">Security Core</span></td>
      <td>Provides servlet filter chain security infrastructure, CSRF protection, and method-level access control (`@PreAuthorize`). Secures endpoints against unauthenticated access.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-oauth2-resource-server</code></td>
      <td><span class="badge badge-purple">OIDC / JWT</span></td>
      <td>Configures Spring Security to act as an OAuth2 Resource Server. Parses Bearer JWTs in the <code>Authorization</code> header, verifies the RS256 signature using Keycloak's public keys via JWKS, and extracts user identity and realm roles into <code>Authentication</code> principal.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-data-jpa</code></td>
      <td><span class="badge badge-green">ORM & Data</span></td>
      <td>Implements Java Persistence API (Jakarta JPA) with Hibernate as provider. Automates SQL query generation, manages entity lifecycle (Create, Read, Update, Delete), transaction boundaries (`@Transactional`), and pagination.</td>
    </tr>
    <tr>
      <td><code>mysql-connector-j</code></td>
      <td><span class="badge badge-blue">JDBC Driver</span></td>
      <td>The official MySQL Type 4 JDBC driver. Enables low-level TCP/IP socket communication between Hibernate connection pools (HikariCP) and the MySQL 8.0 database engine.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-amqp</code></td>
      <td><span class="badge badge-amber">Messaging</span></td>
      <td>Spring AMQP integration with RabbitMQ. Provides <code>RabbitTemplate</code> for publishing events and <code>@RabbitListener</code> annotations for asynchronously consuming messages from durable queues. Configured with <code>Jackson2JsonMessageConverter</code> for automated POJO JSON serialization.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-validation</code></td>
      <td><span class="badge badge-red">Payload Validation</span></td>
      <td>Integrates Jakarta Bean Validation (Hibernate Validator). Evaluates annotations such as <code>@NotNull</code>, <code>@NotBlank</code>, <code>@Positive</code>, <code>@Min</code> on incoming DTOs, returning HTTP 400 Bad Request if client input violates business constraints.</td>
    </tr>
    <tr>
      <td><code>org.projectlombok:lombok</code></td>
      <td><span class="badge badge-dark">Developer Tool</span></td>
      <td>Compile-time bytecode generator. Automatically injects getters, setters, constructors, builders (<code>@Builder</code>), and loggers (<code>@Slf4j</code>) directly into <code>.class</code> files, keeping Java domain entities clean and readable.</td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-test</code></td>
      <td><span class="badge badge-green">Testing Harness</span></td>
      <td>Brings JUnit 5 Jupiter, Mockito for mock objects, AssertJ for fluent assertions, and Spring MockMvc for comprehensive HTTP controller integration testing.</td>
    </tr>
  </tbody>
</table>

<h2>Frontend NPM Dependencies (package.json)</h2>

<table>
  <thead>
    <tr>
      <th style="width: 25%;">Package Name</th>
      <th style="width: 14%;">Version</th>
      <th style="width: 61%;">Engineering Purpose & Technical Justification</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>keycloak-js</code></td>
      <td><code>^26.0.7</code></td>
      <td>Official Keycloak client library. Implements OpenID Connect (OIDC) authorization code flow with PKCE (Proof Key for Code Exchange). Manages silent background token refresh, token expiry listeners, and login redirection.</td>
    </tr>
    <tr>
      <td><code>axios</code></td>
      <td><code>^1.7.9</code></td>
      <td>Promise-based HTTP client. Configured with request interceptors to automatically attach <code>Authorization: Bearer &lt;token&gt;</code> to every outbound call, and response interceptors to push latency metrics to the Live Telemetry Stream.</td>
    </tr>
    <tr>
      <td><code>@tanstack/react-query</code></td>
      <td><code>^5.62.7</code></td>
      <td>Asynchronous server-state manager. Automates caching, background re-fetching, optimistic UI updates, and query invalidation upon mutations (e.g., refetching order list when an order is created).</td>
    </tr>
    <tr>
      <td><code>react-router-dom</code></td>
      <td><code>^6.28.0</code></td>
      <td>Client-side single-page routing engine. Enables instant view transitions without browser reload, dynamic route parameters (e.g. <code>/tracking/:code</code>), and Protected Route authorization guards.</td>
    </tr>
    <tr>
      <td><code>recharts</code></td>
      <td><code>^2.15.0</code></td>
      <td>SVG-based composable charting library. Used in the Executive Dashboard to visualize delivery completion trends, warehouse stock capacity, and revenue analytics.</td>
    </tr>
    <tr>
      <td><code>lucide-react</code></td>
      <td><code>^0.468.0</code></td>
      <td>Icon system containing over 1,000 tree-shakeable SVG icons. Provides consistent, crisp visual cues across status badges, buttons, and navigation menus.</td>
    </tr>
    <tr>
      <td><code>sonner</code></td>
      <td><code>^1.7.1</code></td>
      <td>Lightweight, animated toast notification component. Displays immediate, non-intrusive visual feedback on user actions (e.g., "Order #ORD-1001 Created Successfully").</td>
    </tr>
    <tr>
      <td><code>clsx</code> &amp; <code>tailwind-merge</code></td>
      <td><code>^2.1.1</code> / <code>^2.5.5</code></td>
      <td>Utility libraries that combine conditional class strings and resolve conflicting Tailwind CSS classes dynamically without style precedence bugs.</td>
    </tr>
  </tbody>
</table>

<div class="page-break"></div>

<!-- SECTION 5: INTER-SERVICE COMMUNICATION & EVENT CHOREOGRAPHY -->
<h1><span class="h1-num">05</span> Inter-Service Communication & Event Choreography</h1>

<p>
  Microservices architectures must balance two distinct communication paradigms: <strong>Synchronous RPC</strong> for immediate request-reply operations, and <strong>Asynchronous Event Messaging</strong> for decoupled state propagation. LogiFlow employs both paradigms where appropriate.
</p>

<h2>1. Synchronous vs Asynchronous Communication Decision Matrix</h2>

<table>
  <thead>
    <tr>
      <th style="width: 20%;">Criteria</th>
      <th style="width: 40%;">Synchronous REST (HTTP/JSON)</th>
      <th style="width: 40%;">Asynchronous AMQP (RabbitMQ)</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Coupling</strong></td>
      <td>Temporal Coupling: Both services must be online simultaneously.</td>
      <td>Decoupled: Publisher does not know or care who receives the message.</td>
    </tr>
    <tr>
      <td><strong>Latency</strong></td>
      <td>Immediate response (10ms - 100ms).</td>
      <td>Eventual consistency: Consumers process in background queues.</td>
    </tr>
    <tr>
      <td><strong>Failure Impact</strong></td>
      <td>Downstream service failure directly fails the caller's request.</td>
      <td>Zero caller failure: Messages remain safely queued in RabbitMQ.</td>
    </tr>
    <tr>
      <td><strong>LogiFlow Use Cases</strong></td>
      <td>
        • Pre-order stock availability checks (<code>/api/inventory/check</code>)<br>
        • Customer address retrieval during order form loading<br>
        • UI read aggregation from API Gateway
      </td>
      <td>
        • Order creation notification to Billing, Warehouse, Notification<br>
        • Warehouse dispatch triggering Delivery scheduling<br>
        • Driver transit updates updating Live Tracking
      </td>
    </tr>
  </tbody>
</table>

<h2>2. RabbitMQ Topic Exchange Architecture</h2>

<p>
  LogiFlow uses a centralized <strong>Topic Exchange</strong> named <code>logiflow.exchange</code>. Topic exchanges allow messages to be routed to different queues based on wildcards and dot-separated routing keys (e.g., <code>order.created</code>, <code>delivery.status.updated</code>).
</p>

<div class="diagram-container avoid-break">
  <div class="diagram-title">RabbitMQ AMQP Topic Routing & Fan-out Topology</div>
  <svg viewBox="0 0 720 220" width="100%" height="190" xmlns="http://www.w3.org/2000/svg">
    <rect width="720" height="220" fill="#f8fafc" rx="8"/>

    <!-- Publisher -->
    <rect x="20" y="80" width="120" height="60" rx="6" fill="#1e293b"/>
    <text x="80" y="105" fill="#ffffff" font-size="9" font-weight="bold" text-anchor="middle">Order Service</text>
    <text x="80" y="122" fill="#38bdf8" font-size="7.5" text-anchor="middle">Publisher</text>

    <!-- Arrow to Exchange -->
    <line x1="140" y1="110" x2="220" y2="110" stroke="#0ea5e9" stroke-width="2"/>
    <text x="180" y="102" fill="#0369a1" font-size="7.5" font-family="Consolas" text-anchor="middle">order.created</text>

    <!-- Topic Exchange -->
    <polygon points="220,110 270,60 320,110 270,160" fill="#c2410c"/>
    <text x="270" y="105" fill="#ffffff" font-size="8.5" font-weight="bold" text-anchor="middle">Topic Exchange</text>
    <text x="270" y="118" fill="#ffedd5" font-size="7" font-family="Consolas" text-anchor="middle">logiflow.exchange</text>

    <!-- Queues -->
    <!-- Queue 1: Billing -->
    <line x1="320" y1="110" x2="400" y2="45" stroke="#ea580c" stroke-width="1.5"/>
    <rect x="400" y="25" width="160" height="35" rx="4" fill="#fed7aa" stroke="#c2410c"/>
    <text x="480" y="42" fill="#7c2d12" font-size="7.5" font-weight="bold" font-family="Consolas" text-anchor="middle">billing.order.created.queue</text>
    <text x="480" y="53" fill="#9a3412" font-size="6.5" text-anchor="middle">Key: order.created</text>

    <!-- Queue 2: Warehouse -->
    <line x1="320" y1="110" x2="400" y2="110" stroke="#ea580c" stroke-width="1.5"/>
    <rect x="400" y="90" width="160" height="35" rx="4" fill="#fed7aa" stroke="#c2410c"/>
    <text x="480" y="107" fill="#7c2d12" font-size="7.5" font-weight="bold" font-family="Consolas" text-anchor="middle">warehouse.order.created.queue</text>
    <text x="480" y="118" fill="#9a3412" font-size="6.5" text-anchor="middle">Key: order.created</text>

    <!-- Queue 3: Notification -->
    <line x1="320" y1="110" x2="400" y2="175" stroke="#ea580c" stroke-width="1.5"/>
    <rect x="400" y="155" width="160" height="35" rx="4" fill="#fed7aa" stroke="#c2410c"/>
    <text x="480" y="172" fill="#7c2d12" font-size="7.5" font-weight="bold" font-family="Consolas" text-anchor="middle">notification.order.created.queue</text>
    <text x="480" y="183" fill="#9a3412" font-size="6.5" text-anchor="middle">Key: order.created</text>

    <!-- Consumers -->
    <line x1="560" y1="42" x2="600" y2="42" stroke="#475569" stroke-width="2"/>
    <rect x="600" y="25" width="105" height="35" rx="4" fill="#1e293b"/>
    <text x="652" y="44" fill="#ffffff" font-size="7.5" font-weight="bold" text-anchor="middle">Billing Service</text>
    <text x="652" y="54" fill="#94a3b8" font-size="6.5" text-anchor="middle">Creates Invoice</text>

    <line x1="560" y1="107" x2="600" y2="107" stroke="#475569" stroke-width="2"/>
    <rect x="600" y="90" width="105" height="35" rx="4" fill="#1e293b"/>
    <text x="652" y="109" fill="#ffffff" font-size="7.5" font-weight="bold" text-anchor="middle">Warehouse Service</text>
    <text x="652" y="119" fill="#94a3b8" font-size="6.5" text-anchor="middle">Allocates Pick Task</text>

    <line x1="560" y1="172" x2="600" y2="172" stroke="#475569" stroke-width="2"/>
    <rect x="600" y="155" width="105" height="35" rx="4" fill="#1e293b"/>
    <text x="652" y="174" fill="#ffffff" font-size="7.5" font-weight="bold" text-anchor="middle">Notification Service</text>
    <text x="652" y="184" fill="#94a3b8" font-size="6.5" text-anchor="middle">Dispatches Email</text>
  </svg>
</div>

<h2>3. Distributed Consistency via Saga Choreography</h2>
<p>
  In distributed microservices, a single business transaction (e.g. "Place and Fulfill Order") spans multiple independent databases. Traditional distributed transactions relying on <strong>Two-Phase Commit (2PC)</strong> are unsuitable because they lock database rows across services, crippling throughput and introducing single points of failure.
</p>
<p>
  LogiFlow implements the <strong>Choreography-Based Saga Pattern</strong>:
</p>
<ol>
  <li><strong>Local Transactions:</strong> Each service executes a local database transaction and emits a domain event to RabbitMQ.</li>
  <li><strong>Event-Driven Triggers:</strong> Downstream services listen to the event, execute their own local transaction, and emit the next event.</li>
  <li><strong>Compensating Transactions:</strong> If an operation fails downstream (e.g. warehouse discovers damaged goods and fails fulfillment), a compensating event (e.g. <code>order.cancelled</code>) is published. <code>order-service</code> updates the order to <code>CANCELLED</code>, <code>inventory-service</code> releases the reserved stock back to available inventory, and <code>billing-service</code> voids the invoice.</li>
</ol>

<div class="page-break"></div>

<!-- SECTION 6: SECURITY ARCHITECTURE & IDENTITY FEDERATION -->
<h1><span class="h1-num">06</span> Security Architecture & Identity Federation</h1>

<p>
  Security across LogiFlow is architected according to the <strong>Zero Trust Architecture (ZTA)</strong> principle: <em>"Never trust, always verify."</em> Every request passing into or through the system must carry an authentic, cryptographically signed JSON Web Token (JWT).
</p>

<h2>1. OAuth 2.0 / OIDC Authorization Code Flow with PKCE</h2>

<p>
  Single-Page Applications (SPAs) like React cannot securely store client secrets because their JavaScript code runs in the user's browser. LogiFlow addresses this using the <strong>Proof Key for Code Exchange (PKCE, RFC 7636)</strong> standard:
</p>

<ol>
  <li><strong>Code Verifier & Challenge:</strong> When the user opens the frontend, <code>keycloak-js</code> generates a random cryptographically secure string called the <code>code_verifier</code> and computes its SHA-256 hash, known as the <code>code_challenge</code>.</li>
  <li><strong>Authorization Request:</strong> The browser redirects to Keycloak (<code>http://localhost:8090/realms/logiflow/protocol/openid-connect/auth</code>) passing the <code>code_challenge</code> and <code>code_challenge_method=S256</code>.</li>
  <li><strong>User Authentication:</strong> Keycloak validates the user credentials against its internal database. Upon success, Keycloak issues a short-lived <code>authorization_code</code> and redirects back to the SPA.</li>
  <li><strong>Token Exchange:</strong> The SPA sends a POST request to Keycloak's token endpoint exchanging the <code>authorization_code</code> and the original <code>code_verifier</code>. Keycloak hashes the verifier and compares it with the challenge. If they match, Keycloak issues the <strong>Access Token (JWT)</strong> and <strong>Refresh Token</strong>.</li>
</ol>

<h2>2. Asymmetric JWT Validation via RS256 JWKS</h2>

<p>
  When the React SPA makes API requests, Axios attaches the token: <code>Authorization: Bearer &lt;jwt&gt;</code>.
</p>

<div class="callout callout-blue avoid-break">
  <div class="callout-title">&#x1F512; High-Performance Asymmetric Validation (Zero Keycloak Bottleneck)</div>
  A critical viva talking point: <em>"Does every microservice query Keycloak on every incoming request to check if the token is valid?"</em><br>
  <strong>Answer: No!</strong> Keycloak signs tokens using an <strong>RS256 asymmetric private key</strong>. Keycloak publishes its public keys at the JSON Web Key Set (JWKS) endpoint (<code>http://localhost:8090/realms/logiflow/protocol/openid-connect/certs</code>).<br>
  When Spring Boot microservices start up, Spring Security's <code>NimbusJwtDecoder</code> downloads the public keys and caches them locally in memory. Every subsequent request is verified locally in CPU microseconds using RSA cryptography. Zero network calls are made to Keycloak during normal traffic, delivering maximum throughput and total fault isolation.
</div>

<h2>3. Cross-Origin Resource Sharing (CORS) Negotiation in Reactive Gateway</h2>

<p>
  Because the React SPA runs on <code>http://localhost:5178</code> and the API Gateway runs on <code>http://localhost:8080</code>, modern browsers enforce the Same-Origin Policy (SOP).
</p>

<p>
  To facilitate seamless communication, the API Gateway configuration enforces:
</p>
<pre><code>spring:
  cloud:
    gateway:
      globalcors:
        add-to-simple-url-handler-mapping: true
        cors-configurations:
          '[/**]':
            allowedOriginPatterns: "*"
            allowedMethods: [GET, POST, PUT, PATCH, DELETE, OPTIONS]
            allowedHeaders: "*"
            exposedHeaders: ["Authorization", "Link", "X-Total-Count"]
            allowCredentials: true
            maxAge: 3600
      default-filters:
        - DedupeResponseHeader=Access-Control-Allow-Origin Access-Control-Allow-Credentials, RETAIN_FIRST</code></pre>

<p>
  The <code>DedupeResponseHeader</code> filter is critical: if both the API Gateway and a downstream microservice return <code>Access-Control-Allow-Origin</code>, browsers reject the response due to duplicate header values. The gateway automatically strips duplicate headers, guaranteeing pristine HTTP compliance.
</p>

<div class="page-break"></div>

<!-- SECTION 7: DATABASE ARCHITECTURE & ISOLATION PATTERN -->
<h1><span class="h1-num">07</span> Database Architecture & Data Isolation Pattern</h1>

<p>
  LogiFlow strictly enforces the <strong>Database-per-Service</strong> architectural pattern. In a centralized relational database, tight foreign-key coupling and shared tables create single points of failure, schema change bottlenecks, and resource contention.
</p>

<h2>The 11 Dedicated MySQL Schemas</h2>

<table>
  <thead>
    <tr>
      <th style="width: 25%;">Database Schema</th>
      <th style="width: 25%;">Owner Microservice</th>
      <th style="width: 50%;">Core Tables & Business Domain Scope</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>logiflow_customer</code></td>
      <td><code>customer-service</code></td>
      <td><code>customers</code>, <code>addresses</code>, <code>contacts</code>.<br>Stores enterprise customer records and credit ratings.</td>
    </tr>
    <tr>
      <td><code>logiflow_product</code></td>
      <td><code>product-service</code></td>
      <td><code>products</code>, <code>categories</code>, <code>sku_mappings</code>.<br>Product master specifications, weights, and unit pricing.</td>
    </tr>
    <tr>
      <td><code>logiflow_inventory</code></td>
      <td><code>inventory-service</code></td>
      <td><code>inventory_items</code>, <code>stock_reservations</code>.<br>Real-time physical stock counts per warehouse and reserved quantities.</td>
    </tr>
    <tr>
      <td><code>logiflow_order</code></td>
      <td><code>order-service</code></td>
      <td><code>orders</code>, <code>order_items</code>.<br>Purchase orders, item line breakdowns, customer reference, statuses.</td>
    </tr>
    <tr>
      <td><code>logiflow_warehouse</code></td>
      <td><code>warehouse-service</code></td>
      <td><code>warehouses</code>, <code>zones</code>, <code>pick_tasks</code>.<br>Physical facility layouts, pick-and-pack fulfillment progress.</td>
    </tr>
    <tr>
      <td><code>logiflow_delivery</code></td>
      <td><code>delivery-service</code></td>
      <td><code>deliveries</code>, <code>drivers</code>, <code>assignments</code>.<br>Vehicle assignments, driver logs, delivery route legs.</td>
    </tr>
    <tr>
      <td><code>logiflow_tracking</code></td>
      <td><code>tracking-service</code></td>
      <td><code>tracking_checkpoints</code>, <code>telemetry_logs</code>.<br>High-frequency GPS coordinate logs, timestamps, driver speed.</td>
    </tr>
    <tr>
      <td><code>logiflow_billing</code></td>
      <td><code>billing-service</code></td>
      <td><code>invoices</code>, <code>invoice_items</code>, <code>payments</code>.<br>Accounts receivable, billing statements, tax records.</td>
    </tr>
    <tr>
      <td><code>logiflow_notification</code></td>
      <td><code>notification-service</code></td>
      <td><code>notifications</code>, <code>templates</code>, <code>delivery_logs</code>.<br>Customer outbound message logs (Email, SMS, Push).</td>
    </tr>
    <tr>
      <td><code>logiflow_route</code></td>
      <td><code>route-service</code></td>
      <td><code>routes</code>, <code>waypoints</code>, <code>distance_matrices</code>.<br>Optimized geographical route plans and transit estimations.</td>
    </tr>
    <tr>
      <td><code>logiflow_fleet</code></td>
      <td><code>fleet-service</code></td>
      <td><code>vehicles</code>, <code>maintenance_records</code>.<br>Vehicle specifications, mileage, insurance, and service status.</td>
    </tr>
  </tbody>
</table>

<div class="callout callout-purple avoid-break">
  <div class="callout-title">&#x1F9E0; How Cross-Domain Data is Handled Without SQL Joins</div>
  <strong>Viva Question:</strong> <em>"If orders are in `logiflow_order` and customer names are in `logiflow_customer`, how do you display the customer name on an order without a SQL JOIN?"</em><br>
  <strong>Answer:</strong> LogiFlow uses <strong>Data Denormalization and Composition</strong>. When an order is created, the <code>order-service</code> fetches the customer snapshot or stores the <code>customer_id</code> and denormalized <code>customer_name</code> directly in the order record. When complex aggregated views are required, the UI or Gateway aggregates the data asynchronously via REST calls. This completely eliminates expensive cross-database distributed joins and enables infinite horizontal scaling.
</div>

<div class="page-break"></div>

<!-- SECTION 8: STEP-BY-STEP ORDER LIFECYCLE & TELEMETRY FLOW -->
<h1><span class="h1-num">08</span> End-to-End Order Lifecycle & Real-Time Telemetry Flow</h1>

<p>
  Below is the complete chronological sequence of events when a user creates an order in the LogiFlow system, detailing every HTTP call, database modification, and RabbitMQ event.
</p>

<div class="diagram-container avoid-break">
  <div class="diagram-title">Complete Order Lifecycle Execution Flow</div>
  <svg viewBox="0 0 720 280" width="100%" height="230" xmlns="http://www.w3.org/2000/svg">
    <rect width="720" height="280" fill="#f8fafc" rx="8"/>

    <!-- Step 1 -->
    <rect x="20" y="30" width="120" height="60" rx="4" fill="#3b82f6"/>
    <text x="80" y="50" fill="#ffffff" font-size="8.5" font-weight="bold" text-anchor="middle">1. UI Order Form</text>
    <text x="80" y="65" fill="#dbeafe" font-size="7" text-anchor="middle">Pre-check Stock</text>
    <text x="80" y="78" fill="#dbeafe" font-size="7" text-anchor="middle">/api/inventory/check</text>

    <line x1="140" y1="60" x2="170" y2="60" stroke="#64748b" stroke-width="2"/>

    <!-- Step 2 -->
    <rect x="170" y="30" width="120" height="60" rx="4" fill="#0f172a"/>
    <text x="230" y="50" fill="#ffffff" font-size="8.5" font-weight="bold" text-anchor="middle">2. API Gateway</text>
    <text x="230" y="65" fill="#94a3b8" font-size="7" text-anchor="middle">Verifies Keycloak JWT</text>
    <text x="230" y="78" fill="#38bdf8" font-size="7" text-anchor="middle">Routes to :8084</text>

    <line x1="290" y1="60" x2="320" y2="60" stroke="#64748b" stroke-width="2"/>

    <!-- Step 3 -->
    <rect x="320" y="30" width="120" height="60" rx="4" fill="#6366f1"/>
    <text x="380" y="50" fill="#ffffff" font-size="8.5" font-weight="bold" text-anchor="middle">3. Order Service</text>
    <text x="380" y="65" fill="#e0e7ff" font-size="7" text-anchor="middle">Atomically reserves stock</text>
    <text x="380" y="78" fill="#e0e7ff" font-size="7" text-anchor="middle">Saves Order: CONFIRMED</text>

    <line x1="440" y1="60" x2="470" y2="60" stroke="#64748b" stroke-width="2"/>

    <!-- Step 4 -->
    <rect x="470" y="30" width="130" height="60" rx="4" fill="#c2410c"/>
    <text x="535" y="50" fill="#ffffff" font-size="8.5" font-weight="bold" text-anchor="middle">4. RabbitMQ Bus</text>
    <text x="535" y="65" fill="#fed7aa" font-size="7" text-anchor="middle">Publishes order.created</text>
    <text x="535" y="78" fill="#fed7aa" font-size="7" text-anchor="middle">Fan-out to 3 Queues</text>

    <!-- Down to downstream row -->
    <path d="M 535,90 L 535,130 L 100,130 L 100,150" fill="none" stroke="#ea580c" stroke-width="2"/>

    <!-- Step 5: Billing & Warehouse -->
    <rect x="30" y="150" width="140" height="65" rx="4" fill="#1e293b"/>
    <text x="100" y="170" fill="#ffffff" font-size="8" font-weight="bold" text-anchor="middle">5. Fulfillment & Billing</text>
    <text x="100" y="185" fill="#94a3b8" font-size="6.5" text-anchor="middle">• Billing creates Invoice</text>
    <text x="100" y="197" fill="#94a3b8" font-size="6.5" text-anchor="middle">• Warehouse creates Pick List</text>
    <text x="100" y="208" fill="#94a3b8" font-size="6.5" text-anchor="middle">• Notification emails user</text>

    <line x1="170" y1="182" x2="210" y2="182" stroke="#64748b" stroke-width="2"/>

    <!-- Step 6: Dispatch -->
    <rect x="210" y="150" width="140" height="65" rx="4" fill="#4c1d95"/>
    <text x="280" y="170" fill="#ffffff" font-size="8" font-weight="bold" text-anchor="middle">6. Warehouse Dispatch</text>
    <text x="280" y="185" fill="#ddd6fe" font-size="6.5" text-anchor="middle">• Packing finished</text>
    <text x="280" y="197" fill="#ddd6fe" font-size="6.5" text-anchor="middle">• Emits order.dispatched</text>
    <text x="280" y="208" fill="#ddd6fe" font-size="6.5" text-anchor="middle">• Delivery schedules driver</text>

    <line x1="350" y1="182" x2="390" y2="182" stroke="#64748b" stroke-width="2"/>

    <!-- Step 7: Live GPS Telemetry -->
    <rect x="390" y="150" width="140" height="65" rx="4" fill="#065f46"/>
    <text x="460" y="170" fill="#ffffff" font-size="8" font-weight="bold" text-anchor="middle">7. Live GPS Telemetry</text>
    <text x="460" y="185" fill="#a7f3d0" font-size="6.5" text-anchor="middle">• Driver updates coordinates</text>
    <text x="460" y="197" fill="#a7f3d0" font-size="6.5" text-anchor="middle">• Tracking logs checkpoints</text>
    <text x="460" y="208" fill="#a7f3d0" font-size="6.5" text-anchor="middle">• Realtime Map rendering</text>

    <line x1="530" y1="182" x2="570" y2="182" stroke="#64748b" stroke-width="2"/>

    <!-- Step 8: Completion -->
    <rect x="570" y="150" width="125" height="65" rx="4" fill="#047857"/>
    <text x="632" y="170" fill="#ffffff" font-size="8" font-weight="bold" text-anchor="middle">8. Final Delivery</text>
    <text x="632" y="185" fill="#d1fae5" font-size="6.5" text-anchor="middle">• Status: DELIVERED</text>
    <text x="632" y="197" fill="#d1fae5" font-size="6.5" text-anchor="middle">• Payment verified</text>
    <text x="632" y="208" fill="#d1fae5" font-size="6.5" text-anchor="middle">• Receipt emailed to user</text>

    <!-- Bottom Telemetry Banner -->
    <rect x="20" y="235" width="675" height="30" rx="4" fill="#0f172a"/>
    <text x="357" y="254" fill="#38bdf8" font-size="8" font-weight="bold" text-anchor="middle">
      REAL-TIME TELEMETRY ENGINE: Axios Interceptor pushes latency, payload, and microservice route to Live Flow UI
    </text>
  </svg>
</div>

<h2>Chronological Step Details</h2>
<ol>
  <li><strong>User Initiates Order:</strong> The user selects a customer, product, and desired quantity on the React frontend. Before submitting, the frontend makes a real-time call to <code>http://localhost:8080/api/inventory/check?productId=1&amp;quantity=5</code>. If the available stock is less than 5, the "Submit" button is locked with a warning badge.</li>
  <li><strong>Edge Gateway Routing:</strong> The browser issues a <code>POST /api/orders</code> request carrying the Keycloak Bearer JWT. The API Gateway validates the RS256 signature using cached JWKS keys, confirms token expiration, and proxies the request to <code>order-service</code> on port <code>8084</code>.</li>
  <li><strong>Order Service Processing:</strong>
    <ul>
      <li>Validates request parameters using Jakarta Bean Validation.</li>
      <li>Performs a synchronous REST verification with <code>inventory-service</code> (<code>/api/inventory/check</code>).</li>
      <li>Persists the order record in <code>logiflow_order.orders</code> with status <code>CONFIRMED</code>.</li>
      <li>Calls <code>inventory-service</code> (<code>POST /api/inventory/reserve</code>) to atomically decrement available warehouse quantity.</li>
      <li>Emits the <code>order.created</code> event to RabbitMQ's <code>logiflow.exchange</code>.</li>
    </ul>
  </li>
  <li><strong>Asynchronous Event Fan-Out (RabbitMQ):</strong>
    <ul>
      <li><code>billing-service</code> consumes the message from <code>billing.order.created.queue</code> and generates Invoice record with payment status <code>ISSUED</code>.</li>
      <li><code>warehouse-service</code> consumes the message from <code>warehouse.order.created.queue</code>, locates the physical storage bin, and schedules a pick-and-pack fulfillment task.</li>
      <li><code>notification-service</code> consumes the message from <code>notification.order.created.queue</code> and logs an automated order confirmation message.</li>
    </ul>
  </li>
  <li><strong>Dispatch & Delivery Tracking:</strong> Once goods are packaged, warehouse staff updates the fulfillment status. <code>warehouse-service</code> publishes <code>order.dispatched</code>. <code>delivery-service</code> creates a delivery itinerary and assigns a driver. As the driver reports location updates, <code>tracking-service</code> logs timestamped GPS coordinates, rendered live on the frontend tracking page.</li>
</ol>

<div class="page-break"></div>

<!-- SECTION 9: UNIVERSITY PRESENTATION & VIVA MASTERCLASS -->
<h1><span class="h1-num">09</span> University Presentation & Viva Voce Masterclass</h1>

<p>
  This section contains the <strong>Top 10 examiner questions</strong> frequently asked in final-year university software engineering defenses, complete with the examiner's underlying intent and model answers.
</p>

<div class="viva-box avoid-break">
  <div class="viva-q">Q1: Why did you choose Microservices over a Monolith for this logistics project?</div>
  <div class="viva-intent">Examiner Intent: Testing whether you understand the architectural trade-offs of microservices vs following buzzwords.</div>
  <p class="viva-ans">
    "A logistics ERP involves fundamentally disparate scaling characteristics and organizational domains. In a monolith, high-frequency GPS tracking telemetry from delivery vehicles (thousands of writes per minute) would saturate the main database connection pool, delaying billing invoices and customer logins. By decomposing into microservices, the <code>tracking-service</code> can scale independently without affecting <code>billing-service</code>. Furthermore, each service maintains its own isolated database schema (Database-per-Service pattern), preventing cross-table locking and enabling independent schema evolution."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q2: How do you maintain data consistency across services without distributed locks (Two-Phase Commit)?</div>
  <div class="viva-intent">Examiner Intent: Assessing your understanding of the CAP theorem and distributed transaction patterns.</div>
  <p class="viva-ans">
    "We implement the <strong>Choreography-Based Saga Pattern</strong> utilizing RabbitMQ as an AMQP message bus. Rather than holding expensive two-phase commit (2PC) distributed locks across networks, each microservice executes a local database transaction and emits a domain event (e.g. <code>order.created</code>). Downstream services listen to these events and execute their local transactions asynchronously. If an operation fails downstream, compensating transactions are published (e.g., <code>order.cancelled</code>) which trigger reverse actions, such as releasing reserved inventory in <code>inventory-service</code> and voiding invoices in <code>billing-service</code>, achieving eventual consistency."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q3: Why did you use Spring Cloud Gateway with WebFlux instead of traditional Spring MVC (Tomcat)?</div>
  <div class="viva-intent">Examiner Intent: Testing your knowledge of I/O concurrency models (Blocking vs Non-blocking).</div>
  <p class="viva-ans">
    "Traditional Spring MVC operates on a <em>thread-per-request</em> model backed by Apache Tomcat. If 200 incoming requests experience a network delay, all 200 worker threads become blocked waiting for I/O, causing thread starvation and dropping new connections. Spring Cloud Gateway is built on <strong>Project Reactor and Netty (WebFlux)</strong>, which uses an event-loop non-blocking I/O model. A small, fixed thread pool handles tens of thousands of concurrent client connections asynchronously with minimal memory and CPU overhead, making it ideal for high-throughput edge reverse proxying."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q4: How does Keycloak authenticate users, and do your microservices call Keycloak on every request?</div>
  <div class="viva-intent">Examiner Intent: Testing your understanding of OAuth2, JWT asymmetric cryptography, and performance caching.</div>
  <p class="viva-ans">
    "We use OAuth 2.0 / OpenID Connect with <strong>PKCE (Proof Key for Code Exchange)</strong> to securely authenticate the SPA without embedding client secrets in the browser. When the user logs in, Keycloak issues an RS256-signed JWT. Crucially, our microservices <strong>do not call Keycloak on every request</strong>. Spring Security's <code>NimbusJwtDecoder</code> downloads Keycloak's public keys via the JWKS endpoint (<code>/protocol/openid-connect/certs</code>) during startup and caches them. Each microservice verifies token signatures locally in CPU memory in microseconds, eliminating Keycloak as a runtime performance bottleneck."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q5: What happens if RabbitMQ crashes when an order is created? Is the message lost?</div>
  <div class="viva-intent">Examiner Intent: Testing your understanding of messaging durability and reliability guarantees.</div>
  <p class="viva-ans">
    "No messages are lost because our RabbitMQ configuration enforces full persistence: the Topic Exchange (<code>logiflow.exchange</code>) and all consumer queues (such as <code>billing.order.created.queue</code>) are declared with <code>durable = true</code>. Messages published via Spring's <code>RabbitTemplate</code> have delivery mode set to persistent, ensuring they are flushed to disk on the broker. If a consumer service crashes, unacknowledged messages remain queued in RabbitMQ and are immediately re-delivered once the consumer re-establishes its AMQP connection."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q6: Why did you choose Vite over Webpack, and React Query over Redux for the frontend?</div>
  <div class="viva-intent">Examiner Intent: Evaluating your modern frontend engineering choices and state management philosophy.</div>
  <p class="viva-ans">
    "Webpack performs full bundle recompilation during development, leading to sluggish reloads as the codebase expands. Vite leverages native browser ES Modules (ESM) and compiles TypeScript using Go-based <code>esbuild</code>, providing near-instantaneous Hot Module Replacement (&lt;50ms) and highly optimized Rollup production builds. For state management, Redux introduces immense boilerplate (actions, reducers, dispatchers) for managing remote server state. <strong>TanStack React Query</strong> treats server state as a distinct entity: it provides automatic background refetching, request deduplication, and declarative loading/error states in just three lines of code."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q7: How do you prevent overselling inventory when two users place orders simultaneously?</div>
  <div class="viva-intent">Examiner Intent: Testing concurrency control and race condition prevention.</div>
  <p class="viva-ans">
    "We implement a two-stage concurrency safeguard. First, when a user selects a product in the UI, an asynchronous pre-check verifies available warehouse stock. Second, and most importantly, when <code>order-service</code> processes the order, it invokes <code>inventory-service</code>'s atomic reservation endpoint (<code>/api/inventory/reserve</code>). Within <code>inventory-service</code>, the stock decrement is executed inside a database transaction using atomic SQL updates: <code>UPDATE inventory_items SET available_quantity = available_quantity - :qty WHERE product_id = :id AND available_quantity >= :qty</code>. If the update affects 0 rows, the transaction rolls back immediately and returns HTTP 400, preventing race conditions or negative inventory."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q8: How does your Live Flow Architecture & Telemetry screen work?</div>
  <div class="viva-intent">Examiner Intent: Assessing your ability to implement distributed observability and developer tooling.</div>
  <p class="viva-ans">
    "In <code>telemetry.ts</code>, we configure an Axios response interceptor that wraps every outgoing HTTP request. The interceptor calculates the exact round-trip response time, captures the HTTP status code, request URL, payload size, and maps the destination URL to the responsible microservice port and name. It pushes these events to a reactive event emitter, which the <code>FlowArchitecturePage</code> consumes to render live animated SVG packet pulses moving from the Frontend to Gateway to the targeted Microservice, complete with real-time latency badges and request logs."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q9: What is the purpose of the DedupeResponseHeader filter in the API Gateway?</div>
  <div class="viva-intent">Examiner Intent: Testing deep practical knowledge of HTTP protocol standards and CORS debugging.</div>
  <p class="viva-ans">
    "When a frontend sends a credentialed cross-origin request, the browser requires an <code>Access-Control-Allow-Origin</code> header. The API Gateway adds this header via its global CORS configuration. However, if a downstream microservice also includes CORS headers, the response arriving at the browser contains two duplicate headers (e.g. <code>Access-Control-Allow-Origin: *, *</code>). RFC standards dictate that browsers must reject duplicate CORS headers. The Gateway's <code>DedupeResponseHeader=Access-Control-Allow-Origin Access-Control-Allow-Credentials, RETAIN_FIRST</code> filter strips secondary headers, guaranteeing clean browser compliance."
  </p>
</div>

<div class="viva-box avoid-break">
  <div class="viva-q">Q10: How would you package and deploy this system for production in a cloud environment?</div>
  <div class="viva-intent">Examiner Intent: Testing production readiness, containerization, and DevOps orchestration knowledge.</div>
  <p class="viva-ans">
    "Each microservice is containerized into a multi-stage Docker container utilizing lightweight Alpine JRE base images to minimize image footprint. In production, the containers are orchestrated using <strong>Kubernetes (EKS/GKE)</strong>. The API Gateway is fronted by an AWS Application Load Balancer (ALB) with SSL termination. Each microservice runs inside a dedicated Kubernetes Deployment with Horizontal Pod Autoscaling (HPA) governed by CPU and memory metrics. MySQL is hosted on Amazon RDS Multi-AZ for automated replication, and RabbitMQ runs as an Amazon MQ cluster for high-availability message brokering."
  </p>
</div>

<div class="page-break"></div>

<!-- SECTION 10: QUICK REFERENCE SUMMARY & REPOSITORY MAP -->
<h1><span class="h1-num">10</span> Quick Reference Summary & Repository Map</h1>

<p>
  Below is the complete port map, service directory structure, and command reference to operate and verify the platform.
</p>

<h2>Infrastructure Port Map</h2>

<table>
  <thead>
    <tr>
      <th style="width: 25%;">Service / Component</th>
      <th style="width: 15%;">Host Port</th>
      <th style="width: 25%;">Protocol / UI</th>
      <th style="width: 35%;">Health / Status Endpoint</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Frontend Web App</strong></td>
      <td><code>5178</code></td>
      <td>HTTP / React Vite SPA</td>
      <td><code>http://localhost:5178</code></td>
    </tr>
    <tr>
      <td><strong>API Gateway</strong></td>
      <td><code>8080</code></td>
      <td>HTTP / Netty WebFlux</td>
      <td><code>http://localhost:8080/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Keycloak IAM</strong></td>
      <td><code>8090</code></td>
      <td>HTTP / Admin Console</td>
      <td><code>http://localhost:8090/realms/logiflow</code></td>
    </tr>
    <tr>
      <td><strong>RabbitMQ AMQP</strong></td>
      <td><code>5672</code></td>
      <td>AMQP 0-9-1 Protocol</td>
      <td>AMQP Connection Port</td>
    </tr>
    <tr>
      <td><strong>RabbitMQ Management</strong></td>
      <td><code>15672</code></td>
      <td>HTTP Web Dashboard</td>
      <td><code>http://localhost:15672</code> (guest/guest)</td>
    </tr>
    <tr>
      <td><strong>MySQL 8 Database</strong></td>
      <td><code>3307</code></td>
      <td>MySQL Protocol</td>
      <td>TCP Socket (root/root)</td>
    </tr>
    <tr>
      <td><strong>Customer Service</strong></td>
      <td><code>8081</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8081/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Product Service</strong></td>
      <td><code>8082</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8082/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Inventory Service</strong></td>
      <td><code>8083</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8083/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Order Service</strong></td>
      <td><code>8084</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8084/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Warehouse Service</strong></td>
      <td><code>8085</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8085/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Delivery Service</strong></td>
      <td><code>8086</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8086/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Tracking Service</strong></td>
      <td><code>8087</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8087/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Billing Service</strong></td>
      <td><code>8088</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8088/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Notification Service</strong></td>
      <td><code>8089</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8089/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Route Service</strong></td>
      <td><code>8091</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8091/actuator/health</code></td>
    </tr>
    <tr>
      <td><strong>Fleet Service</strong></td>
      <td><code>8092</code></td>
      <td>REST API / Tomcat</td>
      <td><code>http://localhost:8092/actuator/health</code></td>
    </tr>
  </tbody>
</table>

<div class="callout callout-green avoid-break">
  <div class="callout-title">&#x2714; Presentation Checklist for Group Members</div>
  <ul>
    <li>Ensure Docker is running with MySQL (<code>:3307</code>), RabbitMQ (<code>:5672</code>/<code>:15672</code>), and Keycloak (<code>:8090</code>).</li>
    <li>Start the API Gateway (<code>:8080</code>) and domain microservices.</li>
    <li>Start the frontend via <code>npm run dev</code> (<code>:5178</code>).</li>
    <li>During viva demo, open <code>http://localhost:5178/flow</code> to demonstrate the <strong>Live Architecture & Telemetry Stream</strong> as orders are created. Show the examiners the live millisecond latency badges and packet animations between microservices!</li>
  </ul>
</div>

<div style="margin-top: 40px; text-align: center; border-top: 1px solid #e2e8f0; padding-top: 20px; font-size: 8.5pt; color: #64748b;">
  LogiFlow Smart Logistics Monorepo &bull; Architecture and Engineering Guide &bull; End of Document
</div>

</body>
</html>
"""

    with open(html_file, "w", encoding="utf-8") as f:
        f.write(html_content)
    
    print(f"HTML generated at: {html_file}")
    
    # Check for Chrome or Edge
    chrome_candidates = [
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe"
    ]
    
    browser_exe = None
    for cand in chrome_candidates:
        if os.path.exists(cand):
            browser_exe = cand
            break
            
    if not browser_exe:
        print("ERROR: Neither Chrome nor Edge executable found!")
        sys.exit(1)
        
    print(f"[2/3] Compiling to PDF via headless browser: {browser_exe}...")
    cmd = [
        browser_exe,
        "--headless=new",
        "--disable-gpu",
        f"--print-to-pdf={pdf_file}",
        "--no-pdf-header-footer",
        html_file
    ]
    
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        print(f"Compilation error: {res.stderr}")
        sys.exit(res.returncode)
        
    if os.path.exists(pdf_file):
        file_size = os.path.getsize(pdf_file)
        print(f"[3/3] SUCCESS! PDF generated at: {pdf_file}")
        print(f"File size: {file_size / 1024:.2f} KB ({file_size} bytes)")
    else:
        print("ERROR: PDF file was not created!")
        sys.exit(1)

if __name__ == "__main__":
    generate_pdf()
