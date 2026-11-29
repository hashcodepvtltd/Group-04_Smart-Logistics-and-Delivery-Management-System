import os
import subprocess
import sys

def build_html():
    return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>LogiFlow Smart Logistics - System Architecture & Engineering Guide</title>
<style>
  @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&display=swap');

  @page {
    size: A4;
    margin: 16mm 16mm 18mm 16mm;
    @bottom-right {
      content: "Page " counter(page) " of " counter(pages);
      font-family: 'Inter', sans-serif;
      font-size: 8pt;
      color: #64748b;
    }
    @bottom-left {
      content: "LogiFlow Microservices Architecture & Engineering Guide";
      font-family: 'Inter', sans-serif;
      font-size: 8pt;
      color: #64748b;
    }
  }

  * {
    box-sizing: border-box;
    margin: 0;
    padding: 0;
    -webkit-print-color-adjust: exact !important;
    print-color-adjust: exact !important;
  }

  body {
    font-family: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    color: #1e293b;
    background-color: #ffffff;
    font-size: 9.5pt;
    line-height: 1.55;
  }

  /* Headings */
  h1, h2, h3, h4 {
    color: #0f172a;
    font-weight: 700;
    letter-spacing: -0.02em;
    page-break-after: avoid;
    break-after: avoid;
  }

  h1 { font-size: 20pt; line-height: 1.2; margin-bottom: 8px; }
  h2 { font-size: 14pt; line-height: 1.3; margin-top: 18px; margin-bottom: 8px; border-bottom: 2px solid #e2e8f0; padding-bottom: 4px; color: #1e3a8a; }
  h3 { font-size: 11pt; line-height: 1.3; margin-top: 12px; margin-bottom: 6px; color: #0f172a; }
  h4 { font-size: 9.5pt; font-weight: 600; color: #334155; margin-top: 8px; margin-bottom: 4px; }

  p { margin-bottom: 8px; color: #334155; }

  /* Page Break Utilities */
  .page-break {
    page-break-before: always;
    break-before: page;
  }

  .avoid-break {
    page-break-inside: avoid;
    break-inside: avoid;
  }

  /* Cover Page */
  .cover-container {
    height: 98vh;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    padding: 30px 20px 20px 20px;
  }

  .cover-badge {
    display: inline-block;
    padding: 5px 12px;
    background: #eff6ff;
    border: 1px solid #bfdbfe;
    color: #1d4ed8;
    border-radius: 9999px;
    font-size: 8.5pt;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    margin-bottom: 16px;
  }

  .cover-title-group h1 {
    font-size: 30pt;
    font-weight: 800;
    color: #0f172a;
    line-height: 1.15;
    margin-bottom: 12px;
  }

  .cover-title-group .subtitle {
    font-size: 13pt;
    color: #475569;
    font-weight: 400;
    line-height: 1.5;
    max-width: 650px;
    margin-bottom: 24px;
  }

  .cover-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
    margin-top: 20px;
    margin-bottom: 24px;
  }

  .cover-card {
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    padding: 14px;
  }

  .cover-card h4 {
    color: #1e3a8a;
    font-size: 9.5pt;
    font-weight: 600;
    margin-top: 0;
    margin-bottom: 4px;
    text-transform: uppercase;
    letter-spacing: 0.04em;
  }

  .cover-card p {
    font-size: 8.5pt;
    color: #64748b;
    margin: 0;
  }

  .cover-footer {
    border-top: 1px solid #e2e8f0;
    padding-top: 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 8.5pt;
    color: #64748b;
  }

  /* Table of Contents */
  .toc-box {
    background: #f8fafc;
    border: 1px solid #cbd5e1;
    border-radius: 8px;
    padding: 16px;
    margin-bottom: 16px;
  }

  .toc-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 5px 0;
    border-bottom: 1px dashed #e2e8f0;
    font-size: 9pt;
  }

  .toc-item:last-child {
    border-bottom: none;
  }

  .toc-item-title {
    font-weight: 500;
    color: #1e293b;
  }

  .toc-item-tag {
    font-family: 'JetBrains Mono', monospace;
    font-size: 8pt;
    color: #2563eb;
    background: #dbeafe;
    padding: 2px 6px;
    border-radius: 4px;
  }

  /* Tables */
  table {
    width: 100%;
    border-collapse: collapse;
    margin: 10px 0 14px 0;
    font-size: 8.5pt;
  }

  th, td {
    padding: 6px 10px;
    text-align: left;
    vertical-align: top;
    border: 1px solid #cbd5e1;
  }

  th {
    background-color: #0f172a;
    color: #ffffff;
    font-weight: 600;
    text-transform: uppercase;
    font-size: 7.5pt;
    letter-spacing: 0.05em;
  }

  tr:nth-child(even) td {
    background-color: #f8fafc;
  }

  /* Code & Monospace */
  code, pre {
    font-family: 'JetBrains Mono', 'Fira Code', Consolas, monospace;
  }

  code {
    background-color: #f1f5f9;
    color: #0f172a;
    padding: 1px 4px;
    border-radius: 3px;
    font-size: 8pt;
    border: 1px solid #e2e8f0;
  }

  pre {
    background-color: #0f172a;
    color: #f8fafc;
    padding: 10px 12px;
    border-radius: 6px;
    font-size: 7.5pt;
    line-height: 1.45;
    overflow-x: auto;
    margin: 8px 0 12px 0;
    border: 1px solid #334155;
  }

  /* Callout Boxes */
  .callout {
    border-left: 4px solid #3b82f6;
    background-color: #eff6ff;
    padding: 10px 12px;
    border-radius: 0 6px 6px 0;
    margin: 10px 0;
    font-size: 8.5pt;
  }

  .callout-title {
    font-weight: 700;
    color: #1d4ed8;
    margin-bottom: 4px;
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .callout.warning {
    border-left-color: #f59e0b;
    background-color: #fffbeb;
  }
  .callout.warning .callout-title {
    color: #b45309;
  }

  .callout.success {
    border-left-color: #10b981;
    background-color: #ecfdf5;
  }
  .callout.success .callout-title {
    color: #047857;
  }

  .callout.viva {
    border-left-color: #8b5cf6;
    background-color: #f5f3ff;
  }
  .callout.viva .callout-title {
    color: #6d28d9;
  }

  /* Badges */
  .badge {
    display: inline-block;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 7.5pt;
    font-weight: 600;
    text-transform: uppercase;
  }
  .badge-blue { background: #dbeafe; color: #1e40af; border: 1px solid #bfdbfe; }
  .badge-green { background: #d1fae5; color: #065f46; border: 1px solid #a7f3d0; }
  .badge-purple { background: #ede9fe; color: #5b21b6; border: 1px solid #ddd6fe; }
  .badge-amber { background: #fef3c7; color: #92400e; border: 1px solid #fde68a; }
  .badge-slate { background: #f1f5f9; color: #334155; border: 1px solid #cbd5e1; }

  /* SVG Diagrams */
  .diagram-container {
    background: #f8fafc;
    border: 1px solid #cbd5e1;
    border-radius: 8px;
    padding: 12px;
    margin: 12px 0;
    text-align: center;
  }

  /* Question & Answer Boxes */
  .qa-card {
    background: #ffffff;
    border: 1px solid #e2e8f0;
    border-radius: 6px;
    padding: 10px 14px;
    margin-bottom: 10px;
    box-shadow: 0 1px 2px rgba(0,0,0,0.03);
  }

  .qa-q {
    font-weight: 700;
    color: #1e3a8a;
    font-size: 9pt;
    margin-bottom: 4px;
    display: flex;
    align-items: baseline;
    gap: 6px;
  }

  .qa-a {
    font-size: 8.5pt;
    color: #334155;
    line-height: 1.5;
  }

  .qa-source {
    display: inline-block;
    margin-top: 4px;
    font-size: 7.5pt;
    color: #0284c7;
    font-family: 'JetBrains Mono', monospace;
  }
</style>
</head>
<body>

<!-- ==================== COVER PAGE ==================== -->
<div class="cover-container">
  <div>
    <div class="cover-badge">University Engineering &amp; Viva Voce Master Reference</div>
    <div class="cover-title-group">
      <h1>LogiFlow Smart Logistics</h1>
      <div class="subtitle">
        Distributed Microservices Cloud Architecture, Event-Driven Choreography, Security Identity Federation, and Complete Technical Implementation Guide
      </div>
    </div>

    <div class="cover-grid">
      <div class="cover-card">
        <h4>System Paradigm</h4>
        <p>10 Microservices + Reactive API Gateway + Distributed Event Bus (RabbitMQ) + OAuth2/OIDC (Keycloak) + Isolated Database-per-Service Architecture.</p>
      </div>
      <div class="cover-card">
        <h4>Core Technology Foundation</h4>
        <p>Java 17 LTS, Spring Boot 3.2.5, Spring Cloud Gateway (Netty WebFlux), React 18, Vite 5, TypeScript, MySQL 8, Docker Containerization.</p>
      </div>
      <div class="cover-card">
        <h4>Inter-Service Patterns</h4>
        <p>Atomic REST RPC with Pre-Commit Inventory Reservation combined with Asynchronous Saga Event Choreography over AMQP Topic Exchanges.</p>
      </div>
      <div class="cover-card">
        <h4>Security &amp; IAM Model</h4>
        <p>Zero-Trust Stateless OAuth2.0 / OIDC with PKCE for Single Page Application and Asymmetric RS256 JWKS Cryptographic Token Verification.</p>
      </div>
    </div>

    <div class="toc-box">
      <h3 style="margin-top:0; margin-bottom: 8px; color: #1e3a8a;">Table of Contents</h3>
      <div class="toc-item">
        <span class="toc-item-title">1. Executive Summary &amp; High-Level System Architecture</span>
        <span class="toc-item-tag">Section 1</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">2. Architectural Decision Records (ADR) &amp; Technology Stack Matrix</span>
        <span class="toc-item-tag">Section 2</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">3. Complete Microservices Fleet Inventory (Ports, DBs, Endpoints, Entities)</span>
        <span class="toc-item-tag">Section 3</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">4. Dependency &amp; Package Encyclopedia (pom.xml &amp; package.json Justification)</span>
        <span class="toc-item-tag">Section 4</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">5. Inter-Service Communication: Synchronous REST vs Asynchronous AMQP Events</span>
        <span class="toc-item-tag">Section 5</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">6. Security Architecture: Keycloak, OAuth2/OIDC PKCE, JWT &amp; CORS Defense</span>
        <span class="toc-item-tag">Section 6</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">7. Database Architecture: Database-per-Service &amp; Distributed Consistency</span>
        <span class="toc-item-tag">Section 7</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">8. Step-by-Step Order Lifecycle &amp; Real-Time Architecture Telemetry Flow</span>
        <span class="toc-item-tag">Section 8</span>
      </div>
      <div class="toc-item">
        <span class="toc-item-title">9. University Presentation &amp; Viva Voce Defense Cheat Sheet (Top 10 Q&amp;A)</span>
        <span class="toc-item-tag">Section 9</span>
      </div>
    </div>
  </div>

  <div class="cover-footer">
    <div><strong>Project Monorepo:</strong> LogiFlow Smart Logistics Enterprise Edition</div>
    <div><strong>Prepared For:</strong> University Project Presentation &amp; Viva Voce</div>
    <div><strong>Target Audience:</strong> Software Engineers &amp; Academic Examiners</div>
  </div>
</div>

<!-- ==================== SECTION 1: EXECUTIVE SUMMARY ==================== -->
<div class="page-break"></div>

<h2>1. Executive Summary &amp; System Architecture</h2>

<p>
  <strong>LogiFlow Smart Logistics</strong> is an enterprise-grade distributed platform engineered to solve mission-critical supply-chain challenges: real-time order lifecycle tracking, dynamic warehouse dispatching, automated driver route optimization, atomic stock availability enforcement, automated billing generation, and real-time customer event notifications.
</p>

<div class="callout success">
  <div class="callout-title">Core Engineering Principle: Loose Coupling &amp; High Cohesion</div>
  Every business capability in LogiFlow is encapsulated inside a self-contained, independently deployable microservice adhering strictly to Eric Evans' Domain-Driven Design (DDD) bounded-context methodology. There are no shared database schemas and no cross-database foreign key constraints.
</div>

<h3>High-Level System Topology</h3>
<p>
  The architecture follows a layered microservices pattern consisting of a Single Page Application (SPA), an Edge API Gateway reverse proxy, a central Identity Provider (Keycloak), a fleet of 10 domain microservices, a RabbitMQ AMQP message broker, and 10 isolated MySQL database instances.
</p>

<!-- SVG SYSTEM TOPOLOGY DIAGRAM -->
<div class="diagram-container">
  <svg viewBox="0 0 760 340" width="100%" height="240" xmlns="http://www.w3.org/2000/svg" style="font-family: 'Inter', sans-serif;">
    <!-- Background grid box -->
    <rect x="5" y="5" width="750" height="330" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.5" />
    
    <!-- User / Browser Client -->
    <rect x="25" y="125" width="100" height="70" rx="6" fill="#3b82f6" stroke="#1d4ed8" stroke-width="1.5"/>
    <text x="75" y="152" fill="#ffffff" font-size="10" font-weight="700" text-anchor="middle">React 18 SPA</text>
    <text x="75" y="167" fill="#dbeafe" font-size="8" text-anchor="middle">Vite + Tailwind</text>
    <text x="75" y="180" fill="#dbeafe" font-size="7.5" text-anchor="middle">Port: 5178</text>

    <!-- Edge Gateway -->
    <rect x="170" y="115" width="115" height="90" rx="6" fill="#0f172a" stroke="#334155" stroke-width="1.5"/>
    <text x="227" y="142" fill="#ffffff" font-size="10" font-weight="700" text-anchor="middle">API Gateway</text>
    <text x="227" y="157" fill="#94a3b8" font-size="8" text-anchor="middle">Spring Cloud WebFlux</text>
    <text x="227" y="170" fill="#38bdf8" font-size="7.5" text-anchor="middle">Port: 8080 (Netty)</text>
    <text x="227" y="185" fill="#facc15" font-size="7" text-anchor="middle">JWT Validation + CORS</text>

    <!-- Keycloak IAM -->
    <rect x="170" y="20" width="115" height="65" rx="6" fill="#6d28d9" stroke="#4c1d95" stroke-width="1.5"/>
    <text x="227" y="44" fill="#ffffff" font-size="9.5" font-weight="700" text-anchor="middle">Keycloak 24 IAM</text>
    <text x="227" y="58" fill="#ede9fe" font-size="8" text-anchor="middle">OAuth2 / OIDC PKCE</text>
    <text x="227" y="71" fill="#ede9fe" font-size="7.5" text-anchor="middle">Port: 8090</text>

    <!-- Client -> Keycloak Auth Arrow -->
    <path d="M 75 125 L 75 52 L 170 52" fill="none" stroke="#7c3aed" stroke-width="1.5" stroke-dasharray="3,3"/>
    <text x="105" y="45" fill="#6d28d9" font-size="7" font-weight="600">1. OIDC PKCE Login</text>

    <!-- Client -> Gateway Arrow -->
    <line x1="125" y1="160" x2="170" y2="160" stroke="#2563eb" stroke-width="2"/>
    <polygon points="170,160 163,156 163,164" fill="#2563eb"/>
    <text x="147" y="152" fill="#1e40af" font-size="7" font-weight="600" text-anchor="middle">Bearer JWT</text>

    <!-- Gateway -> Keycloak JWKS Arrow -->
    <line x1="227" y1="115" x2="227" y2="85" stroke="#7c3aed" stroke-width="1.5"/>
    <polygon points="227,85 224,92 230,92" fill="#7c3aed"/>
    <text x="233" y="103" fill="#6d28d9" font-size="7" font-weight="600">JWKS Certs</text>

    <!-- Microservices Fleet Container -->
    <rect x="330" y="20" width="220" height="300" rx="6" fill="#f1f5f9" stroke="#cbd5e1" stroke-width="1.5"/>
    <text x="440" y="38" fill="#0f172a" font-size="9" font-weight="700" text-anchor="middle">Domain Microservices Fleet (Spring Boot 3)</text>

    <!-- Microservice boxes -->
    <!-- Order Service -->
    <rect x="345" y="48" width="190" height="36" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="65" fill="#0f172a" font-size="8" font-weight="700">Order Service (:8084)</text>
    <text x="355" y="77" fill="#64748b" font-size="7">Order lifecycle &amp; checkout orchestration</text>

    <!-- Inventory Service -->
    <rect x="345" y="90" width="190" height="36" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="107" fill="#0f172a" font-size="8" font-weight="700">Inventory Service (:8083)</text>
    <text x="355" y="119" fill="#64748b" font-size="7">Atomic stock check &amp; pre-order reservation</text>

    <!-- Warehouse Service -->
    <rect x="345" y="132" width="190" height="36" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="149" fill="#0f172a" font-size="8" font-weight="700">Warehouse Service (:8085)</text>
    <text x="355" y="161" fill="#64748b" font-size="7">Packing slips &amp; warehouse bin assignment</text>

    <!-- Delivery & Fleet Service -->
    <rect x="345" y="174" width="190" height="36" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="191" fill="#0f172a" font-size="8" font-weight="700">Delivery &amp; Fleet (:8086 / :8092)</text>
    <text x="355" y="203" fill="#64748b" font-size="7">Driver allocation &amp; route planning</text>

    <!-- Tracking Service -->
    <rect x="345" y="216" width="190" height="36" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="233" fill="#0f172a" font-size="8" font-weight="700">Tracking Service (:8087)</text>
    <text x="355" y="245" fill="#64748b" font-size="7">Real-time GPS telematics &amp; milestones</text>

    <!-- Billing & Notification Service -->
    <rect x="345" y="258" width="190" height="50" rx="4" fill="#ffffff" stroke="#94a3b8" stroke-width="1"/>
    <text x="355" y="275" fill="#0f172a" font-size="8" font-weight="700">Billing (:8088) &amp; Notification (:8089)</text>
    <text x="355" y="287" fill="#64748b" font-size="7">Customer invoice generation &amp; payment</text>
    <text x="355" y="299" fill="#64748b" font-size="7">Multi-channel event alerts (Email / SMS)</text>

    <!-- Gateway to Microservices dispatch arrow -->
    <line x1="285" y1="160" x2="330" y2="160" stroke="#0f172a" stroke-width="2"/>
    <polygon points="330,160 323,156 323,164" fill="#0f172a"/>
    <text x="307" y="152" fill="#334155" font-size="7" font-weight="600" text-anchor="middle">Proxy</text>

    <!-- RabbitMQ Broker -->
    <rect x="590" y="30" width="145" height="120" rx="6" fill="#f97316" stroke="#c2410c" stroke-width="1.5"/>
    <text x="662" y="55" fill="#ffffff" font-size="10" font-weight="700" text-anchor="middle">RabbitMQ 3 AMQP</text>
    <text x="662" y="70" fill="#ffedd5" font-size="8" text-anchor="middle">Topic: logiflow.exchange</text>
    <text x="662" y="83" fill="#ffedd5" font-size="7.5" text-anchor="middle">Ports: 5672 (AMQP) / 15672 (UI)</text>
    <text x="662" y="105" fill="#ffffff" font-size="7.5" font-weight="600" text-anchor="middle">Order, Dispatch &amp; Delivery</text>
    <text x="662" y="118" fill="#ffffff" font-size="7.5" font-weight="600" text-anchor="middle">Choreographed Events</text>

    <!-- Microservices to RabbitMQ arrow -->
    <line x1="535" y1="90" x2="590" y2="90" stroke="#ea580c" stroke-width="2"/>
    <polygon points="590,90 583,86 583,94" fill="#ea580c"/>
    <polygon points="535,90 542,86 542,94" fill="#ea580c"/>
    <text x="562" y="83" fill="#c2410c" font-size="7" font-weight="600" text-anchor="middle">Pub/Sub</text>

    <!-- Isolated MySQL Databases -->
    <rect x="590" y="180" width="145" height="140" rx="6" fill="#0284c7" stroke="#0369a1" stroke-width="1.5"/>
    <text x="662" y="202" fill="#ffffff" font-size="10" font-weight="700" text-anchor="middle">MySQL 8.0 Engine</text>
    <text x="662" y="217" fill="#e0f2fe" font-size="8" text-anchor="middle">Port: 3307 (Docker)</text>
    <text x="662" y="237" fill="#ffffff" font-size="7.5" font-weight="600" text-anchor="middle">10 Isolated Schemas:</text>
    <text x="662" y="250" fill="#e0f2fe" font-size="7" text-anchor="middle">logiflow_order, logiflow_inventory,</text>
    <text x="662" y="262" fill="#e0f2fe" font-size="7" text-anchor="middle">logiflow_warehouse, logiflow_delivery,</text>
    <text x="662" y="274" fill="#e0f2fe" font-size="7" text-anchor="middle">logiflow_billing, logiflow_customer...</text>
    <text x="662" y="295" fill="#fef08a" font-size="7" font-weight="700" text-anchor="middle">Database-per-Service Pattern</text>

    <!-- Microservices to MySQL Arrow -->
    <line x1="535" y1="250" x2="590" y2="250" stroke="#0284c7" stroke-width="2"/>
    <polygon points="590,250 583,246 583,254" fill="#0284c7"/>
    <text x="562" y="243" fill="#0369a1" font-size="7" font-weight="600" text-anchor="middle">HikariCP</text>
  </svg>
</div>

<!-- ==================== SECTION 2: ADR & TECH STACK ==================== -->
<div class="page-break"></div>

<h2>2. Architectural Decision Records (ADRs) &amp; Tech Stack Matrix</h2>

<p>
  Every architectural component was selected after evaluating performance trade-offs, concurrency models, operational complexity, and enterprise requirements.
</p>

<table>
  <thead>
    <tr>
      <th style="width: 18%;">Technology</th>
      <th style="width: 15%;">Version</th>
      <th style="width: 25%;">Role in LogiFlow</th>
      <th style="width: 42%;">Architectural Justification (Why Chosen?)</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Java (LTS)</strong></td>
      <td>17 LTS</td>
      <td>Backend Core Runtime</td>
      <td>Enhanced performance with ZGC, strong encapsulation, Records for immutable DTOs, Pattern Matching, and long-term enterprise vendor support.</td>
    </tr>
    <tr>
      <td><strong>Spring Boot</strong></td>
      <td>3.2.5</td>
      <td>Microservices Framework</td>
      <td>Native integration with Spring Cloud, automated configuration, Jakarta EE 10 baseline, and production-ready Actuator telemetry endpoints.</td>
    </tr>
    <tr>
      <td><strong>Spring Cloud Gateway</strong></td>
      <td>2023.0.1 (Leyton)</td>
      <td>Edge Reverse Proxy &amp; Ingress</td>
      <td><strong>Non-blocking Netty WebFlux architecture:</strong> Unlike classic Spring MVC Tomcat gateways (thread-per-request), WebFlux uses an event loop to handle tens of thousands of concurrent requests with low memory overhead.</td>
    </tr>
    <tr>
      <td><strong>RabbitMQ</strong></td>
      <td>3.13 / AMQP 0-9-1</td>
      <td>Distributed Event Broker</td>
      <td><strong>Topic Exchange Routing:</strong> Enables granular routing via wildcard keys (e.g. <code>order.*</code>). Outperforms Kafka for transactional messaging where individual message acknowledgments and queue management are vital.</td>
    </tr>
    <tr>
      <td><strong>Keycloak</strong></td>
      <td>24.0.5</td>
      <td>Identity &amp; Access Management (IAM)</td>
      <td><strong>Zero-Trust Token Authority:</strong> Implements OAuth 2.0 and OpenID Connect with PKCE. Asymmetric RS256 token signing enables microservices to verify tokens offline using JWKS public keys without network round-trips.</td>
    </tr>
    <tr>
      <td><strong>MySQL</strong></td>
      <td>8.0</td>
      <td>Relational Persistence</td>
      <td>ACID compliance, row-level locking for atomic inventory updates, robust InnoDB engine, and isolation via 10 dedicated schemas on port 3307.</td>
    </tr>
    <tr>
      <td><strong>React + TypeScript</strong></td>
      <td>18.3.1 / 5.6.3</td>
      <td>Frontend User Interface</td>
      <td>Concurrent rendering, type-safe API contracts, reusable component architecture, and zero-runtime type errors.</td>
    </tr>
    <tr>
      <td><strong>Vite</strong></td>
      <td>5.4.11</td>
      <td>Frontend Build Tool &amp; Dev Server</td>
      <td>Native ES Modules (ESM) Hot Module Replacement (HMR) and optimized Rollup production bundling. 20x faster dev startup than legacy Webpack.</td>
    </tr>
    <tr>
      <td><strong>TanStack Query</strong></td>
      <td>5.62.7</td>
      <td>Server State Synchronization</td>
      <td>Eliminates manual Redux boilerplate. Provides automatic background refetching, intelligent cache deduplication, and optimistic UI mutations.</td>
    </tr>
  </tbody>
</table>

<div class="callout warning">
  <div class="callout-title">Architectural Decision: Why Netty for Gateway, but Tomcat for Microservices?</div>
  <p>
    <strong>API Gateway:</strong> Requires extreme I/O throughput to route thousands of concurrent connections simultaneously without thread starvation. Netty's reactive, non-blocking I/O event-loop achieves this seamlessly.
  </p>
  <p>
    <strong>Domain Microservices:</strong> Spring MVC with embedded Tomcat was chosen because domain business logic relies on Spring Data JPA / Hibernate and relational JDBC, which are inherently blocking. Running blocking JDBC inside a Netty event loop causes catastrophic worker thread exhaustion.
  </p>
</div>

<!-- ==================== SECTION 3: MICROSERVICES FLEET ==================== -->
<div class="page-break"></div>

<h2>3. Complete Microservices Fleet Inventory</h2>

<p>
  The LogiFlow backend comprises 10 domain microservices, 1 edge API Gateway, and 1 Identity Provider. All microservices communicate over port 8080 via the API Gateway using clean REST routes.
</p>

<table>
  <thead>
    <tr>
      <th>Service Name</th>
      <th>Port</th>
      <th>Database Schema</th>
      <th>Core Domain Entities</th>
      <th>Primary Responsibilities</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>api-gateway</strong></td>
      <td><code>:8080</code></td>
      <td><em>None (Stateless)</em></td>
      <td>RouteDefinition, CorsConfiguration</td>
      <td>Single entry-point for all frontend traffic. JWT authentication validation, CORS header negotiation, and path-based request routing.</td>
    </tr>
    <tr>
      <td><strong>customer-service</strong></td>
      <td><code>:8081</code></td>
      <td><code>logiflow_customer</code></td>
      <td>Customer, CustomerAddress</td>
      <td>Manages customer enterprise profiles, tier levels (Standard, VIP, Corporate), credit limits, and delivery addresses.</td>
    </tr>
    <tr>
      <td><strong>product-service</strong></td>
      <td><code>:8082</code></td>
      <td><code>logiflow_product</code></td>
      <td>Product, Category</td>
      <td>Product catalog management, SKU definitions, weight/dimensions, and pricing records.</td>
    </tr>
    <tr>
      <td><strong>inventory-service</strong></td>
      <td><code>:8083</code></td>
      <td><code>logiflow_inventory</code></td>
      <td>InventoryItem, StockReservation</td>
      <td>Tracks physical quantities across warehouse locations. Exposes atomic stock verification and reservation endpoints to guarantee zero negative stock.</td>
    </tr>
    <tr>
      <td><strong>order-service</strong></td>
      <td><code>:8084</code></td>
      <td><code>logiflow_order</code></td>
      <td>Order, OrderItem, OrderStatus</td>
      <td>Core transaction orchestrator. Executes synchronous stock checks against Inventory, creates orders, and publishes <code>order.created</code> events to RabbitMQ.</td>
    </tr>
    <tr>
      <td><strong>warehouse-service</strong></td>
      <td><code>:8085</code></td>
      <td><code>logiflow_warehouse</code></td>
      <td>Warehouse, BinLocation, PackingSlip</td>
      <td>Listens to <code>order.created</code>. Assigns optimal fulfillment facility, generates packing slips, and publishes <code>order.dispatched</code> upon packaging.</td>
    </tr>
    <tr>
      <td><strong>delivery-service</strong></td>
      <td><code>:8086</code></td>
      <td><code>logiflow_delivery</code></td>
      <td>Delivery, Driver, DeliveryStatus</td>
      <td>Listens to <code>order.dispatched</code>. Assigns verified drivers and delivery vehicles, computes ETA, and updates package status.</td>
    </tr>
    <tr>
      <td><strong>tracking-service</strong></td>
      <td><code>:8087</code></td>
      <td><code>logiflow_tracking</code></td>
      <td>TrackingRecord, Checkpoint</td>
      <td>Listens to <code>delivery.status.updated</code>. Records live GPS coordinates (lat/long), delivery milestones, and historical transit timelines.</td>
    </tr>
    <tr>
      <td><strong>billing-service</strong></td>
      <td><code>:8088</code></td>
      <td><code>logiflow_billing</code></td>
      <td>Invoice, InvoiceItem, Payment</td>
      <td>Listens to <code>order.created</code>. Generates enterprise VAT/tax invoices, records automated payments, and emits <code>payment.completed</code>.</td>
    </tr>
    <tr>
      <td><strong>notification-service</strong></td>
      <td><code>:8089</code></td>
      <td><code>logiflow_notification</code></td>
      <td>NotificationLog, Template</td>
      <td>Consumes all business events across RabbitMQ queues and dispatches formatted customer notifications (Email, SMS, Push).</td>
    </tr>
    <tr>
      <td><strong>route-service</strong></td>
      <td><code>:8091</code></td>
      <td><code>logiflow_route</code></td>
      <td>Route, Waypoint</td>
      <td>Calculates distance matrices, optimal multi-stop delivery paths, and estimated travel times.</td>
    </tr>
    <tr>
      <td><strong>fleet-service</strong></td>
      <td><code>:8092</code></td>
      <td><code>logiflow_fleet</code></td>
      <td>Vehicle, MaintenanceLog</td>
      <td>Manages commercial vehicles (vans, trucks, haulers), payload weight capacities, and scheduled maintenance.</td>
    </tr>
  </tbody>
</table>

<div class="callout">
  <div class="callout-title">Database-per-Service Isolation Verification</div>
  Every microservice maintains its own independent MySQL database on host port <code>3307</code>. If the <code>delivery-service</code> database is taken offline for maintenance, the <code>order-service</code> and <code>product-service</code> continue reading and writing to their respective schemas without interruption.
</div>

<!-- ==================== SECTION 4: PACKAGE ENCYCLOPEDIA ==================== -->
<div class="page-break"></div>

<h2>4. Dependency &amp; Package Encyclopedia</h2>

<p>
  A critical question examiners ask in viva defenses is: <em>"Why is this package in your project, and what does it actually do?"</em> Below is the comprehensive breakdown of all libraries across the Maven root POM, microservices POMs, and the React <code>package.json</code>.
</p>

<h3>A. Backend Maven Dependencies (Spring Boot Microservices)</h3>

<table>
  <thead>
    <tr>
      <th style="width: 25%;">Maven Artifact</th>
      <th style="width: 20%;">Scope &amp; Origin</th>
      <th style="width: 55%;">Role in Project &amp; Technical Justification</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>spring-boot-starter-web</code></td>
      <td>Compile / Runtime (11 Services)</td>
      <td>
        <strong>Role:</strong> Provides Spring MVC, embedded Tomcat, REST controllers, and Jackson JSON marshalling.<br>
        <strong>Why needed:</strong> Powers the REST APIs of domain microservices handling CRUD operations and synchronous queries.
      </td>
    </tr>
    <tr>
      <td><code>spring-cloud-starter-gateway</code></td>
      <td>Compile (api-gateway)</td>
      <td>
        <strong>Role:</strong> Reactive API gateway built on Spring WebFlux, Project Reactor, and Netty.<br>
        <strong>Why needed:</strong> High-performance reverse proxy routing, centralized CORS filtering, and JWT token authentication.
      </td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-security</code> &amp;<br><code>spring-boot-starter-oauth2-resource-server</code></td>
      <td>Compile (All Services)</td>
      <td>
        <strong>Role:</strong> Configures Spring Security as an OAuth2 Resource Server.<br>
        <strong>Why needed:</strong> Automatically inspects the HTTP <code>Authorization: Bearer &lt;token&gt;</code> header, decodes the JWT, validates its digital signature using Keycloak's public JWKS certificates, and enforces role-based endpoint permissions.
      </td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-data-jpa</code></td>
      <td>Compile (11 Services)</td>
      <td>
        <strong>Role:</strong> Spring Data JPA abstraction over Hibernate ORM and HikariCP connection pooling.<br>
        <strong>Why needed:</strong> Maps Java entity models to relational database tables, automatically generating SQL queries and managing database transactions without boilerplate JDBC code.
      </td>
    </tr>
    <tr>
      <td><code>mysql-connector-j</code></td>
      <td>Runtime (11 Services)</td>
      <td>
        <strong>Role:</strong> Official Oracle MySQL Type 4 JDBC driver.<br>
        <strong>Why needed:</strong> Provides low-level socket communication and protocol translation between HikariCP/Hibernate and the MySQL 8 database server.
      </td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-amqp</code></td>
      <td>Compile (6 Services)</td>
      <td>
        <strong>Role:</strong> Spring AMQP abstraction over the RabbitMQ client library.<br>
        <strong>Why needed:</strong> Manages durable connections, channels, exchange declarations, and uses <code>Jackson2JsonMessageConverter</code> to serialize Java DTOs into JSON message payloads published to RabbitMQ.
      </td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-validation</code></td>
      <td>Compile (7 Services)</td>
      <td>
        <strong>Role:</strong> Jakarta Bean Validation reference implementation (Hibernate Validator).<br>
        <strong>Why needed:</strong> Enforces payload defense using annotations like <code>@NotNull</code>, <code>@Min(1)</code>, and <code>@NotBlank</code> on request DTOs. Prevents malformed or malicious payloads from hitting the database layer.
      </td>
    </tr>
    <tr>
      <td><code>org.projectlombok:lombok</code></td>
      <td>Provided (All Services)</td>
      <td>
        <strong>Role:</strong> Compile-time bytecode generator.<br>
        <strong>Why needed:</strong> Automatically generates getters, setters, <code>equals/hashCode</code>, constructors, and builders via annotations like <code>@Data</code>, eliminating thousands of lines of boilerplate code.
      </td>
    </tr>
    <tr>
      <td><code>spring-boot-starter-test</code></td>
      <td>Test (All Services)</td>
      <td>
        <strong>Role:</strong> Comprehensive testing harness bundle (JUnit 5 Jupiter, Mockito, AssertJ, Spring TestContext).<br>
        <strong>Why needed:</strong> Executes unit, integration, and security tests against controllers, services, and repositories.
      </td>
    </tr>
  </tbody>
</table>

<h3>B. Frontend Dependencies (React 18 &amp; Vite)</h3>

<table>
  <thead>
    <tr>
      <th style="width: 25%;">Package Name</th>
      <th style="width: 15%;">Version</th>
      <th style="width: 60%;">Role in Frontend &amp; Technical Justification</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>react</code> / <code>react-dom</code></td>
      <td><code>18.3.1</code></td>
      <td>Core UI library implementing declarative, component-based user interfaces with the React Virtual DOM and concurrent rendering features.</td>
    </tr>
    <tr>
      <td><code>keycloak-js</code></td>
      <td><code>26.0.7</code></td>
      <td>Official Keycloak client library. Manages the OAuth 2.0 PKCE authentication handshake, stores JWT access/refresh tokens in memory, and triggers automatic silent token refreshing before expiration.</td>
    </tr>
    <tr>
      <td><code>@tanstack/react-query</code></td>
      <td><code>5.62.7</code></td>
      <td>Asynchronous server-state management. Caches API responses, performs background data revalidation, eliminates duplicate network requests, and provides state flags (<code>isLoading</code>, <code>isError</code>).</td>
    </tr>
    <tr>
      <td><code>axios</code></td>
      <td><code>1.7.9</code></td>
      <td>Promise-based HTTP client. Configured with global interceptors in <code>src/lib/api.ts</code> to attach the Keycloak Bearer token and publish real-time telemetry metrics to the Live Architecture Stream.</td>
    </tr>
    <tr>
      <td><code>react-router-dom</code></td>
      <td><code>6.28.0</code></td>
      <td>Client-side routing engine. Enforces protected routes (<code>ProtectedRoute.tsx</code>) ensuring unauthenticated visitors are redirected to Keycloak.</td>
    </tr>
    <tr>
      <td><code>lucide-react</code></td>
      <td><code>0.468.0</code></td>
      <td>Lightweight, consistent SVG icon library optimized for tree-shaking (only icons actually used are bundled).</td>
    </tr>
    <tr>
      <td><code>tailwindcss</code> &amp; <code>tailwind-merge</code></td>
      <td><code>3.4.16</code></td>
      <td>Utility-first CSS styling engine compiled via PostCSS. Eliminates CSS bloat by purging unused utility classes during the production build.</td>
    </tr>
    <tr>
      <td><code>sonner</code></td>
      <td><code>1.7.1</code></td>
      <td>Customizable, animated toast notification manager displaying instant user feedback for API mutations and error events.</td>
    </tr>
    <tr>
      <td><code>recharts</code></td>
      <td><code>2.15.0</code></td>
      <td>Composable D3.js-based charting library used on the dashboard for real-time delivery performance graphs and inventory volume charts.</td>
    </tr>
  </tbody>
</table>

<!-- ==================== SECTION 5: INTER-SERVICE COMMUNICATION ==================== -->
<div class="page-break"></div>

<h2>5. Inter-Service Communication &amp; Event Choreography</h2>

<p>
  LogiFlow deliberately blends <strong>Synchronous REST RPC</strong> and <strong>Asynchronous Event Choreography</strong> based on the business requirements of each transaction.
</p>

<h3>A. Synchronous REST RPC (Immediate Consistency)</h3>
<p>
  When a user submits an order in the frontend, the system cannot afford eventual consistency for inventory. If an order was accepted without verifying stock, multiple concurrent orders could sell the same physical item, resulting in catastrophic stockouts.
</p>
<div class="callout">
  <div class="callout-title">The Synchronous Flow: Order Service &rarr; Inventory Service</div>
  <ol style="margin-left: 16px; margin-top: 4px; font-size: 8.5pt;">
    <li><strong>Client submits order:</strong> <code>POST /api/orders</code> &rarr; <code>order-service</code>.</li>
    <li><strong>Synchronous Stock Check:</strong> <code>order-service</code> executes an internal REST RPC call: <code>GET http://localhost:8083/api/inventory/check?productId=...&amp;quantity=...</code>.</li>
    <li><strong>Decision:</strong> If stock is insufficient, <code>order-service</code> immediately aborts the transaction and returns HTTP 400 with a detailed error.</li>
    <li><strong>Atomic Pre-Reservation:</strong> If stock is available, <code>order-service</code> calls <code>POST http://localhost:8083/api/inventory/reserve</code> to decrement physical stock immediately before persisting the order.</li>
  </ol>
</div>

<h3>B. Asynchronous Event Choreography (Eventual Consistency over AMQP)</h3>
<p>
  Once the order is safely created in the database, subsequent fulfillment operations (warehouse packaging, driver allocation, invoice generation, and customer notifications) are decoupled via RabbitMQ using the <strong>Saga Choreography Pattern</strong>.
</p>

<table>
  <thead>
    <tr>
      <th>Event Routing Key</th>
      <th>Publishing Service</th>
      <th>Consuming Services &amp; Queues</th>
      <th>Business Action Executed Upon Consumption</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>order.created</code></td>
      <td><code>order-service</code></td>
      <td>
        &bull; <code>warehouse.order.created.queue</code><br>
        &bull; <code>billing.order.created.queue</code><br>
        &bull; <code>notification.order.created.queue</code>
      </td>
      <td>
        <strong>Warehouse:</strong> Generates packing slip &amp; assigns warehouse bin.<br>
        <strong>Billing:</strong> Generates tax invoice &amp; initiates payment.<br>
        <strong>Notification:</strong> Sends order confirmation email/SMS.
      </td>
    </tr>
    <tr>
      <td><code>order.dispatched</code></td>
      <td><code>warehouse-service</code></td>
      <td>
        &bull; <code>delivery.order.dispatched.queue</code><br>
        &bull; <code>notification.order.dispatched.queue</code>
      </td>
      <td>
        <strong>Delivery:</strong> Allocates driver &amp; commercial delivery van.<br>
        <strong>Notification:</strong> Sends dispatch tracking link to customer.
      </td>
    </tr>
    <tr>
      <td><code>delivery.status.updated</code></td>
      <td><code>delivery-service</code></td>
      <td>
        &bull; <code>tracking.delivery.status.queue</code><br>
        &bull; <code>notification.delivery.status.queue</code>
      </td>
      <td>
        <strong>Tracking:</strong> Records GPS milestone &amp; updates map checkpoint.<br>
        <strong>Notification:</strong> Sends "Out for Delivery" and "Delivered" alerts.
      </td>
    </tr>
    <tr>
      <td><code>payment.completed</code></td>
      <td><code>billing-service</code></td>
      <td>
        &bull; <code>notification.payment.completed.queue</code>
      </td>
      <td>
        <strong>Notification:</strong> Dispatches official payment receipt PDF link.
      </td>
    </tr>
    <tr>
      <td><code>order.cancelled</code></td>
      <td><code>order-service</code></td>
      <td>
        &bull; <code>notification.order.cancelled.queue</code>
      </td>
      <td>
        <strong>Notification:</strong> Dispatches order cancellation notice.
      </td>
    </tr>
  </tbody>
</table>

<!-- SVG SAGA CHOREOGRAPHY DIAGRAM -->
<div class="diagram-container">
  <svg viewBox="0 0 760 180" width="100%" height="150" xmlns="http://www.w3.org/2000/svg" style="font-family: 'Inter', sans-serif;">
    <rect x="5" y="5" width="750" height="170" rx="8" fill="#f8fafc" stroke="#cbd5e1" stroke-width="1.5" />
    
    <!-- Step 1: Order Service -->
    <rect x="20" y="30" width="130" height="110" rx="6" fill="#eff6ff" stroke="#3b82f6" stroke-width="1.5"/>
    <text x="85" y="52" fill="#1e40af" font-size="9" font-weight="700" text-anchor="middle">1. Order Service</text>
    <text x="85" y="70" fill="#334155" font-size="7.5" text-anchor="middle">Stock verified</text>
    <text x="85" y="85" fill="#334155" font-size="7.5" text-anchor="middle">Order saved to DB</text>
    <rect x="30" y="100" width="110" height="24" rx="4" fill="#2563eb"/>
    <text x="85" y="116" fill="#ffffff" font-size="7" font-weight="600" text-anchor="middle">Pub: order.created</text>

    <!-- Arrow 1 to RabbitMQ -->
    <line x1="150" y1="85" x2="200" y2="85" stroke="#f97316" stroke-width="2"/>
    <polygon points="200,85 193,81 193,89" fill="#f97316"/>

    <!-- Step 2: RabbitMQ Fan-out -->
    <rect x="200" y="25" width="140" height="120" rx="6" fill="#fff7ed" stroke="#ea580c" stroke-width="1.5"/>
    <text x="270" y="48" fill="#c2410c" font-size="9" font-weight="700" text-anchor="middle">2. RabbitMQ Exchange</text>
    <text x="270" y="65" fill="#64748b" font-size="7.5" text-anchor="middle">Topic: logiflow.exchange</text>
    <text x="270" y="85" fill="#0f172a" font-size="7" font-weight="600" text-anchor="middle">&bull; warehouse.order.created</text>
    <text x="270" y="100" fill="#0f172a" font-size="7" font-weight="600" text-anchor="middle">&bull; billing.order.created</text>
    <text x="270" y="115" fill="#0f172a" font-size="7" font-weight="600" text-anchor="middle">&bull; notification.order.created</text>
    <text x="270" y="132" fill="#ea580c" font-size="7" font-weight="700" text-anchor="middle">Parallel Queue Fan-out</text>

    <!-- Arrow 2 to Warehouse -->
    <line x1="340" y1="85" x2="390" y2="85" stroke="#f97316" stroke-width="2"/>
    <polygon points="390,85 383,81 383,89" fill="#f97316"/>

    <!-- Step 3: Warehouse Service -->
    <rect x="390" y="30" width="130" height="110" rx="6" fill="#f0fdf4" stroke="#10b981" stroke-width="1.5"/>
    <text x="455" y="52" fill="#065f46" font-size="9" font-weight="700" text-anchor="middle">3. Warehouse Service</text>
    <text x="455" y="70" fill="#334155" font-size="7.5" text-anchor="middle">Generates packing slip</text>
    <text x="455" y="85" fill="#334155" font-size="7.5" text-anchor="middle">Packs &amp; boxes item</text>
    <rect x="400" y="100" width="110" height="24" rx="4" fill="#059669"/>
    <text x="455" y="116" fill="#ffffff" font-size="7" font-weight="600" text-anchor="middle">Pub: order.dispatched</text>

    <!-- Arrow 3 to Delivery -->
    <line x1="520" y1="85" x2="570" y2="85" stroke="#10b981" stroke-width="2"/>
    <polygon points="570,85 563,81 563,89" fill="#10b981"/>

    <!-- Step 4: Delivery & Tracking -->
    <rect x="570" y="30" width="165" height="110" rx="6" fill="#fdf4ff" stroke="#a855f7" stroke-width="1.5"/>
    <text x="652" y="52" fill="#7e22ce" font-size="9" font-weight="700" text-anchor="middle">4. Delivery &amp; Tracking</text>
    <text x="652" y="70" fill="#334155" font-size="7.5" text-anchor="middle">Assigns driver &amp; vehicle</text>
    <text x="652" y="85" fill="#334155" font-size="7.5" text-anchor="middle">GPS milestone updates</text>
    <rect x="580" y="100" width="145" height="24" rx="4" fill="#7c3aed"/>
    <text x="652" y="116" fill="#ffffff" font-size="7" font-weight="600" text-anchor="middle">Pub: delivery.status.updated</text>
  </svg>
</div>

<!-- ==================== SECTION 6: SECURITY ARCHITECTURE ==================== -->
<div class="page-break"></div>

<h2>6. Security Architecture &amp; Identity Federation</h2>

<p>
  LogiFlow implements a hardened <strong>Zero-Trust Security Architecture</strong> powered by Keycloak 24, OAuth 2.0 Authorization Code Flow with PKCE, asymmetric RSA-256 JWT cryptographic signatures, and strict Gateway CORS policies.
</p>

<h3>A. Why PKCE (Proof Key for Code Exchange) is Mandatory for React</h3>
<p>
  Because React runs entirely in the user's web browser, it is classified in RFC 7636 as a <em>Public Client</em>. A public client cannot securely hold a static <code>client_secret</code>, because any user can open Chrome DevTools and extract it.
</p>
<div class="callout warning">
  <div class="callout-title">The PKCE Security Solution: Dynamic Cryptographic Verification</div>
  <ol style="margin-left: 16px; margin-top: 4px; font-size: 8.5pt;">
    <li>When the user clicks "Sign In", the frontend generates a cryptographically random string called the <strong>Code Verifier</strong>.</li>
    <li>It applies SHA-256 hashing to generate the <strong>Code Challenge</strong> and sends only the challenge to Keycloak during login.</li>
    <li>Keycloak authenticates the user and returns an Authorization Code to the React app.</li>
    <li>React sends the Authorization Code alongside the plaintext <strong>Code Verifier</strong> back to Keycloak over TLS.</li>
    <li>Keycloak hashes the verifier; if <code>SHA256(Code Verifier) == Code Challenge</code>, it issues the JWT access token. If an attacker intercepted the authorization code, they cannot exchange it without the code verifier.</li>
  </ol>
</div>

<h3>B. Asymmetric JWT Signature Verification via JWKS</h3>
<p>
  Every HTTP request sent by React includes <code>Authorization: Bearer &lt;JWT&gt;</code>. When the API Gateway receives the request, it verifies the token's authenticity using <strong>asymmetric public-key cryptography</strong>:
</p>
<pre>
Header:    {"alg": "RS256", "typ": "JWT", "kid": "b7...keycloak-signing-key"}
Payload:   {"sub": "f284...", "preferred_username": "kalpa", "roles": ["ADMIN"]}
Signature: RSASHA256(base64Url(header) + "." + base64Url(payload), PRIVATE_KEY)
</pre>
<p>
  Keycloak signs the token using its <strong>Private RSA Key</strong>. The API Gateway fetches the corresponding <strong>Public Key</strong> from Keycloak's JWKS endpoint (<code>http://localhost:8090/realms/logiflow/protocol/openid-connect/certs</code>) and caches it locally. This allows the Gateway to verify the signature of millions of tokens locally with zero latency and zero load on Keycloak.
</p>

<h3>C. Gateway CORS Configuration &amp; Deduplication Defense</h3>
<p>
  In a microservices environment, CORS errors frequently occur when downstream microservices also attach CORS headers, causing browsers to reject responses containing duplicate <code>Access-Control-Allow-Origin</code> headers.
</p>
<p>
  LogiFlow solves this permanently in <code>services/api-gateway/src/main/resources/application.yml</code> using the Spring Cloud Gateway filter:
</p>
<pre>
default-filters:
  - DedupeResponseHeader=Access-Control-Allow-Origin Access-Control-Allow-Credentials, RETAIN_FIRST
</pre>
<p>
  This filter retains the first origin header emitted by the Gateway and strips any duplicates added downstream.
</p>

<!-- ==================== SECTION 7: DATABASE ARCHITECTURE ==================== -->
<div class="page-break"></div>

<h2>7. Database Architecture: Database-per-Service &amp; Data Consistency</h2>

<p>
  A frequent anti-pattern in amateur microservices projects is sharing a single monolithic database across all services. LogiFlow strictly implements the <strong>Database-per-Service Pattern</strong>.
</p>

<table>
  <thead>
    <tr>
      <th>Microservice</th>
      <th>Dedicated Database Schema</th>
      <th>Key Tables Owned</th>
      <th>Why Schema Sharing is Forbidden</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><code>order-service</code></td>
      <td><code>logiflow_order</code></td>
      <td><code>orders</code>, <code>order_items</code></td>
      <td rowspan="6" style="vertical-align: middle; background-color: #f8fafc;">
        <strong>1. Independent Scalability:</strong> The <code>tracking</code> and <code>order</code> databases experience 100x higher write volume than <code>customer</code>. They can be scaled or migrated to sharded clusters independently.<br><br>
        <strong>2. Zero Schema Lock-in:</strong> The Order team can rename tables or columns without coordinating with or breaking the Delivery or Billing services.<br><br>
        <strong>3. Failure Blast-Radius Containment:</strong> A table lock or query runaway in <code>billing</code> will never block customer order placement in <code>order-service</code>.
      </td>
    </tr>
    <tr>
      <td><code>inventory-service</code></td>
      <td><code>logiflow_inventory</code></td>
      <td><code>inventory_items</code>, <code>stock_reservations</code></td>
    </tr>
    <tr>
      <td><code>warehouse-service</code></td>
      <td><code>logiflow_warehouse</code></td>
      <td><code>warehouses</code>, <code>bin_locations</code>, <code>packing_slips</code></td>
    </tr>
    <tr>
      <td><code>delivery-service</code></td>
      <td><code>logiflow_delivery</code></td>
      <td><code>deliveries</code>, <code>drivers</code></td>
    </tr>
    <tr>
      <td><code>billing-service</code></td>
      <td><code>logiflow_billing</code></td>
      <td><code>invoices</code>, <code>invoice_items</code>, <code>payments</code></td>
    </tr>
    <tr>
      <td><code>tracking-service</code></td>
      <td><code>logiflow_tracking</code></td>
      <td><code>tracking_records</code>, <code>checkpoints</code></td>
    </tr>
  </tbody>
</table>

<div class="callout viva">
  <div class="callout-title">Viva Defense: "How do you join data across services without Foreign Keys?"</div>
  <p>
    <strong>Answer:</strong> In microservices, relational SQL joins across domain boundaries are replaced by <strong>Data Composition</strong>. For example, <code>Order</code> stores <code>customerId</code> and <code>productId</code> as plain scalar IDs (UUID or BigInt), not SQL foreign keys.
  </p>
  <p>
    When the frontend needs to render the order details page, the UI client calls <code>/api/orders/1</code>, <code>/api/customers/1</code>, and <code>/api/products/1</code> in parallel via TanStack Query and composes the view model on the client side. This achieves complete decoupling with zero cross-service database contention.
  </p>
</div>

<!-- ==================== SECTION 8: ORDER LIFECYCLE WALKTHROUGH ==================== -->
<div class="page-break"></div>

<h2>8. Step-by-Step Order Lifecycle &amp; Telemetry Flow</h2>

<p>
  The lifecycle of an order in LogiFlow illustrates the full synergy of our technology stack: from user interaction to real-time telemetry observation.
</p>

<div class="qa-card">
  <div class="qa-q">Step 1: User Initiates Order in React UI</div>
  <div class="qa-a">
    The customer selects products, quantities, and a destination address on <code>OrdersPage.tsx</code>. Before submission, the frontend queries <code>GET /api/inventory/check?productId=...</code> to verify stock availability in real time and display an stock indicator badge.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 2: Gateway Ingress &amp; Security Inspection</div>
  <div class="qa-a">
    The request hits <code>http://localhost:8080/api/orders</code>. Spring Cloud Gateway intercepts the request, verifies the RS256 signature of the Keycloak JWT token, ensures the caller possesses the <code>ROLE_USER</code> or <code>ROLE_ADMIN</code> authority, strips duplicate CORS headers, and forwards the payload to <code>order-service</code> on port 8084.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 3: Synchronous Pre-Commit Stock Reservation</div>
  <div class="qa-a">
    <code>OrderService.java</code> calls <code>InventoryService.java</code> via internal REST:
    <code>POST /api/inventory/reserve</code>. The inventory service executes an atomic database update to decrement <code>available_quantity</code> and increment <code>reserved_quantity</code>. If stock is insufficient, an exception is thrown, halting order creation.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 4: Order Persistence &amp; Event Publication</div>
  <div class="qa-a">
    <code>OrderService.java</code> creates the order with status <code>CREATED</code>, saves it to <code>logiflow_order</code>, and calls <code>rabbitTemplate.convertAndSend("logiflow.exchange", "order.created", event)</code>.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 5: Parallel Saga Event Consumption</div>
  <div class="qa-a">
    RabbitMQ routes the <code>order.created</code> message to three independent queues:
    <ul style="margin-left: 18px; margin-top: 4px;">
      <li><code>billing-service</code> consumes the message, generates an invoice with VAT calculation, and records a pending payment.</li>
      <li><code>warehouse-service</code> allocates the nearest fulfillment facility, generates an internal packing slip, and begins warehouse picking.</li>
      <li><code>notification-service</code> formats an order confirmation email and logs the dispatch event.</li>
    </ul>
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 6: Packaging &amp; Dispatch Event</div>
  <div class="qa-a">
    Once the warehouse completes packing, <code>WarehouseService</code> publishes <code>order.dispatched</code>. <code>DeliveryService</code> consumes this event, allocates an active commercial driver and delivery van from <code>fleet-service</code>, and sets the delivery status to <code>IN_TRANSIT</code>.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 7: Real-Time GPS Tracking &amp; Milestone Telemetry</div>
  <div class="qa-a">
    During transit, the delivery vehicle streams GPS milestones to <code>tracking-service</code>, which publishes <code>delivery.status.updated</code>. The React <code>TrackingPage.tsx</code> renders the interactive map with route waypoints, driver status, and delivery milestones.
  </div>
</div>

<div class="qa-card">
  <div class="qa-q">Step 8: Live Observation in Flow Architecture Page</div>
  <div class="qa-a">
    Throughout this entire lifecycle, the custom telemetry engine (<code>telemetry.ts</code> &amp; <code>FlowArchitecturePage.tsx</code>) captures all HTTP requests and WebSocket/AMQP events, rendering animated visual pulse streams across the microservices topology in real time.
  </div>
</div>

<!-- ==================== SECTION 9: VIVA DEFENSE CHEAT SHEET ==================== -->
<div class="page-break"></div>

<h2>9. University Presentation &amp; Viva Voce Defense Cheat Sheet</h2>

<p>
  Below are the top 10 rigorous viva questions examiners frequently ask regarding distributed systems, Spring Boot microservices, and React architectures, along with answers referencing LogiFlow's actual codebase.
</p>

<div class="qa-card">
  <div class="qa-q">Q1: "Why build microservices instead of a monolithic architecture for this logistics platform?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> In logistics, operational concerns have vastly different scaling and availability characteristics. The <code>tracking-service</code> handles high-frequency continuous GPS telematics streams from delivery vehicles, while the <code>customer-service</code> has low-frequency read/write traffic. In a monolith, a traffic surge or memory leak in GPS tracking could crash the entire checkout and billing pipeline. Microservices give us <strong>fault isolation</strong>, <strong>independent scalability</strong>, and <strong>autonomous deployment velocity</strong> across teams.
  </div>
  <span class="qa-source">Reference: ADR 01 - Bounded Contexts &amp; Fault Isolation</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q2: "How do you maintain data consistency across 10 isolated databases without Two-Phase Commit (2PC)?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> Two-Phase Commit (2PC) creates distributed blocking locks across databases, degrading throughput and introducing single-point-of-failure risks. Instead, LogiFlow implements the <strong>Saga Choreography Pattern</strong> combined with <strong>Local ACID Transactions</strong>. Each microservice commits its transaction locally and publishes an AMQP domain event over RabbitMQ. If a subsequent step fails, compensating events are published to roll back preceding states asynchronously. For critical pre-conditions (like inventory checks), we perform synchronous validation before committing the initial transaction.
  </div>
  <span class="qa-source">Reference: OrderService.java &amp; RabbitMQConfig.java</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q3: "Why did you choose Spring Cloud Gateway with Netty instead of a classic Tomcat gateway?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> Classic Spring MVC uses a <strong>thread-per-request model</strong> backed by Apache Tomcat. If 200 concurrent requests block waiting for downstream microservices, all 200 worker threads become tied up, causing thread starvation and gateway timeout errors. Spring Cloud Gateway runs on <strong>Netty WebFlux</strong>, which uses an asynchronous, non-blocking event-loop model. A small pool of worker threads can handle tens of thousands of concurrent connections because threads are never blocked while waiting for I/O responses.
  </div>
  <span class="qa-source">Reference: services/api-gateway/pom.xml (spring-cloud-starter-gateway)</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q4: "Why is PKCE mandatory for Single Page Applications (SPAs) like React in OAuth 2.0?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> SPAs are public clients that cannot securely store a static <code>client_secret</code>, because the JavaScript bundle is downloaded and easily inspectable in browser developer tools. Under the standard Authorization Code flow, an attacker who intercepts the authorization code could exchange it for a token. PKCE (RFC 7636) prevents this by generating a cryptographically random <code>code_verifier</code> and transmitting its SHA-256 hashed <code>code_challenge</code>. The token exchange succeeds only if the client proves ownership of the original verifier.
  </div>
  <span class="qa-source">Reference: frontend/src/lib/keycloak.ts (pkceMethod: 'S256')</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q5: "How do your microservices verify JWT tokens without overwhelming Keycloak with network calls?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> LogiFlow uses <strong>Asymmetric Cryptographic Verification</strong> via RS256. Keycloak signs tokens using its private RSA key. Downstream microservices configured with <code>spring-boot-starter-oauth2-resource-server</code> download Keycloak's public certificates from the JWKS endpoint (<code>/protocol/openid-connect/certs</code>) once at startup and cache them. When a request arrives, the microservice verifies the digital signature locally in memory in microseconds, with zero network round-trips to Keycloak.
  </div>
  <span class="qa-source">Reference: application.yml (spring.security.oauth2.resourceserver.jwt.issuer-uri)</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q6: "How do you prevent race conditions and overselling in inventory under concurrent orders?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> We enforce concurrency control at two levels. In the database, the <code>inventory_items</code> table uses row-level locking via JPA transactions during reservation. In the application layer, <code>OrderService</code> executes a synchronous atomic reservation call (<code>/api/inventory/reserve</code>) within the same execution path before emitting the <code>order.created</code> event. If another user reserved the remaining quantity a millisecond earlier, the reservation call fails with HTTP 400 and the order is rejected immediately.
  </div>
  <span class="qa-source">Reference: InventoryService.java &amp; OrderService.java</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q7: "What is the role of the DedupeResponseHeader filter in your API Gateway?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> Both the API Gateway and downstream microservices may contain CORS configurations. If both attach the header <code>Access-Control-Allow-Origin: *</code> to the HTTP response, modern browsers reject the request as a CORS violation because the header appears twice. The gateway's <code>DedupeResponseHeader=Access-Control-Allow-Origin, RETAIN_FIRST</code> filter detects duplicate headers in the response pipeline and strips them before sending the response to the browser.
  </div>
  <span class="qa-source">Reference: services/api-gateway/src/main/resources/application.yml</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q8: "Why did you choose RabbitMQ over Apache Kafka for this architecture?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> RabbitMQ is an AMQP message broker optimized for <strong>complex routing</strong> and <strong>transactional task delegation</strong>. Its Topic Exchanges allow binding multiple microservice queues to specific patterns (e.g. <code>order.*</code>, <code>delivery.status.*</code>) with immediate message acknowledgments. Kafka is a distributed append-only commit log designed for high-volume stream ingestion (e.g. millions of metrics/second) where replayability is key, but it introduces higher partition management overhead and lacks the granular point-to-point queue lifecycle features that RabbitMQ provides natively.
  </div>
  <span class="qa-source">Reference: RabbitMQConfig.java &amp; docker-compose.yml</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q9: "If the Notification Service crashes, does the customer order creation fail?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> No. This is the core benefit of <strong>asynchronous message decoupling</strong>. Because <code>order-service</code> publishes to RabbitMQ rather than making a synchronous HTTP call to <code>notification-service</code>, the order creation succeeds and returns HTTP 201 immediately. The message sits safely inside the durable RabbitMQ queue (<code>notification.order.created.queue</code>). Once the notification service recovers or restarts, it drains the queue and sends the email without losing any data.
  </div>
  <span class="qa-source">Reference: NotificationService.java (@RabbitListener)</span>
</div>

<div class="qa-card">
  <div class="qa-q">Q10: "How does TanStack Query improve performance over traditional Redux or useEffect fetch calls in React?"</div>
  <div class="qa-a">
    <strong>Model Answer:</strong> TanStack Query manages <strong>server state</strong>, whereas Redux is intended for client state. With naive <code>useEffect</code> fetches, every component remount triggers duplicate network calls, causing request waterfalls and UI flickering. TanStack Query automatically deduplicates identical queries across components, caches responses in memory with configurable stale-time, triggers automatic background revalidation when the window regains focus, and provides built-in pagination and optimistic mutation rollback support.
  </div>
  <span class="qa-source">Reference: frontend/src/pages/OrdersPage.tsx (useQuery, useMutation)</span>
</div>

</body>
</html>
"""

def generate_pdf():
    os.makedirs('docs', exist_ok=True)
    html_content = build_html()
    html_file = os.path.abspath('docs/LogiFlow_System_Architecture_Guide.html')
    pdf_file = os.path.abspath('docs/LogiFlow_System_Architecture_and_Engineering_Guide.pdf')
    
    with open(html_file, 'w', encoding='utf-8') as f:
        f.write(html_content)
    print(f"HTML document written to: {html_file} ({len(html_content)} bytes)")
    
    chrome_path = r'C:\Program Files\Google\Chrome\Application\chrome.exe'
    if not os.path.exists(chrome_path):
        chrome_path = r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
        
    print(f"Using browser binary: {chrome_path}")
    
    cmd = [
        chrome_path,
        '--headless=new',
        '--disable-gpu',
        '--allow-file-access-from-files',
        f'--print-to-pdf={pdf_file}',
        '--no-pdf-header-footer',
        html_file
    ]
    
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"Browser print error: {result.stderr}")
        sys.exit(result.returncode)
        
    if os.path.exists(pdf_file):
        size_kb = os.path.getsize(pdf_file) / 1024
        print(f"SUCCESS: PDF generated successfully at: {pdf_file}")
        print(f"File Size: {size_kb:.2f} KB")
    else:
        print("ERROR: PDF was not generated.")
        sys.exit(1)

if __name__ == '__main__':
    generate_pdf()
