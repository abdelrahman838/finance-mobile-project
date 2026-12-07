# Supabase Database Contract (Kotlin + Flutter)

Both the **Kotlin (Android)** app and the **Flutter (Goals)** app connect to the same Supabase project using **Supabase Auth + Row Level Security (RLS)** and shared **PostgreSQL RPC functions**.

SQL setup files are archived in [`supabase/`](./supabase/):
1. `01_schema.sql` — Tables, constraints, indexes, triggers
2. `02_rls.sql` — Per-user RLS policies
3. `03_rpc_functions.sql` — Atomic balance & goal operations
4. `04_seed_and_verify.sql` — Demo seed data (`alex@example.com` / `sarah@example.com`, password `password123`)

---

## 1. Authentication

- Both apps authenticate via **Supabase Auth** (`email` + `password`).
- On sign-up, pass `name` in user metadata (`data: {'name': fullName}`); a database trigger (`on_auth_user_created`) automatically creates the matching row in `public.profiles`.
- RLS scopes all queries to `auth.uid()`, so users only ever see and modify their own rows.

---

## 2. Tables & Columns

### `public.profiles`
| Column | Type | Notes |
|---|---|---|
| `id` | `UUID` (PK) | Matches `auth.users.id` |
| `name` | `TEXT` | User display name |
| `email` | `TEXT` (UNIQUE) | Lowercased email |
| `created_at` | `TIMESTAMPTZ` | Auto-generated |

### `public.goals`
| Column | Type | Notes |
|---|---|---|
| `goal_id` | `BIGINT` (PK) | Auto-generated |
| `user_id` | `UUID` (FK → `profiles.id`) | Required on insert (`auth.currentUser.id`) |
| `title` | `TEXT` | Required |
| `description` | `TEXT` | Default `''` |
| `target_amount` | `DOUBLE PRECISION` | Must be `> 0` |
| `current_amount` | `DOUBLE PRECISION` | Default `0`, must be `>= 0`. **Can exceed `target_amount`** (display excess label when `current_amount > target_amount`, with excess `current_amount - target_amount`). |
| `deadline` | `DATE` (nullable) | Format `YYYY-MM-DD` |
| `icon` | `TEXT` (nullable) | Icon key |
| `color` | `TEXT` (nullable) | Hex color string (e.g. `#4CAF50`) |
| `category` | `TEXT` (nullable) | Goal category label |
| `created_at` | `TIMESTAMPTZ` | Auto-generated |
| `updated_at` | `TIMESTAMPTZ` | Auto-updated via trigger |

### `public.transactions`
| Column | Type | Notes |
|---|---|---|
| `transaction_id` | `BIGINT` (PK) | Auto-generated |
| `user_id` | `UUID` (FK → `profiles.id`) | Required on insert |
| `goal_id` | `BIGINT` (nullable, FK → `goals.goal_id` `ON DELETE SET NULL`) | Links goal contributions/withdrawals; history is preserved when a goal is deleted |
| `type` | `TEXT` | `'EXPENSE'` or `'INCOME'` |
| `amount` | `DOUBLE PRECISION` | Always positive (`> 0`) |
| `category` | `TEXT` | One of: `'FOOD'`, `'TRANSPORT'`, `'BILLS'`, `'SHOPPING'`, `'FUN'`, `'HEALTH'`, `'TRAVEL'`, `'GOALS'`, `'MORE'` |
| `title` | `TEXT` | Merchant or goal event title |
| `description` | `TEXT` | Default `''` |
| `date` | `DATE` | Format `YYYY-MM-DD` |
| `time` | `TEXT` | Format `HH:mm` |
| `created_at` | `TIMESTAMPTZ` | Auto-generated |

---

## 3. Shared RPC Functions (Always Use These for Money Movement)

> **Important:** Do **not** manually update `goals.current_amount` or manually delete a goal with `DELETE`. Always call the RPC functions below so balance validation and linked `GOALS` transactions happen atomically.

### `get_user_balance()`
- **Returns:** `double` (all-time `SUM(INCOME) - SUM(EXPENSE)` for `auth.uid()`).

### `contribute_to_goal(p_goal_id, p_amount, p_date?, p_time?)`
- **Behavior:** Checks `get_user_balance() >= p_amount` (rejects with `INSUFFICIENT_BALANCE` if too low), increments `goals.current_amount` (exceeding `target_amount` is allowed), and inserts a linked `EXPENSE` transaction with `category = 'GOALS'`.
- **Returns:** Updated `goals` row.

### `withdraw_from_goal(p_goal_id, p_amount, p_date?, p_time?)`
- **Behavior:** Checks `current_amount >= p_amount` (rejects with `INSUFFICIENT_GOAL_FUNDS` if too low), decrements `goals.current_amount`, and inserts a linked `INCOME` transaction with `category = 'GOALS'`.
- **Returns:** Updated `goals` row.

### `delete_goal_with_refund(p_goal_id, p_date?, p_time?)`
- **Behavior:** If `current_amount > 0`, inserts an `INCOME` refund transaction (`category = 'GOALS'`, title `'Goal Refund: <title>'`), then deletes the goal while keeping all historical transactions (`goal_id` becomes `NULL`).
- **Returns:** `double` (the refunded amount).

### Standard Error Codes (returned in PostgREST error message)
- `NOT_AUTHENTICATED`
- `INVALID_AMOUNT`
- `GOAL_NOT_FOUND`
- `INSUFFICIENT_BALANCE`
- `INSUFFICIENT_GOAL_FUNDS`

---

## 4. Flutter (`supabase_flutter`) Quick Examples

```dart
final supabase = Supabase.instance.client;

// 1. Fetch goals
final goals = await supabase
    .from('goals')
    .select()
    .order('created_at', ascending: false);

// 2. Create a goal
await supabase.from('goals').insert({
  'user_id': supabase.auth.currentUser!.id,
  'title': 'New Laptop',
  'description': 'For graduation project',
  'target_amount': 1200.0,
  'deadline': '2027-06-01',
  'icon': 'laptop',
  'color': '#3F51B5',
  'category': 'Tech',
});

// 3. Edit a goal (metadata / target only; never edit current_amount directly)
await supabase.from('goals').update({
  'title': 'MacBook Pro',
  'target_amount': 1500.0,
}).eq('goal_id', goalId);

// 4. Contribute money to a goal (checks main balance atomically)
final updatedGoal = await supabase.rpc('contribute_to_goal', params: {
  'p_goal_id': goalId,
  'p_amount': 150.0,
});

// 5. Withdraw money from a goal
final afterWithdraw = await supabase.rpc('withdraw_from_goal', params: {
  'p_goal_id': goalId,
  'p_amount': 50.0,
});

// 6. Delete goal & refund saved money to main balance
final refundedAmount = await supabase.rpc('delete_goal_with_refund', params: {
  'p_goal_id': goalId,
});

// 7. Get main balance
final balance = await supabase.rpc('get_user_balance');
```
