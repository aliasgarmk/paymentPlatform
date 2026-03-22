CREATE TABLE transactions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_account_id   UUID NOT NULL,
    target_account_id   UUID NOT NULL,
    amount              DECIMAL(18, 4) NOT NULL,
    currency            VARCHAR(3) NOT NULL DEFAULT 'USD',
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    failure_reason      VARCHAR(255),
    idempotency_hash    VARCHAR(64) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    settled_at          TIMESTAMPTZ,

    CONSTRAINT chk_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_status CHECK (status IN ('PENDING', 'SETTLED', 'FAILED', 'UNDER_REVIEW')),
    CONSTRAINT uq_idempotency_hash UNIQUE (idempotency_hash)
);

CREATE INDEX idx_txn_source_account ON transactions(source_account_id);
CREATE INDEX idx_txn_target_account ON transactions(target_account_id);
CREATE INDEX idx_txn_status ON transactions(status);
CREATE INDEX idx_txn_created_at ON transactions(created_at);
CREATE INDEX idx_txn_settled_at ON transactions(settled_at) WHERE settled_at IS NOT NULL;
