# Security Specification — Saku Finance Tracker

## 1. Data Invariants
1. **Strict Ownership Isolation**: Every document lives under `/users/{userId}` and carries an immutable `ownerId` strictly matching `request.auth.uid` and `{userId}`.
2. **Verified Email Gate**: All mutations (`create`, `update`, `delete`) require `request.auth != null && request.auth.token.email_verified == true`.
3. **Referential Integrity**: Creating a `Transaction` or `RecurringBill` verifies that `walletId` exists under `/users/{userId}/wallets/{walletId}` (and `toWalletId` when `type == 'transfer'`).
4. **Temporal & Immutability Integrity**: `createdAt` must equal `request.time` on creation and never change on update. `updatedAt` must equal `request.time` on both create and update. `ownerId` is immutable.
5. **Terminal State Locking**: Once a `Debt` reaches `status == 'settled'`, subsequent updates are blocked.
6. **PII Isolation**: User `email` resides solely in `/users/{userId}`, readable only by `request.auth.uid == userId`. No blanket `allow read: if isSignedIn()`.

## 2. The Dirty Dozen Adversarial Payloads
1. **Cross-User Read**: User A attempts `get /users/userB/transactions/tx1` → `PERMISSION_DENIED`.
2. **Identity Spoofing on Create**: User A writes `/users/userA/wallets/w1` with `ownerId: "userB"` → `PERMISSION_DENIED`.
3. **Shadow Field Injection**: User A adds `isAdmin: true` to `/users/userA` → `PERMISSION_DENIED`.
4. **Unverified Email Write**: User with `email_verified: false` attempts write → `PERMISSION_DENIED`.
5. **ID Poisoning**: Document ID of length 200 or containing `$` / spaces → `PERMISSION_DENIED`.
6. **Negative Transaction Amount**: `Transaction` with `amount: -50000` → `PERMISSION_DENIED`.
7. **Orphaned Wallet Reference**: `Transaction` referencing nonexistent `walletId: "ghost"` → `PERMISSION_DENIED`.
8. **Client Timestamp Forgery**: `create` with `createdAt: Timestamp(2020-01-01)` → `PERMISSION_DENIED`.
9. **Immutable Field Mutation**: `update` changing `ownerId` or `createdAt` → `PERMISSION_DENIED`.
10. **Terminal State Bypass**: `update` on a `Debt` where `existing().status == 'settled'` → `PERMISSION_DENIED`.
11. **Value Poisoning on Array**: `Transaction.tags` with 25 items or non-string first element → `PERMISSION_DENIED`.
12. **Blanket List Query**: User A runs `list /users/userB/transactions` → `PERMISSION_DENIED`.
