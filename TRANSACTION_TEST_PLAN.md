# Transaction Test Plan — MyBill

## Purpose
Record the transaction-related checks required as the implementation grows. This is a test plan, not evidence that every scenario has been executed. Current JVM unit tests cover transaction line arithmetic and the shared payment-status calculation. Room/database and Android UI scenarios remain pending.

## Current automated coverage
- Quantity multiplied by unit price produces the expected line total.
- A zero unit price produces a zero line total.
- Multiplication overflow throws `ArithmeticException`.
- Zero received payment derives `UNPAID`.
- Payment below total derives `PARTIAL`.
- Exact total payment derives `PAID`.
- Zero-total/zero-payment bill derives `UNPAID`.
- Negative total, negative payment, and payment above total are rejected by the status helper.
- Repository and DAO use the same pure payment-status helper to reduce status-rule drift.

## Repository and database tests still required
- Creating a bill with no lines is rejected.
- Blank item name, zero/negative quantity, and negative unit price are rejected.
- Grooming and Penitipan items require a cat relation.
- A cat belonging to another customer is rejected.
- A valid bill stores header, all lines, and initial payment together.
- A failure during bill insertion leaves no partial transaction records.
- Line total and bill total mismatches are rejected.
- Sum overflow across multiple lines is rejected.
- Initial payment greater than total is rejected.
- Follow-up payment must be positive, have a method, and not exceed outstanding balance.
- Multiple follow-up payments update status correctly and preserve payment history.
- Transaction and payment queries return expected chronological order.
- Room migrations preserve existing records and relationships.

## Customer–cat master-data tests (required)
- Registering a cat without selecting or creating a customer is blocked.
- A cat can only be saved with a valid existing customer relationship (`customer_id` must not be null and must reference a real customer).
- If customer data is missing, the UI guides the operator to register the customer first; no orphan cat record is created.
- Editing cat/customer relationships cannot leave a cat detached from its customer.
- Deleting or changing a customer relationship must preserve referential integrity and follow an explicit safe policy (restrict, reassign, or archive); do not silently orphan cats.

## Business acceptance scenarios (required before release)
- One bill combines Grooming, Penitipan, and other items.
- One customer has multiple cats; each item points to the correct cat.
- Partial payment is recorded on the actual receipt date and outstanding amount remains correct.
- Historical bill snapshots do not change after future master-data price changes.
- Offline operation: transaction creation, history, and payment recording work with network disabled.
- Invalid input and rapid repeated taps do not create duplicate bills or payments.
- Refund/cancellation is blocked until Admin approval and retains an audit trail once implemented.
- Admin/Kasir access restrictions are enforced by the application logic, not just hidden UI.

## Test execution policy
- Add focused JVM unit tests for pure calculations as those calculations are implemented.
- Add Room integration tests before claiming atomicity, relationship enforcement, or migration behavior is fully verified.
- Perform Android device/UI acceptance testing before release; successful CI compilation and JVM tests alone do not establish runtime acceptance.
- Keep unresolved business rules out of tests until they are confirmed in `RULES.md` / `ROADMAP.md`.
