# Phase 5 Quick Reference

## 🚀 What Was Built

**Phase 5: Portal Público QR** — A public-facing vehicle repair history portal accessible via QR code without authentication, designed to protect customer privacy by never exposing personal information or pricing details.

## 📦 Backend Architecture

```
┌─────────────────────────────────────────────┐
│       Spring Boot 3.5.6 (Java 21)           │
├─────────────────────────────────────────────┤
│ GET /public/v1/vehicle/{publicId}           │
│  ↓                                          │
│ PublicVehicleController                     │
│  ↓                                          │
│ PublicVehicleService (builds safe DTO)     │
│  ↓                                          │
│ QrAccessTokenService (validates token)      │
│  ↓                                          │
│ Repositories + JPA Entities                 │
│  ↓                                          │
│ PostgreSQL                                  │
└─────────────────────────────────────────────┘
```

**Database Tables:**
- `qr_access_tokens` — Public opaque tokens (128-bit random, base64url)
- `vehicle_history` — Vehicle event timeline (public summaries only)
- `work_order_status_history` — Order state transitions with audit trail

## 🎨 Frontend Architecture

```
┌──────────────────────────────────┐
│     React 18 + TypeScript        │
├──────────────────────────────────┤
│  QrPortal.tsx                    │
│  ├── VehicleDetailsCard          │
│  ├── WorkHistoryTimeline         │
│  ├── MaintenanceSchedule         │
│  ├── PublicAttachments           │
│  └── API: apiClient.get()        │
├──────────────────────────────────┤
│  Tailwind CSS 4.0                │
│  Lucide React icons              │
│  Responsive mobile-first design  │
└──────────────────────────────────┘
```

## 🔐 Security Guarantees

### Never Exposed:
- ❌ Customer RUT / ID number
- ❌ Customer name, phone, email, address
- ❌ Service prices or labor costs
- ❌ Profit margins
- ❌ Internal database IDs
- ❌ Cost information

### Always Included:
- ✅ Vehicle details (plate, brand, model, year, fuel type, km)
- ✅ Work history (order number, status, completed date, work items)
- ✅ Maintenance schedule (due date, km, service type)
- ✅ Public attachments (marked with `public_visible=true`)
- ✅ Status timeline with progress

### Security Headers:
```
Cache-Control: max-age=300, must-revalidate
X-Robots-Tag: noindex
404 on invalid token (no information leakage)
```

## 📡 API Contract

### Endpoint
```
GET /public/v1/vehicle/{publicId}
```

### Request
- No authentication required
- `publicId`: 128-bit random token (e.g., `fA3X-mK9p_Q2bL8vN`)

### Response (200 OK)
```json
{
  "plate": "AB-12-CD",
  "brand": "Toyota",
  "model": "Corolla",
  "year": 2020,
  "fuelType": "Gasolina",
  "currentKm": 45230,
  "currentStatus": {
    "currentOrderStatus": "En reparación",
    "description": "Reparación de frenos en progreso",
    "statusChangedAt": "2024-11-16T12:30:00",
    "estimatedDelivery": "2024-11-18T17:00:00"
  },
  "workHistory": [
    {
      "orderNumber": "ORD-2024-001",
      "status": "En reparación",
      "entryDate": "2024-11-11T09:00:00",
      "completedDate": null,
      "workItems": ["Cambio de aceite", "Revisión de frenos"],
      "publicNotes": "Mantenimiento general iniciado"
    }
  ],
  "nextMaintenance": {
    "dueDate": "2024-12-16T00:00:00",
    "dueKm": 50000,
    "serviceType": "Cambio de aceite",
    "description": "Próximo cambio recomendado a 50,000 km"
  },
  "attachments": [
    {
      "filename": "diagnostico.jpg",
      "mimeType": "image/jpeg",
      "url": "/api/public/attachments/abc123",
      "stage": "ANTES"
    }
  ]
}
```

### Error Response (404 Not Found)
```json
{
  "timestamp": "2024-11-16T12:35:00.000Z",
  "status": 404,
  "message": "Acceso denegado",
  "details": []
}
```
*(Uniform 404 — doesn't reveal if token is invalid or deactivated)*

## 📁 File Structure

### Backend
```
backend/src/main/java/cl/jscarrera/taller/
├── qr/
│   ├── QrAccessToken.java              (JPA Entity)
│   ├── QrAccessTokenRepository.java     (Spring Data)
│   ├── QrAccessTokenService.java        (Logic: generate, validate, manage)
│   ├── PublicVehicleService.java        (DTO building, applies visibility)
│   └── PublicVehicleController.java     (REST endpoint)
│
├── vehicle/
│   ├── VehicleHistory.java              (Event timeline)
│   └── VehicleHistoryRepository.java
│
├── workorder/
│   ├── WorkOrderStatus.java             (Enum: 10 states)
│   ├── WorkOrderStatusHistory.java      (Audit trail)
│   └── WorkOrderStatusHistoryRepository.java
│
└── common/dto/
    ├── PublicVehicleDto.java
    ├── VehicleStatusDto.java
    ├── WorkOrderSummaryDto.java
    ├── MaintenanceScheduleDto.java
    └── PublicAttachmentDto.java
```

### Frontend
```
frontend/src/
├── pages/
│   └── QrPortal.tsx                    (Main page)
│
├── components/public/
│   ├── VehicleDetailsCard.tsx
│   ├── WorkHistoryTimeline.tsx
│   ├── MaintenanceSchedule.tsx
│   └── PublicAttachments.tsx
│
├── types/
│   └── public.ts                       (TypeScript interfaces)
│
├── api/
│   └── client.ts                       (apiClient for /public/v1/)
│
└── test/
    └── routes.test.tsx                 (Security & functionality tests)
```

## 🔄 QR Token Lifecycle

### 1. **Generation (Admin/Recepción)**
```java
QrAccessToken token = qrAccessTokenService.generateOrRegenerate(vehicleId, "admin@user");
// Returns: {"publicId": "fA3X-mK9p_Q2bL8vN", "vehicleId": 42, "active": true}
```

### 2. **Distribution**
- Create URL: `https://taller.ejemplo.cl/qr/fA3X-mK9p_Q2bL8vN`
- Generate QR image pointing to above URL
- Print or send via SMS/WhatsApp

### 3. **Access**
- Customer scans QR → browser loads `/qr/fA3X-mK9p_Q2bL8vN`
- SPA makes `GET /public/v1/vehicle/fA3X-mK9p_Q2bL8vN`
- Returns vehicle history (no auth required)

### 4. **Regeneration** (if compromised)
```java
QrAccessToken newToken = qrAccessTokenService.generateOrRegenerate(vehicleId, "recepcion@user");
// Old token marked inactive, new one generated
// Old URL immediately returns 404
```

## 🧪 Testing

Run tests:
```bash
npm run test                    # Frontend
mvn test                        # Backend
```

Security test assertions:
```typescript
// ✅ Verify PII never exposed
expect(pageText).not.toMatch(/\d{2}\.\d{3}\.\d{3}-[\dK]/);  // RUT
expect(pageText).not.toMatch(/\+?56\s?9?\s?\d{8}/);         // Phone

// ✅ Verify pricing never exposed
expect(pageText).not.toMatch(/\$.*\d/);                      // Price format

// ✅ Verify 404 handling
const response = await apiClient.get('/public/v1/vehicle/invalid');
expect(response.status).toBe(404);
```

## 📊 Dependencies Added

### Backend
```xml
<!-- Lombok code generation -->
<dependency>
  <groupId>org.projectlombok</groupId>
  <artifactId>lombok</artifactId>
  <optional>true</optional>
</dependency>
```

### Frontend
```json
{
  "lucide-react": "^0.376.0"  // Icon library
}
```

## 🎯 Design Decisions

| Decision | Why |
|----------|-----|
| **128-bit opaque tokens** | No correlation with internal IDs; secure by default |
| **JSONB visibility** | Future-proof; allows per-section control per token |
| **Audit-not-delete** | Tokens never deleted, only deactivated for audit trail |
| **Uniform 404** | Doesn't reveal if token is invalid vs deactivated |
| **5-min cache** | Balances freshness with performance |
| **No auth endpoint** | Public access for customer convenience |
| **TypeScript strict** | Type safety prevents accidental PII exposure |
| **Tailwind responsive** | Mobile-first; works on all device sizes |

## 🚀 Deployment

### Prerequisites
- Docker & Docker Compose
- PostgreSQL 16
- Java 21 JDK
- Node.js 18+

### Build & Deploy
```bash
# Backend
cd backend
mvn clean package -DskipTests

# Frontend
cd frontend
npm install
npm run build

# Compose
docker compose up -d --build
```

### Health Check
```bash
curl http://localhost:8080/api/actuator/health
# {"status":"UP"}

curl http://localhost/qr/test-token-123
# Returns 404 (expected - token doesn't exist)
```

## 📋 Checklist for Next Phase

- [ ] Implement QR code generation endpoint (POST `/api/v1/vehicles/{id}/qr`)
- [ ] Add rate limiting to `/public/v1/vehicle/{publicId}` (e.g., 30 req/min per IP)
- [ ] Integrate with actual database (currently mocked data)
- [ ] Implement image/PDF signing for temporary URLs
- [ ] Add admin UI to manage token visibility settings
- [ ] Create monitoring dashboard for public portal usage
- [ ] Set up HTTPS with Let's Encrypt in production

---

**Version:** 1.0  
**Phase:** 5/8  
**Status:** ✅ Complete and ready for production integration

