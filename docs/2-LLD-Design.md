# KYC Document Verification System - LLD (Low-Level Design)

## 1. Design Patterns Used

### 1.1 Design Pattern Summary

| Pattern | Usage | Implementation |
|---------|-------|----------------|
| **Repository Pattern** | Data access abstraction | `UserRepository`, `VerificationRequestRepository`, etc. |
| **Service Layer Pattern** | Business logic encapsulation | `VerificationService`, `DocumentService`, etc. |
| **DTO Pattern** | Data transfer between layers | `CreateVerificationRequestDTO`, `ApiResponse<T>` |
| **Builder Pattern** | Object construction | Lombok `@Builder` on entities |
| **Template Method (Async)** | Async processing | `CompletableFuture<T>` with `@Async` |
| **Strategy Pattern** | Exception handling | `GlobalExceptionHandler` with multiple handlers |
| **Dependency Injection** | Loose coupling | Spring `@RequiredArgsConstructor` |
| **Singleton Pattern** | Service instances | Spring-managed beans |
| **State Machine Pattern** | Verification workflow | `VerificationStatus` enum transitions |

---

## 2. Package Structure & Class Details

### 2.1 Package Diagram

```
com.yourcompany.kyc.document
├── ZeaOpcB05KycRaghavApplication.java     # Main Spring Boot entry point
│
├── config/
│   ├── AsyncConfig.java                    # Thread pool configuration
│   ├── MinioConfig.java                    # MinIO client bean
│   ├── MinioProperties.java                # MinIO configuration properties
│   ├── DataLoader.java                     # Initial data seeding
│   └── RequestLoggingFilter.java           # HTTP request logging
│
├── controller/
│   ├── CustomerController.java             # Customer-facing APIs
│   ├── VerificationRequestorController.java # Requestor APIs
│   ├── VerificationOfficerController.java  # Officer APIs
│   ├── AdminController.java                # Admin APIs
│   ├── DocumentController.java             # Document management
│   └── HelloWorldController.java           # Health check
│
├── dto/
│   ├── ApiResponse.java                    # Generic API response wrapper
│   ├── CreateVerificationRequestDTO.java   # Create request payload
│   ├── AssignOfficersDTO.java              # Officer assignment payload
│   ├── ApprovalRequestDTO.java             # Approval/rejection payload
│   ├── VerificationRequestResponseDTO.java # Response DTO
│   ├── ApprovalChainDTO.java               # Approval chain response
│   ├── DocumentResponseDTO.java            # Document response
│   └── UserDTO.java                        # User creation/update
│
├── entity/
│   ├── User.java                           # User entity
│   ├── VerificationRequest.java            # Core verification entity
│   ├── Document.java                       # Document metadata
│   ├── VerificationComment.java            # Comments on verification
│   ├── Notification.java                   # User notifications
│   └── AuditLog.java                       # Immutable audit trail
│
├── enums/
│   ├── Role.java                           # User roles
│   ├── VerificationStatus.java             # Workflow states
│   └── DocumentType.java                   # Supported document types
│
├── exception/
│   ├── GlobalExceptionHandler.java         # Central exception handling
│   ├── NotFoundException.java              # 404 errors
│   ├── ValidationException.java            # 400 errors
│   ├── ConflictException.java              # 409 errors
│   └── AuthorizationException.java         # 403 errors
│
├── repository/
│   ├── UserRepository.java                 # User data access
│   ├── VerificationRequestRepository.java  # Verification queries
│   ├── DocumentRepository.java             # Document data access
│   ├── VerificationCommentRepository.java  # Comment data access
│   ├── NotificationRepository.java         # Notification data access
│   └── AuditLogRepository.java             # Audit log queries
│
└── service/
    ├── VerificationService.java            # Verification interface
    ├── DocumentService.java                # Document interface
    ├── UserService.java                    # User interface
    ├── NotificationService.java            # Notification interface
    ├── AuditLogService.java                # Audit interface
    ├── MinioService.java                   # MinIO interface
    └── impl/
        ├── VerificationServiceImpl.java    # Core business logic
        ├── DocumentServiceImpl.java        # Document operations
        ├── UserServiceImpl.java            # User operations
        ├── NotificationServiceImpl.java    # Notification operations
        ├── AuditLogServiceImpl.java        # Audit operations
        └── MinioServiceImpl.java           # MinIO operations
```

---

## 3. Entity-Relationship Diagram

### 3.1 ER Diagram (Crow's Foot Notation)

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                              ENTITY RELATIONSHIP DIAGRAM                         │
└─────────────────────────────────────────────────────────────────────────────────┘

    ┌─────────────────────────────────────┐
    │              USERS                  │
    ├─────────────────────────────────────┤
    │ PK  id              BIGSERIAL       │
    │     auth_profile_id VARCHAR(255) UK │
    │     name            VARCHAR(100)    │
    │     email           VARCHAR(255) UK │
    │     mobile          VARCHAR(10) UK  │
    │     role            VARCHAR(50)     │
    │     created_at      TIMESTAMP       │
    │     updated_at      TIMESTAMP       │
    └──────────────┬──────────────────────┘
                   │
     ┌─────────────┼─────────────┬─────────────┬─────────────┬─────────────┐
     │             │             │             │             │             │
     │ 1           │ 1           │ 0..1        │ 0..1        │ 0..1        │
     │             │             │             │             │             │
     ▼ N           ▼ N           ▼ N           ▼ N           ▼ N           │
┌────┴────────────────────────────────────────────────────────────────────┴──┐
│                        VERIFICATION_REQUESTS                               │
├───────────────────────────────────────────────────────────────────────────┤
│ PK  id                    BIGSERIAL                                        │
│ FK  customer_id           BIGINT NOT NULL  → users.id                      │
│ FK  created_by_id         BIGINT NOT NULL  → users.id                      │
│ FK  first_officer_id      BIGINT           → users.id                      │
│ FK  second_officer_id     BIGINT           → users.id                      │
│ FK  first_approved_by     BIGINT           → users.id                      │
│     first_approval_date   TIMESTAMP                                        │
│ FK  second_approved_by    BIGINT           → users.id                      │
│     second_approval_date  TIMESTAMP                                        │
│     status                VARCHAR(50) NOT NULL                             │
│     rejection_reason      TEXT                                             │
│     additional_details    TEXT                                             │
│     created_at            TIMESTAMP NOT NULL                               │
│     updated_at            TIMESTAMP                                        │
└─────────────────────────────────────────────────────────────────┬─────────┘
                                                                   │
         ┌─────────────────────────┬───────────────────────────────┤
         │                         │                               │
         │ 1                       │ 1                             │ 1
         │                         │                               │
         ▼ N                       ▼ N                             ▼ N
    ┌────────────────────┐   ┌──────────────────────┐   ┌─────────────────────┐
    │     DOCUMENTS      │   │ VERIFICATION_COMMENTS│   │    NOTIFICATIONS    │
    ├────────────────────┤   ├──────────────────────┤   ├─────────────────────┤
    │PK id         BIGSER│   │PK id          BIGSER │   │PK id         BIGSER │
    │FK verification_    │   │FK verification_      │   │FK user_id    BIGINT │
    │   request_id BIGINT│   │   request_id  BIGINT │   │FK verification_     │
    │FK uploaded_by      │   │FK commented_by       │   │   request_id BIGINT │
    │             BIGINT │   │              BIGINT  │   │   message      TEXT │
    │   document_name    │   │   comment_text  TEXT │   │   is_read  BOOLEAN  │
    │           VARCHAR  │   │   created_at TIMEST  │   │   created_at TIMEST │
    │   document_type    │   │   updated_at TIMEST  │   └─────────────────────┘
    │           VARCHAR  │   └──────────────────────┘
    │   file_extension   │
    │           VARCHAR  │         ┌─────────────────────┐
    │   folder_name      │         │     AUDIT_LOGS      │
    │           VARCHAR  │         ├─────────────────────┤
    │   storage_object_  │         │PK id         BIGSER │
    │   name    VARCHAR  │         │FK verification_     │
    │   uploaded_at      │         │   request_id BIGINT │
    │          TIMESTAMP │         │   action_type       │
    └────────────────────┘         │           VARCHAR   │
                                   │FK performed_by      │
                                   │             BIGINT  │
                                   │   previous_status   │
                                   │           VARCHAR   │
                                   │   new_status        │
                                   │           VARCHAR   │
                                   │   remarks      TEXT │
                                   │   created_at TIMEST │
                                   └─────────────────────┘
```

### 3.2 Relationship Summary

| Parent Table | Child Table | Relationship | FK Column |
|--------------|-------------|--------------|-----------|
| users | verification_requests | 1:N | customer_id |
| users | verification_requests | 1:N | created_by_id |
| users | verification_requests | 1:N | first_officer_id |
| users | verification_requests | 1:N | second_officer_id |
| users | verification_requests | 1:N | first_approved_by |
| users | verification_requests | 1:N | second_approved_by |
| verification_requests | documents | 1:N | verification_request_id |
| users | documents | 1:N | uploaded_by |
| verification_requests | verification_comments | 1:N | verification_request_id |
| users | verification_comments | 1:N | commented_by |
| verification_requests | notifications | 1:N | verification_request_id |
| users | notifications | 1:N | user_id |
| verification_requests | audit_logs | 1:N | verification_request_id |
| users | audit_logs | 1:N | performed_by |

---

## 4. Database Schema Design

### 4.1 Table: users

```sql
CREATE TABLE users (
    id                BIGSERIAL PRIMARY KEY,
    auth_profile_id   VARCHAR(255) NOT NULL UNIQUE,  -- External auth system ID
    name              VARCHAR(100) NOT NULL,
    email             VARCHAR(255) NOT NULL UNIQUE,
    mobile            VARCHAR(10) NOT NULL UNIQUE,   -- Indian mobile format
    role              VARCHAR(50) NOT NULL,          -- CUSTOMER, VERIFICATION_OFFICER, etc.
    created_at        TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP DEFAULT NOW()
);
```

**Indexes:**
- PRIMARY KEY on `id`
- UNIQUE on `auth_profile_id`, `email`, `mobile`

**Constraints:**
- `role` must be one of: CUSTOMER, VERIFICATION_OFFICER, VERIFICATION_REQUESTOR, ADMIN

### 4.2 Table: verification_requests

```sql
CREATE TABLE verification_requests (
    id                    BIGSERIAL PRIMARY KEY,
    customer_id           BIGINT NOT NULL REFERENCES users(id),
    created_by_id         BIGINT NOT NULL REFERENCES users(id),
    first_officer_id      BIGINT REFERENCES users(id),      -- Maker
    second_officer_id     BIGINT REFERENCES users(id),      -- Checker
    first_approved_by     BIGINT REFERENCES users(id),
    first_approval_date   TIMESTAMP,
    second_approved_by    BIGINT REFERENCES users(id),
    second_approval_date  TIMESTAMP,
    status                VARCHAR(50) NOT NULL,             -- State machine
    rejection_reason      TEXT,
    additional_details    TEXT,
    created_at            TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMP DEFAULT NOW()
);
```

**Business Constraints (Application Level):**
- `first_officer_id != second_officer_id`
- `first_approved_by != second_approved_by`
- `created_by_id` must have role VERIFICATION_REQUESTOR or ADMIN

### 4.3 Table: documents

```sql
CREATE TABLE documents (
    id                       BIGSERIAL PRIMARY KEY,
    verification_request_id  BIGINT NOT NULL REFERENCES verification_requests(id),
    uploaded_by              BIGINT NOT NULL REFERENCES users(id),
    document_name            VARCHAR(255) NOT NULL,
    document_type            VARCHAR(50) NOT NULL,   -- AADHAAR, PAN, PASSPORT, etc.
    file_extension           VARCHAR(50),
    folder_name              VARCHAR(255),           -- customerId_verificationId
    storage_object_name      VARCHAR(255),           -- MinIO object key
    uploaded_at              TIMESTAMP NOT NULL DEFAULT NOW()
);
```

**Storage Pattern:**
- Folder: `{customerId}_{verificationId}/`
- Object: `{customerId}_{verificationId}/{filename}`

### 4.4 Table: verification_comments

```sql
CREATE TABLE verification_comments (
    id                       BIGSERIAL PRIMARY KEY,
    verification_request_id  BIGINT NOT NULL REFERENCES verification_requests(id),
    commented_by             BIGINT NOT NULL REFERENCES users(id),
    comment_text             TEXT NOT NULL,
    created_at               TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMP DEFAULT NOW()
);
```

### 4.5 Table: notifications

```sql
CREATE TABLE notifications (
    id                       BIGSERIAL PRIMARY KEY,
    user_id                  BIGINT NOT NULL REFERENCES users(id),
    verification_request_id  BIGINT REFERENCES verification_requests(id),
    message                  TEXT NOT NULL,
    is_read                  BOOLEAN DEFAULT FALSE,
    created_at               TIMESTAMP NOT NULL DEFAULT NOW()
);
```

### 4.6 Table: audit_logs

```sql
CREATE TABLE audit_logs (
    id                       BIGSERIAL PRIMARY KEY,
    verification_request_id  BIGINT NOT NULL REFERENCES verification_requests(id),
    action_type              VARCHAR(255) NOT NULL,  -- CREATE, FIRST_APPROVAL, etc.
    performed_by             BIGINT NOT NULL REFERENCES users(id),
    previous_status          VARCHAR(50),
    new_status               VARCHAR(50),
    remarks                  TEXT,
    created_at               TIMESTAMP NOT NULL DEFAULT NOW()
);
```

**Immutability:** All columns have `updatable = false` in JPA mapping.

---

## 5. Role-Specific Actions Matrix

### 5.1 Permission Matrix

| Action | CUSTOMER | VERIFICATION_REQUESTOR | VERIFICATION_OFFICER | ADMIN |
|--------|:--------:|:---------------------:|:--------------------:|:-----:|
| View own verifications | ✅ | ✅ (created by them) | ✅ (assigned to them) | ✅ |
| Create verification | ❌ | ✅ | ❌ | ✅ |
| Assign officers | ❌ | ✅ | ❌ | ✅ |
| Upload documents (own) | ✅ | ❌ | ❌ | ❌ |
| Upload documents (for customer) | ❌ | ✅ | ❌ | ✅ |
| First approval | ❌ | ❌ | ✅ | ✅ |
| Second approval | ❌ | ❌ | ✅ | ✅ |
| Reject verification | ❌ | ❌ | ✅ | ✅ |
| Request resubmission | ❌ | ❌ | ✅ | ✅ |
| Add comments | ❌ | ❌ | ✅ | ✅ |
| View notifications | ✅ | ✅ | ✅ | ✅ |
| Manage users | ❌ | ❌ | ❌ | ✅ |
| View audit logs | ❌ | ❌ | ❌ | ✅ |

### 5.2 Role-Based API Access

```java
// CUSTOMER APIs
GET  /api/v1/customer/verifications              // Own verifications
GET  /api/v1/customer/verification/{id}          // Own verification details
POST /api/v1/documents/customer/upload           // Upload own documents

// VERIFICATION_REQUESTOR APIs
POST /api/v1/requestor/verification              // Create verification
PUT  /api/v1/requestor/verification/{id}/assign-officers
GET  /api/v1/requestor/verifications             // All created verifications
POST /api/v1/documents/requestor/upload          // Upload for customer

// VERIFICATION_OFFICER APIs
GET  /api/v1/officer/pending-reviews             // Assigned pending reviews
POST /api/v1/officer/verification/{id}/first-approval
POST /api/v1/officer/verification/{id}/second-approval
POST /api/v1/officer/verification/{id}/reject
POST /api/v1/officer/verification/{id}/request-resubmission

// ADMIN APIs
POST /api/v1/admin/users                         // Create user
GET  /api/v1/admin/users                         // List all users
GET  /api/v1/admin/audit-logs                    // View audit logs
```

---

## 6. Workflow Sequence Diagrams

### 6.1 Create Verification Request Flow

```
┌─────────┐          ┌────────────┐          ┌─────────────┐          ┌────────────┐
│Requestor│          │ Controller │          │   Service   │          │ Repository │
└────┬────┘          └─────┬──────┘          └──────┬──────┘          └─────┬──────┘
     │                     │                        │                       │
     │ POST /verification  │                        │                       │
     │────────────────────>│                        │                       │
     │                     │                        │                       │
     │                     │ createVerificationReq()│                       │
     │                     │───────────────────────>│                       │
     │                     │                        │                       │
     │                     │                        │ findById(requestorId) │
     │                     │                        │──────────────────────>│
     │                     │                        │<──────────────────────│
     │                     │                        │                       │
     │                     │                        │ Validate Role         │
     │                     │                        │ (REQUESTOR/ADMIN)     │
     │                     │                        │                       │
     │                     │                        │ findById(customerId)  │
     │                     │                        │──────────────────────>│
     │                     │                        │<──────────────────────│
     │                     │                        │                       │
     │                     │                        │ Validate CUSTOMER role│
     │                     │                        │                       │
     │                     │                        │ [If officers provided]│
     │                     │                        │ Validate officers     │
     │                     │                        │ officer1 != officer2  │
     │                     │                        │                       │
     │                     │                        │ save(verificationReq) │
     │                     │                        │──────────────────────>│
     │                     │                        │<──────────────────────│
     │                     │                        │                       │
     │                     │                        │ auditLogService.log() │
     │                     │                        │                       │
     │                     │                        │ notificationService() │
     │                     │                        │                       │
     │                     │<───────────────────────│                       │
     │<────────────────────│                        │                       │
     │   ApiResponse<VR>   │                        │                       │
```

### 6.2 Maker-Checker Approval Flow

```
┌─────────┐      ┌─────────┐      ┌────────────┐      ┌─────────────┐      ┌────────┐
│Officer 1│      │Officer 2│      │ Controller │      │   Service   │      │   DB   │
│ (Maker) │      │(Checker)│      │            │      │             │      │        │
└────┬────┘      └────┬────┘      └─────┬──────┘      └──────┬──────┘      └───┬────┘
     │                │                 │                    │                 │
     │ First Approval │                 │                    │                 │
     │───────────────────────────────-->│                    │                 │
     │                │                 │ firstApproval()    │                 │
     │                │                 │───────────────────>│                 │
     │                │                 │                    │                 │
     │                │                 │                    │ Validate:       │
     │                │                 │                    │ - Officer role  │
     │                │                 │                    │ - Is assigned   │
     │                │                 │                    │ - Status=IN_REV │
     │                │                 │                    │ - Not reviewed  │
     │                │                 │                    │                 │
     │                │                 │                    │ Update:         │
     │                │                 │                    │ - firstApprovedBy
     │                │                 │                    │ - status=FIRST_ │
     │                │                 │                    │   APPROVED      │
     │                │                 │                    │────────────────>│
     │                │                 │                    │<────────────────│
     │                │                 │                    │                 │
     │                │                 │                    │ Audit + Notify  │
     │                │                 │                    │ Officer 2       │
     │<───────────────────────────────────────────────────────────────────────│
     │                │                 │                    │                 │
     │                │ Second Approval │                    │                 │
     │                │────────────────>│                    │                 │
     │                │                 │ secondApproval()   │                 │
     │                │                 │───────────────────>│                 │
     │                │                 │                    │                 │
     │                │                 │                    │ Validate:       │
     │                │                 │                    │ - Officer role  │
     │                │                 │                    │ - Is assigned   │
     │                │                 │                    │ - Status=FIRST_ │
     │                │                 │                    │   APPROVED      │
     │                │                 │                    │ - Different     │
     │                │                 │                    │   from Officer 1│
     │                │                 │                    │                 │
     │                │                 │                    │ Update:         │
     │                │                 │                    │ - secondApproved│
     │                │                 │                    │ - status=       │
     │                │                 │                    │   APPROVED      │
     │                │                 │                    │────────────────>│
     │                │                 │                    │<────────────────│
     │                │                 │                    │                 │
     │                │                 │                    │ Audit + Notify  │
     │                │                 │                    │ Customer        │
     │                │<────────────────────────────────────────────────────────
```

### 6.3 Document Upload Flow

```
┌────────┐          ┌────────────┐          ┌─────────────┐          ┌───────┐
│Customer│          │ Controller │          │DocumentServ │          │ MinIO │
└───┬────┘          └─────┬──────┘          └──────┬──────┘          └───┬───┘
    │                     │                        │                     │
    │ POST /upload        │                        │                     │
    │ (multipart/form)    │                        │                     │
    │────────────────────>│                        │                     │
    │                     │                        │                     │
    │                     │ uploadDocuments()      │                     │
    │                     │───────────────────────>│                     │
    │                     │                        │                     │
    │                     │                        │ Validate:           │
    │                     │                        │ - Customer exists   │
    │                     │                        │ - Verification exists
    │                     │                        │ - Customer owns VR  │
    │                     │                        │ - Status PENDING/   │
    │                     │                        │   RESUBMIT          │
    │                     │                        │                     │
    │                     │                        │ For each file:      │
    │                     │                        │                     │
    │                     │                        │ uploadFile()        │
    │                     │                        │────────────────────>│
    │                     │                        │<────────────────────│
    │                     │                        │                     │
    │                     │                        │ Save Document       │
    │                     │                        │ metadata to DB      │
    │                     │                        │                     │
    │                     │<───────────────────────│                     │
    │<────────────────────│                        │                     │
    │ ApiResponse<List>   │                        │                     │
```

---

## 7. Async Processing Design

### 7.1 Thread Pool Configuration

```java
@Configuration
public class AsyncConfig implements AsyncConfigurer {
    
    @Bean(name = {"taskExecutor", "asyncExecutor"})
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);          // Min threads
        executor.setMaxPoolSize(20);          // Max threads
        executor.setQueueCapacity(100);       // Queue before rejection
        executor.setThreadNamePrefix("KYC-Async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.setRejectedExecutionHandler((r, e) -> 
            log.warn("Task rejected - queue full"));
        return executor;
    }
}
```

### 7.2 Async Service Pattern

```java
@Service
@Transactional
public class VerificationServiceImpl {
    
    @Async("asyncExecutor")
    public CompletableFuture<VerificationRequest> createVerificationRequest(...) {
        // Business logic
        return CompletableFuture.completedFuture(result);
    }
}
```

### 7.3 Controller Async Handling

```java
@PostMapping("/verification")
public CompletableFuture<ResponseEntity<ApiResponse<DTO>>> create(...) {
    return service.createVerificationRequest(dto, requestorId)
            .thenApply(request -> ResponseEntity.ok(
                ApiResponse.success(toDTO(request))));
}
```

---

## 8. Exception Handling Strategy

### 8.1 Exception Hierarchy

```
RuntimeException
├── NotFoundException (404)      - Resource not found
├── ValidationException (400)    - Input validation failed
├── ConflictException (409)      - Business rule violation
└── AuthorizationException (403) - Permission denied
```

### 8.2 Global Exception Handler

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NotFoundException ex) {
        return ResponseEntity.status(NOT_FOUND)
                .body(ApiResponse.error("❌ " + ex.getMessage()));
    }
    
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException ex) {
        return ResponseEntity.status(CONFLICT)
                .body(ApiResponse.error("⚠️ " + ex.getMessage()));
    }
    
    @ExceptionHandler(AuthorizationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuth(AuthorizationException ex) {
        return ResponseEntity.status(FORBIDDEN)
                .body(ApiResponse.error("🔒 " + ex.getMessage()));
    }
}
```

---

## 9. MinIO Integration Design

### 9.1 Storage Structure

```
kyc-documents/                    # Bucket
├── 1_1/                          # customerId_verificationId
│   ├── aadhaar.pdf
│   └── pan.jpg
├── 1_2/
│   └── passport.pdf
└── 2_1/
    ├── voter_id.pdf
    └── driving_license.jpg
```

### 9.2 MinIO Service Implementation

```java
@Service
public class MinioServiceImpl implements MinioService {
    
    @PostConstruct
    public void init() {
        if (!isTestProfile()) {
            ensureBucketExists();
        }
    }
    
    public String uploadFile(MultipartFile file, String objectName) {
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );
        return getFileUrl(objectName);
    }
    
    public InputStream downloadFile(String objectName) {
        return minioClient.getObject(
            GetObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .build()
        );
    }
}
```

---

## 10. Audit Trail Design

### 10.1 Audit Log Actions

| Action Type | Trigger | Logged Data |
|-------------|---------|-------------|
| CREATE | New verification | Request details |
| ASSIGN_OFFICERS | Officers assigned | Officer names |
| FIRST_APPROVAL | First approval | Approver, comments |
| SECOND_APPROVAL | Final approval | Approver, comments |
| REJECTION | Rejection | Reason required |
| RESUBMIT_REQUEST | Resubmission needed | Reason required |

### 10.2 Audit Log Immutability

```java
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    
    @Column(updatable = false)  // Immutable
    private String actionType;
    
    @Column(updatable = false)
    private String remarks;
    
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
```

---

## 11. API Response Design

### 11.1 Generic Response Wrapper

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;
    
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
```

### 11.2 Response Examples

**Success Response:**
```json
{
    "success": true,
    "message": null,
    "data": { ... },
    "timestamp": "2026-01-08T10:30:00"
}
```

**Error Response:**
```json
{
    "success": false,
    "message": "❌ Verification request not found with ID: 999",
    "data": null,
    "timestamp": "2026-01-08T10:30:00"
}
```
