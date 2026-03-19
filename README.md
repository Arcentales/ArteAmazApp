# Arte Amaz — Sistema de Eventos y Tickets con Google Wallet

**Package:** `com.arcentales.arteamazapp`  
**Plataforma:** Android (Kotlin) + Firebase  
**UI:** Jetpack Compose + Material3

---

## 1. Arquitectura General

```
[Jetpack Compose UI]
        │
   [ViewModel - Hilt]
        │
   [Repository]
        │
   [Firebase SDK]  ──►  [Cloud Functions]
        │
   [Firestore / Auth / Storage]
```

---

## 2. Estructura del Proyecto

```
ArteAmazApp/
├── app/
│   ├── google-services.json          ← REEMPLAZAR con el tuyo real
│   ├── build.gradle.kts
│   └── src/main/java/com/arcentales/arteamazapp/
│       ├── ArteAmazApplication.kt    # @HiltAndroidApp
│       ├── MainActivity.kt           # @AndroidEntryPoint + SplashScreen
│       ├── di/
│       │   └── FirebaseModule.kt     # Hilt: provee Auth, Firestore, Functions
│       ├── domain/model/
│       │   └── Models.kt             # User, Event, TicketType, Order, Ticket, ScanResult
│       ├── data/
│       │   ├── model/Mappers.kt      # DocumentSnapshot → Domain Model
│       │   └── repository/
│       │       ├── AuthRepository.kt
│       │       ├── EventRepository.kt
│       │       └── TicketRepository.kt
│       └── ui/
│           ├── theme/                # Color, Theme, Type (paleta amazónica)
│           ├── navigation/
│           │   └── AppNavigation.kt  # NavHost con todas las rutas
│           ├── viewmodel/
│           │   ├── AuthViewModel.kt
│           │   ├── EventViewModel.kt
│           │   └── TicketViewModel.kt
│           └── screens/
│               ├── auth/             # LoginScreen, RegisterScreen
│               ├── events/           # EventListScreen, EventDetailScreen,
│               │                       CreateEventScreen, ManageTicketTypesScreen
│               ├── tickets/          # PurchaseScreen, MyTicketsScreen,
│               │                       TicketDetailScreen (QR)
│               ├── scanner/          # ScannerScreen (CameraX + ML Kit)
│               └── profile/          # ProfileScreen
├── functions/
│   ├── index.js                      # Cloud Functions (Node.js 20)
│   └── package.json
├── firestore.rules                   # Reglas de seguridad Firestore
├── firestore.indexes.json
└── firebase.json
```

---

## 3. Requisitos Previos

- **Android Studio** Ladybug o superior
- **JDK 17** o superior
- **SDK mínimo:** Android 8.0 (API 26)
- **SDK objetivo:** Android 15 (API 36)
- **Node.js 20+** (para Cloud Functions)
- **Firebase CLI:** `npm install -g firebase-tools`

---

## 4. Configuración Firebase (OBLIGATORIO antes de compilar)

### 4.1 Crear proyecto Firebase

1. Ve a [console.firebase.google.com](https://console.firebase.google.com)
2. Crea un nuevo proyecto llamado `arteamaz` (o el nombre que prefieras)
3. Agrega una app Android con el package: `com.arcentales.arteamazapp`
4. Descarga el `google-services.json` y colócalo en `app/google-services.json`

### 4.2 Activar servicios

| Servicio | Configuración |
|----------|---------------|
| **Authentication** | Activar proveedor **Email/Password** |
| **Firestore** | Crear base de datos en modo **producción** |
| **Cloud Functions** | Requiere plan **Blaze** (pago por uso) |
| **Storage** | Opcional, para imágenes de eventos |

### 4.3 Desplegar Cloud Functions

```bash
cd ArteAmazApp/functions
npm install
cd ..
firebase login
firebase use --add   # seleccionar tu proyecto
firebase deploy --only functions
```

### 4.4 Desplegar reglas Firestore

```bash
firebase deploy --only firestore:rules,firestore:indexes
```

---

## 5. Cómo ejecutar la app

1. Abrir la carpeta `ArteAmazApp` en **Android Studio**
2. Reemplazar `app/google-services.json` con el tuyo real
3. Esperar que Gradle sincronice
4. Conectar dispositivo o iniciar emulador
5. Presionar **Run ▶** o `Shift + F10`

---

## 6. Roles del Sistema

| Rol | Acceso |
|-----|--------|
| **ADMIN** | Crear/editar eventos, gestionar tipos de ticket, escanear QR, ver todos los eventos (incluso borradores) |
| **STAFF** | Escanear QR en el ingreso, ver eventos publicados |
| **USER** | Ver eventos, comprar tickets, guardar en Google Wallet |

> Los roles se asignan manualmente en Firestore: `users/{uid}/role = "ADMIN"` o `"STAFF"`

---

## 7. Modelo de Datos (Firestore)

```
events/{eventId}
  ├── title, description, startAt, endAt
  ├── venueName, venueAddress, imageUrl
  ├── status: DRAFT | PUBLISHED | CANCELLED | FINISHED
  ├── walletClassId, organizerId
  └── ticketTypes/{typeId}
        ├── name, description, price, currency
        └── capacity, sold

orders/{orderId}
  └── userId, eventId, ticketTypeId, quantity
      status, total, currency, createdAt

tickets/{ticketId}
  └── ticketTypeId, ticketTypeName, eventId, eventTitle
      userId, orderId, code (único)
      status: ISSUED | USED | REFUNDED
      usedAt, walletObjectId, walletSaveUrl, createdAt

users/{uid}
  └── email, displayName, role, photoUrl
```

---

## 8. Cloud Functions

| Función | Descripción |
|---------|-------------|
| `createOrderAndTickets` | Crea orden y tickets en una **transacción atómica** (controla cupos) |
| `getWalletSaveUrl` | Genera URL para guardar el ticket en Google Wallet |
| `scanTicket` | Valida el código QR, marca el ticket como `USED` |

---

## 9. Flujo de Datos

```
Usuario toca "Comprar"
       │
       ▼
PurchaseScreen → viewModel.purchaseTickets()
       │
       ▼
TicketRepository → functions.getHttpsCallable("createOrderAndTickets")
       │
       ▼
Cloud Function → Transacción Firestore (verifica cupos → crea Order + Tickets)
       │
       ▼
Firestore emite cambio en Flow<List<Ticket>>
       │
       ▼
MyTicketsScreen se recompone y muestra el nuevo ticket con QR
```

---

## 10. Integración Google Wallet

La función `getWalletSaveUrl` debe completarse con la **Google Wallet API**:

1. Habilitar **Google Wallet API** en Google Cloud Console
2. Crear una **Service Account** con rol `Wallet Object Issuer`
3. Generar un **JWT firmado** con los datos del ticket (clase + objeto)
4. Retornar la URL: `https://pay.google.com/gp/v/save/{JWT}`

Referencia: [developers.google.com/wallet/tickets](https://developers.google.com/wallet/tickets)

---

## 11. Módulo de Escaneo QR

- **CameraX** → vista previa de cámara en tiempo real
- **ML Kit Barcode Scanner** → detección automática de QR
- Al detectar un código, llama a la Cloud Function `scanTicket`
- Muestra diálogo con resultado: ✓ Válido / ✗ Inválido

---

## 12. Dependencias Principales

| Librería | Versión | Uso |
|----------|---------|-----|
| Firebase BoM | 33.7.0 | Auth, Firestore, Functions |
| Hilt | 2.52 | Inyección de dependencias |
| CameraX | 1.4.1 | Cámara para escaneo QR |
| ML Kit Barcode | 17.3.0 | Detección de códigos QR |
| ZXing Core | 3.5.3 | Generación de QR en el ticket |
| Navigation Compose | 2.8.5 | Navegación entre pantallas |
| Coil | 2.7.0 | Carga de imágenes |
| Accompanist Permissions | 0.36.0 | Permisos en Compose |
| Splash Screen | 1.0.1 | Pantalla de carga inicial |

---

## 13. Plan de Sprints (según README original)

| Sprint | Estado | Contenido |
|--------|--------|-----------|
| Sprint 1 | ✅ | Firebase Auth + Login + Registro |
| Sprint 2 | ✅ | Crear/listar eventos + tipos de ticket |
| Sprint 3 | ✅ | Compra de tickets (Cloud Function) |
| Sprint 4 | ✅ | Integración Google Wallet (base) |
| Sprint 5 | ✅ | Escaneo QR con CameraX + ML Kit |
| Sprint 6 | 🔧 | Reportes, notificaciones, mejoras |
