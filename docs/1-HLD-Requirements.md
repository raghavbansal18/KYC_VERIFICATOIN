# KYC Document Verification System - HLD & Requirements

## 1. Project Overview

### 1.1 Introduction
The **KYC (Know Your Customer) Document Verification System** is a microservice-based application designed to facilitate the verification of customer identity documents. The system implements a **Maker-Checker workflow** ensuring dual approval for all verification requests, providing an audit trail, and maintaining regulatory compliance.

### 1.2 Business Context
- **Domain**: Financial Services / Identity Verification
- **Purpose**: Automate and secure the KYC verification process
- **Compliance**: Adheres to dual-control (maker-checker) principles required by financial regulations

---

## 2. Functional Requirements

### 2.1 User Management
| FR-ID | Requirement | Priority |
|-------|-------------|----------|
| FR-01 | System shall support 4 user roles: CUSTOMER, VERIFICATION_OFFICER, VERIFICATION_REQUESTOR, ADMIN | High |
| FR-02 | Admin shall be able to create, update, and delete users | High |
| FR-03 | Each user shall have unique email, mobile, and auth_profile_id | High |
| FR-04 | System shall validate user role before allowing actions | High |

### 2.2 Verification Request Management
| FR-ID | Requirement | Priority |
|-------|-------------|----------|
| FR-05 | Verification Requestor shall create KYC verification requests for customers | High |
| FR-06 | System shall assign two different officers (Maker-Checker) to each request | High |
| FR-07 | Officers shall be able to view pending reviews assigned to them | High |
| FR-08 | Customers shall view their verification status and history | Medium |

### 2.3 Maker-Checker Approval Workflow
| FR-ID | Requirement | Priority |
|-------|-------------|----------|
| FR-09 | First officer (Maker) shall approve/reject/request-resubmission | High |
| FR-10 | Second officer (Checker) shall perform final approval/rejection | High |
| FR-11 | Same officer CANNOT perform both first and second approval | Critical |
| FR-12 | Both officers must be assigned before status changes to IN_REVIEW | High |
| FR-13 | Rejection requires mandatory comment/reason | High |
| FR-14 | Resubmission request resets all previous approvals | Medium |

### 2.4 Document Management
| FR-ID | Requirement | Priority |
|-------|-------------|----------|
| FR-15 | Customer shall upload KYC documents (AADHAAR, PAN, PASSPORT, etc.) | High |
| FR-16 | Requestor shall upload documents on behalf of customer | High |
| FR-17 | Documents can only be uploaded in PENDING or RESUBMIT status | High |
| FR-18 | System shall store documents in MinIO object storage | High |
| FR-19 | Documents shall be deletable only before verification starts | Medium |

### 2.5 Audit & Notifications
| FR-ID | Requirement | Priority |
|-------|-------------|----------|
| FR-20 | System shall maintain immutable audit logs for all actions | Critical |
| FR-21 | System shall notify officers when assigned to verification | High |
| FR-22 | System shall notify customers on status changes | High |
| FR-23 | Admin shall query audit logs by verification, user, action, date range | Medium |

---

## 3. Non-Functional Requirements

### 3.1 Performance
| NFR-ID | Requirement | Target |
|--------|-------------|--------|
| NFR-01 | API response time | < 500ms for 95th percentile |
| NFR-02 | Document upload throughput | Support files up to 10MB |
| NFR-03 | Concurrent users | Support 100+ concurrent users |
| NFR-04 | Database connection pool | 5-20 connections (HikariCP) |

### 3.2 Scalability
| NFR-ID | Requirement | Target |
|--------|-------------|--------|
| NFR-05 | Horizontal scaling | Stateless design for K8s deployment |
| NFR-06 | Async processing | Thread pool: 5-20 threads |
| NFR-07 | Object storage | MinIO for distributed file storage |

### 3.3 Security
| NFR-ID | Requirement | Target |
|--------|-------------|--------|
| NFR-08 | Authentication | JWT-based via auth_profile_id (planned) |
| NFR-09 | Authorization | Role-based access control (RBAC) |
| NFR-10 | Data encryption | TLS for transit, encrypted storage |
| NFR-11 | Audit logging | All actions logged with user context |

### 3.4 Reliability
| NFR-ID | Requirement | Target |
|--------|-------------|--------|
| NFR-12 | Availability | 99.9% uptime |
| NFR-13 | Data durability | PostgreSQL with Flyway migrations |
| NFR-14 | Error handling | Graceful degradation with detailed errors |

### 3.5 Maintainability
| NFR-ID | Requirement | Target |
|--------|-------------|--------|
| NFR-15 | Code coverage | Target 80%+ |
| NFR-16 | API documentation | Swagger/OpenAPI |
| NFR-17 | Health monitoring | Spring Actuator endpoints |

---

## 4. System Architecture (HLD)

### 4.1 Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           CLIENTS                                        │
│  ┌───────────┐  ┌───────────┐  ┌───────────┐  ┌───────────┐            │
│  │ Customer  │  │ Requestor │  │  Officer  │  │   Admin   │            │
│  │   App     │  │   Portal  │  │  Portal   │  │  Console  │            │
│  └─────┬─────┘  └─────┬─────┘  └─────┬─────┘  └─────┬─────┘            │
└────────┼──────────────┼──────────────┼──────────────┼────────────────────┘
         │              │              │              │
         └──────────────┴──────────────┴──────────────┘
                                │
                        ┌───────▼───────┐
                        │  API Gateway  │
                        │  (Optional)   │
                        └───────┬───────┘
                                │
┌───────────────────────────────▼───────────────────────────────────────────┐
│                     KYC DOCUMENT VERIFICATION SERVICE                      │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                         REST CONTROLLERS                             │  │
│  │  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐ ┌────────────┐ │  │
│  │  │  Customer    │ │  Requestor   │ │   Officer    │ │   Admin    │ │  │
│  │  │  Controller  │ │  Controller  │ │  Controller  │ │ Controller │ │  │
│  │  └──────┬───────┘ └──────┬───────┘ └──────┬───────┘ └──────┬─────┘ │  │
│  │         └────────────────┴────────────────┴────────────────┘       │  │
│  │                                  │                                  │  │
│  │  ┌───────────────────────────────▼──────────────────────────────┐  │  │
│  │  │                      SERVICE LAYER                            │  │  │
│  │  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐│  │  │
│  │  │  │ Verification │  │   Document   │  │  Notification/Audit  ││  │  │
│  │  │  │   Service    │  │   Service    │  │      Services        ││  │  │
│  │  │  └──────────────┘  └──────────────┘  └──────────────────────┘│  │  │
│  │  └───────────────────────────────┬──────────────────────────────┘  │  │
│  │                                  │                                  │  │
│  │  ┌───────────────────────────────▼──────────────────────────────┐  │  │
│  │  │                    REPOSITORY LAYER                           │  │  │
│  │  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ │  │  │
│  │  │  │  User   │ │  VR     │ │Document │ │  Audit  │ │Notific- │ │  │  │
│  │  │  │  Repo   │ │  Repo   │ │  Repo   │ │Log Repo │ │ation    │ │  │  │
│  │  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘ │  │  │
│  │  └──────────────────────────────────────────────────────────────┘  │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
└───────────────────────────┬───────────────────┬────────────────────────────┘
                            │                   │
              ┌─────────────▼─────────┐ ┌───────▼────────┐
              │      PostgreSQL       │ │     MinIO      │
              │     (Primary DB)      │ │ (Object Store) │
              │                       │ │                │
              │ - users               │ │ - kyc-documents│
              │ - verification_       │ │   bucket       │
              │   requests            │ │                │
              │ - documents           │ │                │
              │ - audit_logs          │ │                │
              │ - notifications       │ │                │
              │ - verification_       │ │                │
              │   comments            │ │                │
              └───────────────────────┘ └────────────────┘
```

### 4.2 Technology Stack

| Layer | Technology | Version |
|-------|------------|---------|
| **Runtime** | Java | 17 |
| **Framework** | Spring Boot | 3.4.5 |
| **ORM** | Hibernate | 6.6.13 |
| **Database** | PostgreSQL | 15+ |
| **Object Storage** | MinIO | Latest |
| **Migration** | Flyway | Embedded |
| **Build** | Maven | 3.9+ |
| **Container** | Docker | Latest |
| **Orchestration** | Kubernetes (Helm) | 1.28+ |
| **API Docs** | SpringDoc OpenAPI | 2.x |

### 4.3 Component Description

| Component | Responsibility |
|-----------|----------------|
| **CustomerController** | APIs for customers to view verification status |
| **VerificationRequestorController** | APIs to create/manage verification requests |
| **VerificationOfficerController** | APIs for officers to approve/reject |
| **AdminController** | User management and audit log access |
| **DocumentController** | Document upload/download/delete operations |
| **VerificationService** | Core business logic for maker-checker workflow |
| **DocumentService** | File upload coordination with MinIO |
| **AuditLogService** | Immutable audit trail management |
| **NotificationService** | User notification management |

---

## 5. Verification Workflow (State Machine)

```
                    ┌─────────────────┐
                    │     START       │
                    └────────┬────────┘
                             │ Create Request
                             ▼
                    ┌─────────────────┐
           ┌───────│     PENDING     │◄─────────────────┐
           │       └────────┬────────┘                  │
           │                │ Assign Officers           │
           │                ▼                           │
           │       ┌─────────────────┐                  │
           │       │   IN_REVIEW     │──────┐           │
           │       └────────┬────────┘      │           │
           │                │               │           │
           │                │ First         │ Request   │ Reset
           │                │ Approval      │ Resubmit  │ Approvals
           │                ▼               │           │
           │       ┌─────────────────┐      │           │
           │       │ FIRST_APPROVED  │──────┼───────────┤
           │       └────────┬────────┘      │           │
           │                │               ▼           │
           │                │ Second  ┌─────────────────┐
           │                │ Approval│    RESUBMIT     │
           │                │         └─────────────────┘
           │                ▼               │
           │       ┌─────────────────┐      │
           │       │    APPROVED     │      │
           │       └─────────────────┘      │
           │                                │
           │ Reject (with reason)           │
           ▼                                │
    ┌─────────────────┐                     │
    │    REJECTED     │◄────────────────────┘
    └─────────────────┘
```

---

## 6. API Endpoints Summary

### 6.1 Customer APIs (`/api/v1/customer`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/verifications` | Get all my verifications |
| GET | `/verification/{id}` | Get verification details |
| GET | `/verification/{id}/approval-chain` | Get approval chain |
| GET | `/notifications` | Get my notifications |
| PUT | `/notifications/{id}/read` | Mark notification as read |

### 6.2 Requestor APIs (`/api/v1/requestor`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/verification` | Create verification request |
| PUT | `/verification/{id}/assign-officers` | Assign officers |
| GET | `/verifications` | Get all verifications |
| GET | `/verification/{id}` | Get verification details |
| GET | `/customer/{id}/verifications` | Get customer verifications |

### 6.3 Officer APIs (`/api/v1/officer`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/pending-reviews` | Get pending reviews |
| POST | `/verification/{id}/first-approval` | First approval |
| POST | `/verification/{id}/second-approval` | Second approval |
| POST | `/verification/{id}/reject` | Reject verification |
| POST | `/verification/{id}/request-resubmission` | Request resubmission |

### 6.4 Document APIs (`/api/v1/documents`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/customer/upload` | Customer uploads documents |
| POST | `/requestor/upload` | Requestor uploads documents |
| GET | `/verification/{id}` | Get verification documents |
| DELETE | `/{documentId}` | Delete document |

### 6.5 Admin APIs (`/api/v1/admin`)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/users` | Create user |
| GET | `/users` | Get all users |
| GET | `/users/{id}` | Get user by ID |
| GET | `/users/role/{role}` | Get users by role |
| PUT | `/users/{id}` | Update user |
| DELETE | `/users/{id}` | Delete user |
| GET | `/audit-logs` | Get all audit logs |
| GET | `/audit-logs/verification/{id}` | Audit logs by verification |
| GET | `/audit-logs/user/{id}` | Audit logs by user |
| GET | `/audit-logs/action/{type}` | Audit logs by action |
| GET | `/audit-logs/date-range` | Audit logs by date range |

---

## 7. Deployment Architecture

### 7.1 Kubernetes Deployment
```
┌─────────────────────────────────────────────────────────────────┐
│                     KUBERNETES CLUSTER                          │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                      NAMESPACE: kyc                        │  │
│  │                                                            │  │
│  │  ┌─────────────────┐  ┌─────────────────┐                 │  │
│  │  │   Deployment    │  │    Service      │                 │  │
│  │  │  (3 replicas)   │──│  (ClusterIP)    │                 │  │
│  │  │                 │  │                 │                 │  │
│  │  │  KYC Service    │  │  Port: 8080     │                 │  │
│  │  └─────────────────┘  └─────────────────┘                 │  │
│  │                                                            │  │
│  │  ┌─────────────────┐  ┌─────────────────┐                 │  │
│  │  │      HPA        │  │  ServiceMonitor │                 │  │
│  │  │ (2-10 replicas) │  │  (Prometheus)   │                 │  │
│  │  └─────────────────┘  └─────────────────┘                 │  │
│  │                                                            │  │
│  │  ┌─────────────────┐  ┌─────────────────┐                 │  │
│  │  │   ConfigMap     │  │    ConfigMap    │                 │  │
│  │  │   (env vars)    │  │  (vol mounts)   │                 │  │
│  │  └─────────────────┘  └─────────────────┘                 │  │
│  │                                                            │  │
│  └───────────────────────────────────────────────────────────┘  │
│                                                                  │
│  ┌───────────────────┐  ┌───────────────────┐                   │
│  │    PostgreSQL     │  │      MinIO        │                   │
│  │   (StatefulSet)   │  │   (StatefulSet)   │                   │
│  └───────────────────┘  └───────────────────┘                   │
└─────────────────────────────────────────────────────────────────┘
```

### 7.2 Helm Chart Structure
```
helm-chart/
├── Chart.yaml
├── values.yaml
└── templates/
    ├── deployment.yaml
    ├── service.yaml
    ├── serviceaccount.yaml
    ├── hpa.yaml
    ├── env-configmap.yaml
    ├── volume-mount-configmap.yaml
    ├── servicemonitor.yaml
    └── minio.yaml
```

---

## 8. Key Business Rules

### 8.1 Maker-Checker Rules
| Rule ID | Rule Description |
|---------|------------------|
| MC-01 | Two different officers must be assigned to each verification |
| MC-02 | Only assigned officers can approve/reject |
| MC-03 | First approval requires IN_REVIEW status |
| MC-04 | Same officer cannot approve twice |
| MC-05 | Second approval requires FIRST_APPROVED status |
| MC-06 | Same officer cannot do both first and second approval |

### 8.2 Document Upload Rules
| Rule ID | Rule Description |
|---------|------------------|
| DU-01 | Documents can only be uploaded in PENDING or RESUBMIT status |
| DU-02 | Customer can only upload to their own verification |
| DU-03 | Requestor can only upload to verifications they created |

### 8.3 Status Transition Rules
| From Status | Allowed Transitions | Actor |
|-------------|---------------------|-------|
| PENDING | IN_REVIEW | System (on officer assignment) |
| IN_REVIEW | FIRST_APPROVED, REJECTED, RESUBMIT | Officer |
| FIRST_APPROVED | APPROVED, REJECTED, RESUBMIT | Different Officer |
| RESUBMIT | IN_REVIEW | System (on re-assignment) |
| APPROVED | - (Terminal) | - |
| REJECTED | - (Terminal) | - |

---

## 9. Success Criteria

| Criteria | Measurement |
|----------|-------------|
| Verification completion rate | > 95% within SLA |
| API availability | 99.9% uptime |
| Audit trail completeness | 100% actions logged |
| Security compliance | Zero unauthorized access |
| Response time | < 500ms p95 |
