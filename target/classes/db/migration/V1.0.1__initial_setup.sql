-- =====================================================
-- KYC Document Verification System
-- Logic-Preserved, First-Script Style Schema
-- PostgreSQL
-- =====================================================

-- =====================================================
-- USERS TABLE
-- =====================================================
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    auth_profile_id VARCHAR(255) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    mobile VARCHAR(10) NOT NULL UNIQUE,
    role VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- =====================================================
-- VERIFICATION_REQUESTS TABLE
-- =====================================================
CREATE TABLE verification_requests (
    id BIGSERIAL PRIMARY KEY,

    customer_id BIGINT NOT NULL REFERENCES users(id),
    created_by_id BIGINT NOT NULL REFERENCES users(id),

    first_officer_id BIGINT REFERENCES users(id),
    second_officer_id BIGINT REFERENCES users(id),

    first_approved_by BIGINT REFERENCES users(id),
    first_approval_date TIMESTAMP,

    second_approved_by BIGINT REFERENCES users(id),
    second_approval_date TIMESTAMP,

    status VARCHAR(50) NOT NULL,
    rejection_reason TEXT,

    -- Resubmission tracking (BR-2: max 5 resubmissions per verification)
    resubmission_count INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW(),

    additional_details TEXT
);

-- Index for resubmission count reporting
CREATE INDEX IF NOT EXISTS idx_verification_requests_resubmission_count
ON verification_requests(resubmission_count)
WHERE resubmission_count > 0;

-- =====================================================
-- DOCUMENTS TABLE
-- =====================================================
CREATE TABLE documents (
    id BIGSERIAL PRIMARY KEY,

    verification_request_id BIGINT NOT NULL
        REFERENCES verification_requests(id),

    uploaded_by BIGINT NOT NULL REFERENCES users(id),

    document_name VARCHAR(255) NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    file_extension VARCHAR(50),

    folder_name VARCHAR(255),
    storage_object_name VARCHAR(255),

    -- Document metadata (for unified Document API)
    content_type VARCHAR(100),
    file_size BIGINT,

    uploaded_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =====================================================
-- VERIFICATION_COMMENTS TABLE
-- =====================================================
CREATE TABLE verification_comments (
    id BIGSERIAL PRIMARY KEY,

    verification_request_id BIGINT NOT NULL
        REFERENCES verification_requests(id),

    commented_by BIGINT NOT NULL REFERENCES users(id),
    comment_text TEXT NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- =====================================================
-- NOTIFICATIONS TABLE
-- =====================================================
CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,

    user_id BIGINT NOT NULL REFERENCES users(id),
    verification_request_id BIGINT REFERENCES verification_requests(id),

    subject VARCHAR(255),
    message TEXT NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    sent BOOLEAN DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Index for unsent notifications (for background email job)
CREATE INDEX IF NOT EXISTS idx_notifications_sent ON notifications(sent) WHERE sent = false;
CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON notifications(user_id);

-- =====================================================
-- AUDIT_LOGS TABLE
-- =====================================================
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,

    verification_request_id BIGINT NOT NULL
        REFERENCES verification_requests(id),

    action_type VARCHAR(255) NOT NULL,
    performed_by BIGINT NOT NULL REFERENCES users(id),

    previous_status VARCHAR(50),
    new_status VARCHAR(50),

    remarks TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- =====================================================
-- SEED DATA
-- =====================================================

-- Insert Users
INSERT INTO users (auth_profile_id, name, email, mobile, role, created_at, updated_at) VALUES
('admin-auth-001', 'Admin User', 'admin@kyc.com', '9900000001', 'ADMIN', NOW(), NOW()),
('requestor-auth-001', 'Verification Requestor', 'requestor@kyc.com', '9900000002', 'VERIFICATION_REQUESTOR', NOW(), NOW()),
('officer-auth-001', 'Officer One', 'officer1@kyc.com', '9900000003', 'VERIFICATION_OFFICER', NOW(), NOW()),
('officer-auth-002', 'Officer Two', 'officer2@kyc.com', '9900000004', 'VERIFICATION_OFFICER', NOW(), NOW()),
('customer-auth-001', 'Customer One', 'customer1@example.com', '9900000005', 'CUSTOMER', NOW(), NOW()),
('customer-auth-002', 'Customer Two', 'customer2@example.com', '9900000006', 'CUSTOMER', NOW(), NOW());

-- Insert Sample Verification Requests
INSERT INTO verification_requests (customer_id, created_by_id, first_officer_id, second_officer_id, status, created_at, updated_at) VALUES
(5, 2, 3, 4, 'PENDING', NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'),
(6, 2, 3, 4, 'IN_REVIEW', NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day'),
(5, 2, 3, 4, 'APPROVED', NOW() - INTERVAL '5 days', NOW() - INTERVAL '3 days'),
(6, 2, 3, 4, 'REJECTED', NOW() - INTERVAL '10 days', NOW() - INTERVAL '8 days');

-- Update rejection reason and approval details
UPDATE verification_requests SET 
    first_approved_by = 3, 
    first_approval_date = NOW() - INTERVAL '4 days',
    second_approved_by = 4,
    second_approval_date = NOW() - INTERVAL '3 days'
WHERE id = 3;

UPDATE verification_requests SET 
    rejection_reason = 'Documents are not clear. Please resubmit with higher quality scans.'
WHERE id = 4;

-- Insert Sample Documents
INSERT INTO documents (verification_request_id, uploaded_by, document_name, document_type, file_extension, folder_name, storage_object_name, content_type, file_size, uploaded_at) VALUES
(2, 6, 'aadhaar.pdf', 'AADHAAR', 'pdf', '6_2', '6_2/aadhaar.pdf', 'application/pdf', 102400, NOW() - INTERVAL '1 day'),
(2, 6, 'pan_card.jpg', 'PAN', 'jpg', '6_2', '6_2/pan_card.jpg', 'image/jpeg', 51200, NOW() - INTERVAL '1 day'),
(3, 5, 'passport.pdf', 'PASSPORT', 'pdf', '5_3', '5_3/passport.pdf', 'application/pdf', 153600, NOW() - INTERVAL '5 days'),
(4, 6, 'driving_license.jpg', 'DRIVING_LICENSE', 'jpg', '6_4', '6_4/driving_license.jpg', 'image/jpeg', 76800, NOW() - INTERVAL '10 days');

-- Insert Sample Verification Comments
INSERT INTO verification_comments (verification_request_id, commented_by, comment_text, created_at, updated_at) VALUES
(2, 3, 'Documents look good. Ready for second approval.', NOW() - INTERVAL '12 hours', NOW() - INTERVAL '12 hours'),
(3, 3, 'All documents verified successfully.', NOW() - INTERVAL '4 days', NOW() - INTERVAL '4 days'),
(3, 4, 'Second approval completed. Customer verified.', NOW() - INTERVAL '3 days', NOW() - INTERVAL '3 days'),
(4, 3, 'Documents are not clear. Please resubmit.', NOW() - INTERVAL '8 days', NOW() - INTERVAL '8 days');

-- Insert Sample Notifications
INSERT INTO notifications (user_id, verification_request_id, subject, message, is_read, sent, created_at) VALUES
(3, 1, 'Officer Assignment', 'You have been assigned as a verification officer for request #1', FALSE, FALSE, NOW() - INTERVAL '2 days'),
(4, 1, 'Officer Assignment', 'You have been assigned as a verification officer for request #1', FALSE, FALSE, NOW() - INTERVAL '2 days'),
(3, 2, 'New Document Uploaded', 'A new document has been uploaded for Verification ID: 2 by Customer ID: 6. Folder Name: 6_2. Please review the document.', TRUE, TRUE, NOW() - INTERVAL '1 day'),
(4, 2, 'New Document Uploaded', 'A new document has been uploaded for Verification ID: 2 by Customer ID: 6. Folder Name: 6_2. Please review the document.', TRUE, TRUE, NOW() - INTERVAL '1 day'),
(5, 3, 'Status Update', 'Your verification request #3 status has been updated to: APPROVED', TRUE, TRUE, NOW() - INTERVAL '3 days'),
(6, 4, 'Status Update', 'Your verification request #4 status has been updated to: REJECTED', TRUE, TRUE, NOW() - INTERVAL '8 days'),
(3, 2, 'Pending Approval', 'Verification request #2 is pending your approval', FALSE, FALSE, NOW() - INTERVAL '10 hours');

-- Insert Sample Audit Logs
INSERT INTO audit_logs (verification_request_id, action_type, performed_by, previous_status, new_status, remarks, created_at) VALUES
(1, 'CREATE', 2, NULL, 'PENDING', 'Verification request created', NOW() - INTERVAL '2 days'),
(2, 'CREATE', 2, NULL, 'PENDING', 'Verification request created', NOW() - INTERVAL '2 days'),
(2, 'DOCUMENT_UPLOAD', 6, 'PENDING', 'IN_REVIEW', 'Document uploaded by customer. Folder: 6_2. Status changed from PENDING to IN_REVIEW.', NOW() - INTERVAL '1 day'),
(3, 'CREATE', 2, NULL, 'PENDING', 'Verification request created', NOW() - INTERVAL '5 days'),
(3, 'DOCUMENT_UPLOAD', 5, 'PENDING', 'IN_REVIEW', 'Document uploaded by customer. Folder: 5_3. Status changed from PENDING to IN_REVIEW.', NOW() - INTERVAL '5 days'),
(3, 'FIRST_APPROVAL', 3, 'IN_REVIEW', 'PENDING_SECOND_APPROVAL', 'First approval completed by Officer One', NOW() - INTERVAL '4 days'),
(3, 'SECOND_APPROVAL', 4, 'PENDING_SECOND_APPROVAL', 'APPROVED', 'Second approval completed. Verification APPROVED.', NOW() - INTERVAL '3 days'),
(4, 'CREATE', 2, NULL, 'PENDING', 'Verification request created', NOW() - INTERVAL '10 days'),
(4, 'DOCUMENT_UPLOAD', 6, 'PENDING', 'IN_REVIEW', 'Document uploaded by customer. Folder: 6_4. Status changed from PENDING to IN_REVIEW.', NOW() - INTERVAL '10 days'),
(4, 'REJECT', 3, 'IN_REVIEW', 'REJECTED', 'Verification rejected due to unclear documents', NOW() - INTERVAL '8 days');
