# Vacation Management System - MVP Specification
## AI Hackathon 2026 - Developer Handoff Document

---

## Executive Summary

A Vacation Management System for Hungarian companies that automatically calculates vacation entitlements according to Hungarian labor law, provides calendar-based vacation planning, and includes admin approval workflows. The system must handle age-based entitlements, dependent children bonuses, quarterly pro-rating, and multiple vacation types.

---

## Table of Contents

1. [Tech Stack](#tech-stack)
2. [Vacation Day Calculation Rules](#vacation-day-calculation-rules)
3. [Vacation Types](#vacation-types)
4. [Authentication & User Management](#authentication--user-management)
5. [User Profile & Onboarding](#user-profile--onboarding)
6. [Sidebar Dashboard](#sidebar-dashboard)
7. [Calendar Interface](#calendar-interface)
8. [Vacation Entry Creation & Validation](#vacation-entry-creation--validation)
9. [Approval Workflow](#approval-workflow)
10. [Admin Features](#admin-features)
11. [Public Holidays](#public-holidays)
12. [Email Notifications](#email-notifications)
13. [Database Schema Guidance](#database-schema-guidance)
14. [Business Rules Reference](#business-rules-reference)
15. [Out of Scope (MVP)](#out-of-scope-mvp)

---

## Tech Stack

### Backend
- **Framework**: Spring Boot 3.x with Java 17+
- **Database**: PostgreSQL 15
- **Containerization**: Docker
- **Migration Tool**: Liquibase
- **Testing**: JUnit 5, TestContainers

### Frontend
- **Framework**: React 18 + TypeScript
- **Build Tool**: Vite
- **Routing**: React Router v6
- **HTTP Client**: Axios
- **Styling**: Bootstrap 5 + custom SCSS
- **State Management**: React Context (Auth and Toast)

### Storage
- **S3 Bucket**: `ai-hackaton-2026`
- Credentials provided separately
- Use unique filenames to avoid conflicts

---

## Vacation Day Calculation Rules

### Formula
```
Total Annual Entitlement = Age-Based Days + Child-Based Bonuses + Admin Extra Days
```

### 1. Age-Based Entitlement

Calculated based on user's age on **January 1st** of each year:

| Age Range | Vacation Days |
|-----------|--------------|
| Under 25 | 20 days |
| 25-27 | 21 days |
| 28-29 | 22 days |
| 30-31 | 23 days |
| 32-33 | 24 days |
| 34-35 | 25 days |
| 36-37 | 26 days |
| 38-39 | 27 days |
| 40-41 | 28 days |
| 42-43 | 29 days |
| 45+ | 30 days |

**Implementation Notes:**
- Age is derived from birth year: `current_year - birth_year`
- Recalculate automatically every January 1st
- Use age brackets for calculation logic

### 2. Child-Based Bonuses (Additive)

These add to the age-based entitlement:

| Condition | Additional Days |
|-----------|----------------|
| 1 child | +2 days |
| 2 children | +4 days |
| 3+ children | +7 days |
| Per child with disability | +2 days each |

**Example Calculations:**
- Employee age 35 with 2 children (none disabled): 25 + 4 = **29 days**
- Employee age 28 with 1 child with disability: 22 + 2 + 2 = **26 days**
- Employee age 46 with 3+ children, 1 disabled: 30 + 7 + 2 = **39 days**

### 3. Quarterly Pro-Rating for Mid-Year Starts

Based on "First work day of current year" field:

| Start Quarter | Pro-Rating Percentage | Formula |
|--------------|----------------------|---------|
| Q1 (Jan-Mar) | 100% | Full entitlement |
| Q2 (Apr-Jun) | 75% | Entitlement × 0.75 |
| Q3 (Jul-Sep) | 50% | Entitlement × 0.50 |
| Q4 (Oct-Dec) | 25% | Entitlement × 0.25 |

**Rounding**: Round to nearest whole number (standard rounding: 0.5 and above rounds up)

**Example:**
- New employee starts June 15, 2026 (Q2)
- Age 30 (23 days) + 1 child (+2 days) = 25 days base entitlement
- Pro-rated: 25 × 0.75 = **18.75 → 19 days** for 2026

### 4. Admin Extra Days

- Admins can manually add extra vacation days for specific users
- Applied to a **specific year only**
- Requires a **notes field** for context (e.g., "Compensation for weekend work")
- Does **NOT carry over** to next year
- Displays **separately** from auto-calculated entitlement in admin views

### 5. Yearly Reset Logic

**On January 1st, automatically:**
1. Recalculate age-based entitlement (user's new age)
2. Apply child-based bonuses (from current profile)
3. Remove previous year's admin extra days
4. Reset all usage counters to 0
5. **NO carryover** of unused vacation days from previous year

---

## Vacation Types

The system supports three types of leave:

| Type | Counts Against Entitlement | Annual Limit | Payment | Notes |
|------|---------------------------|--------------|---------|-------|
| **Vacation** | ✅ Yes | Age/dependent-based | 100% of salary | Standard paid vacation |
| **Sick Leave** | ✅ Yes | 15 days employer-paid* | 70% for first 15 days | Then social security coverage |
| **Sick Day** | ❌ No | 4 days | 100% of salary | Company bonus, emergency absence |

### Important Notes:

**Sick Leave:**
- Theoretically unlimited, but only first 15 days paid by employer at 70%
- After 15 days, Hungarian social security takes over
- **DOES count against vacation entitlement**
- Requires admin approval like vacation

**Sick Day:**
- Company bonus benefit
- Max **4 days per calendar year**
- **Does NOT count against vacation entitlement**
- Separate counter needed
- Still requires admin approval

### Tracking Requirements:

Maintain separate counters per user per year:
- Sick Leave days used (employer-paid, max 15)
- Sick Day uses (max 4)
- Regular Vacation days used

---

## Authentication & User Management

### User Invitation Flow

1. **Admin creates user** in system
   - Enters: name, email, assigns role (User/Admin)
   - System generates unique invitation token

2. **System sends invitation email**
   - Contains link: `https://your-app.com/set-password?token={token}`
   - Token expires in **5 days**
   - Email template should be professional, include company branding

3. **User clicks link and sets password**
   - Token validated (not expired, not used)
   - User sets password (minimum requirements below)
   - Password stored securely (bcrypt/argon2)

4. **First login redirect**
   - User automatically redirected to **Profile onboarding page**
   - All other routes blocked until profile complete
   - Cannot access Home, Admin, or any feature

### Password Requirements

**Minimum Requirements:**
- At least 8 characters
- At least 1 uppercase letter
- At least 1 lowercase letter
- At least 1 number
- At least 1 special character

### Password Reset Flow

1. User clicks "Forgot Password" on login page
2. Enters email address
3. System sends password reset email
4. Email contains link with reset token
5. **Token expires in 24 hours** (suggested)
6. User sets new password
7. Old password invalidated

### User States

| State | Can Login | Visible in System | Data Preserved |
|-------|-----------|------------------|----------------|
| **Active** | ✅ Yes | ✅ Yes | ✅ Yes |
| **Disabled** | ❌ No | ✅ Yes (admins) | ✅ Yes |
| **Pending Invitation** | ❌ No | ✅ Yes (admins) | ✅ Yes |

**No hard delete** - all user data must be preserved for historical reporting and compliance.

### Role-Based Access Control

| Feature | Regular User | Admin User |
|---------|--------------|------------|
| View own vacation | ✅ | ✅ |
| Create vacation request | ✅ | ✅ |
| Edit own future vacation | ✅ | ✅ |
| View others' vacation (limited) | ✅ | ✅ |
| Approve/reject requests | ❌ | ✅ |
| Manage users | ❌ | ✅ |
| Configure holidays | ❌ | ✅ |
| View all user profiles | ❌ | ✅ |
| Add extra vacation days | ❌ | ✅ |

---

## User Profile & Onboarding

### Onboarding Flow (First-Time Login)

Upon first login, users **must** complete their profile before accessing any other feature.

**Required Fields:**

1. **Birth Year**
   - Dropdown or input field
   - Range: 1940 - (current year - 18)
   - Used for age calculation and vacation entitlement

2. **First Work Day of Current Year**
   - Date picker
   - If employee started before current year: January 1st of current year
   - If started mid-year: actual start date
   - Used for quarterly pro-rating

3. **Number of Dependent Children**
   - Dropdown: 0, 1, 2, 3+
   - Used for child bonus calculation

4. **Number of Dependent Children with Disabilities**
   - Dropdown: 0, 1, 2, 3+
   - Must be ≤ number of dependent children (validation)
   - Used for disability child bonus

5. **Personal Disability Status**
   - Radio buttons: Yes / No
   - For legal compliance tracking
   - (Note: No additional vacation days in current Hungarian law for personal disability)

6. **Work Location Type**
   - Radio buttons: 
     - Standard Office
     - Hazardous Conditions (mines, etc.)
   - For legal compliance tracking
   - (Note: No additional vacation days specified for hazardous work in current law)

### Profile Display (After Onboarding)

**Read-Only Fields:**
- Display Name (from user account)
- Email Address (from user account)

**Editable Fields:**
- All onboarding fields above
- Password (via "Change Password" button)

**Additional Features:**
- "Change Password" functionality
- Shows current vacation entitlement calculation summary:
  ```
  Your 2026 Vacation Entitlement:
  - Age-based (35 years old): 25 days
  - Children (2): +4 days
  - Total: 29 days
  ```

### Admin Profile Management

Admins can:
- Edit **any user's** profile data
- View calculation breakdown for each user
- Add/remove admin extra vacation days with notes
- Cannot change: display name, email (require separate user management)

---

## Sidebar Dashboard

The sidebar is **always visible** on all pages (except login/password reset).

### Display Components

```
=================================
VACATION MANAGEMENT SYSTEM
=================================

2026 Vacation Entitlement
─────────────────────────
Maximum: 29 days

Days Used:
  Approved: 12 days
  Pending: 3 days
  
Remaining: 14 days

─────────────────────────
Navigation:
→ Home (Calendar)
→ Profile
→ Admin Panel [if admin]
─────────────────────────
[User Name]
[Logout]
=================================
```

### Calculation Logic

**Maximum Annual Entitlement:**
- Age-based days + Child bonuses + Admin extra days
- Updates automatically on Jan 1st each year

**Days Used (Approved):**
- Sum of all APPROVED vacation entries (Vacation + Sick Leave types only)
- Includes past, present, AND future approved entries
- Excludes Sick Days (separate 4-day limit)

**Days Used (Pending):**
- Sum of all PENDING vacation entries (Vacation + Sick Leave types only)
- Shows "committed but not yet approved" days

**Remaining:**
```
Remaining = Maximum - (Approved + Pending)
```

**Color Coding:**
- Remaining > 50% of max: Green
- Remaining 20-50% of max: Orange
- Remaining < 20% of max: Red

### Navigation Links

- **Home**: Calendar view (default landing after login)
- **Profile**: User profile and settings
- **Admin Panel**: Only visible to admin users

---

## Calendar Interface

### View Modes

The calendar has **three view modes** with a toggle switcher:

#### 1. Weekly View

**Display:**
- Shows 7 days (Monday - Sunday)
- Week navigation: Previous Week / Next Week buttons
- Date range displayed: "Jan 13 - Jan 19, 2026"

**Features:**
- Toggle: "Show/Hide Other Users' Entries"
- When showing others: Display as **"[Name] - Vacation"** (no type shown)
- Own entries: Show full details with type and status color

**Layout:**
```
| Mon | Tue | Wed | Thu | Fri | Sat | Sun |
|-----|-----|-----|-----|-----|-----|-----|
| 13  | 14  | 15  | 16  | 17  | 18  | 19  |
|     |     | John| Jane|     |     |     |
|     |     | Doe | Doe |     |     |     |
|     |     | Vac | Vac |     |     |     |
```

#### 2. Monthly View

**Display:**
- Shows full calendar month
- Month navigation: Previous Month / Next Month
- Month/Year header: "January 2026"

**Features:**
- Toggle: "Show/Hide Other Users' Entries"
- When showing others: Display as **"[Name] - Vacation"** (no type)
- Own entries: Show with colored indicator + type

**Layout:**
```
    January 2026
Mo Tu We Th Fr Sa Su
          1  2  3  4  5
 6  7  8  9 10 11 12
13 14 15 16 17 18 19
   [John Doe - Vacation]
20 21 22 23 24 25 26
27 28 29 30 31
```

#### 3. Yearly View

**Display:**
- 12 mini calendars (one per month)
- Year navigation: Previous Year / Next Year
- Year header: "2026"

**Features:**
- Shows **only user's own entries** (no toggle)
- Color-coded dots/indicators on dates with vacation
- Click on date to see details

**Layout:**
```
2026
[Jan] [Feb] [Mar]
[Apr] [May] [Jun]
[Jul] [Aug] [Sep]
[Oct] [Nov] [Dec]

Each mini-calendar shows:
- Green dots: Approved vacation days
- Orange dots: Pending vacation days
```

### Visual Indicators

**Status Colors:**
- **Green border/background**: APPROVED entries
- **Orange border/background**: PENDING entries
- **Red border/background**: REJECTED entries (shown for 7 days, then hidden)

**Own Entries Display:**
```
[GREEN BORDER]
John Doe
Vacation
Jan 15-17, 2026
3 days
Status: Approved
```

**Other Users' Entries Display:**
```
[GREEN BORDER]
Jane Doe - Vacation
```

### Entry Operations (Context Menu / Buttons)

**For Own Future Entries:**
- ✏️ Edit (opens edit modal)
- 🗑️ Delete (confirmation dialog)

**For Own Past Entries:**
- 👁️ View Only (read-only modal)

**For Other Users' Entries:**
- 👁️ View Only (shows: Name, Type if admin, Dates, Status)

---

## Vacation Entry Creation & Validation

### Creation Form

**Form Fields:**

1. **Vacation Type** (Required)
   - Dropdown: Vacation, Sick Leave, Sick Day

2. **Start Date** (Required)
   - Date picker
   - Cannot select past dates
   - Default: Today

3. **End Date** (Required)
   - Date picker
   - Must be ≥ Start Date
   - Cannot select past dates

4. **Notes** (Optional)
   - Text area, max 500 characters
   - For user's own reference / admin review

### Duration Calculation

The system automatically calculates **workday count**:

**Rules:**
1. **Single day only** - each day in range is treated as full day
2. **Weekends excluded automatically**
   - Saturday and Sunday do NOT count
   - Example: Friday to Monday = 2 days (Fri + Mon)
3. **Public holidays excluded automatically**
   - Any public holiday in date range does NOT count
   - Example: Dec 23-27 with Dec 25 as Christmas = 4 days (not 5)

**Display Example:**
```
Start Date: Jan 15, 2026 (Wednesday)
End Date: Jan 20, 2026 (Monday)

Calculation:
- Wed Jan 15: 1 day
- Thu Jan 16: 1 day
- Fri Jan 17: 1 day
- Sat Jan 18: excluded (weekend)
- Sun Jan 19: excluded (weekend)
- Mon Jan 20: 1 day

Total workdays: 4 days
```

### Validation Rules

**Pre-Submission Validation:**

1. ✅ **No Overlapping Requests**
   - Check user's existing entries (APPROVED + PENDING)
   - Block if any date overlap exists
   - Error message: "You already have a vacation request for this period"

2. ✅ **Sufficient Balance Check**
   - For Vacation & Sick Leave types only
   - Calculate: Remaining - Requested Days
   - **Warning (not blocking)** if result < 0:
     ```
     ⚠️ Warning: This request exceeds your remaining balance by X days.
     You can still submit for admin review.
     ```

3. ✅ **Sick Day Limit Check**
   - For Sick Day type only
   - Check: Used Sick Days + Requested Days ≤ 4
   - **Block** if exceeds:
     ```
     ❌ Error: You have used 3/4 sick days this year.
     This request requires 2 days, exceeding your limit.
     ```

4. ✅ **Sick Leave Limit Check** (Employer-Paid)
   - For Sick Leave type only
   - Check: Used Sick Leave + Requested Days ≤ 15
   - **Warning (not blocking)** if exceeds:
     ```
     ⚠️ Note: This request exceeds 15 employer-paid sick leave days.
     Days beyond 15 will be covered by social security at reduced rate.
     You can still submit for admin review.
     ```

5. ✅ **Date Validation**
   - Start Date ≤ End Date
   - No past dates
   - Must result in at least 1 workday

### Submission Flow

1. User fills form
2. System validates (client-side + server-side)
3. If valid: Create entry with status = **PENDING**
4. Send notification to admins
5. Show success message: "Vacation request submitted for approval"
6. Redirect to calendar with new entry visible (orange border)

---

## Approval Workflow

### Core Principles

- **ALL vacation requests require admin approval**
- No auto-approval scenarios
- Users see real-time status updates
- No waiting period after rejection

### Status Lifecycle

```
PENDING → APPROVED (by admin)
        ↓
        REJECTED (by admin)
        
APPROVED → PENDING (if user edits future entry)
```

### User Experience

**Pending Requests:**
- Visible in calendar with orange border
- Shows "Status: Pending Approval"
- User can edit or delete while pending
- Counts toward "Pending" in sidebar

**Approved Requests:**
- Visible in calendar with green border
- Shows "Status: Approved"
- **User can still edit future approved entries**
  - Editing reopens request (status → PENDING)
  - Admin must re-approve
- User can delete future approved entries
- Counts toward "Approved" in sidebar

**Rejected Requests:**
- Visible for 7 days with red border
- Shows "Status: Rejected" + rejection reason
- User can delete rejected entry
- **Can immediately create new request** with different dates
- No waiting period or penalty

### Admin Review Interface

**Pending Requests View:**
```
Pending Vacation Requests (5)

1. John Doe - Vacation
   Jan 20-24, 2026 (5 days)
   Current balance: 12/29 days used
   Notes: Family trip
   [Approve] [Reject]

2. Jane Smith - Sick Leave
   Jan 18-19, 2026 (2 days)
   Current balance: 3/30 days used
   Notes: Medical appointment
   [Approve] [Reject]
```

**Rejection Flow:**
- Click [Reject] button
- Modal opens: "Reason for rejection" (optional text field)
- Confirm rejection
- User notified via UI (email notification out of scope for MVP)

### Notification Requirements

**Admin Notifications:**
- Email sent when new request is submitted
- Subject: "[Vacation System] New vacation request from [Name]"
- Contains: User name, dates, type, current balance
- Link to admin panel for approval

**User Notifications (Future Enhancement):**
- Out of scope for MVP
- Future: Email when request approved/rejected

---

## Admin Features

### Admin Calendar Management

**Capabilities:**
- View **all users'** vacation entries (not just own team)
- See full details: Name, Type, Dates, Status, Notes
- Modify any user's vacation entry (dates, type)
- Delete any vacation entry
- Approve/reject pending requests inline

**Calendar View Enhancements for Admins:**
- Filter by user (dropdown)
- Filter by status (All, Pending, Approved)
- Filter by type (All, Vacation, Sick Leave, Sick Day)
- Bulk approve (select multiple pending requests)

### User Management Page

#### User List Table

```
| Name | Email | Role | Status | Vacation Balance | Actions |
|------|-------|------|--------|-----------------|---------|
| John Doe | john@company.com | User | Active | 12/29 used | [Edit] [Disable] |
| Jane Smith | jane@company.com | Admin | Active | 5/30 used | [Edit] [Disable] |
| Bob Wilson | bob@company.com | User | Disabled | 0/25 used | [Edit] [Enable] |
```

**Actions:**
- **Edit**: Opens user profile editor
- **Disable/Enable**: Toggle user access
- **Invite**: Send new invitation email (if pending)

#### User Profile Editor (Admin View)

Admins can edit all profile fields:

**Basic Info:**
- Display Name (editable for admins)
- Email (editable for admins)
- Role: User / Admin dropdown
- Status: Active / Disabled toggle

**Profile Data:**
- Birth Year
- First Work Day of Current Year
- Dependent Children count
- Dependent Children with Disabilities count
- Personal Disability Status
- Work Location Type

**Vacation Adjustments:**
```
2026 Extra Vacation Days

Current Extra Days: 5 days
Reason: "Compensation for weekend work in Dec 2025"
Added by: Admin Name on Jan 5, 2026

[Add New Extra Days]
  Days: [___]
  Reason: [_________________]
  [Save]
  
[Remove All Extra Days for 2026]
```

**Current Entitlement Calculation:**
```
2026 Vacation Entitlement Breakdown:
- Age-based (35 years): 25 days
- Children (2): +4 days
- Admin Extra: +5 days
────────────────────────────
Total: 34 days

Used: 12 days
Remaining: 22 days
```

### Holiday & Calendar Configuration

#### Public Holidays Configuration

**Interface:**
```
Public Holidays for 2026

| Date | Holiday Name | Actions |
|------|--------------|---------|
| Jan 1, 2026 | New Year's Day | [Edit] [Delete] |
| Mar 15, 2026 | Revolution Day | [Edit] [Delete] |
| Apr 18, 2026 | Good Friday | [Edit] [Delete] |
...

[Add New Holiday]
  Date: [Date Picker]
  Name: [_______________]
  [Save]
```

**Functionality:**
- Add, edit, delete public holidays
- Holidays automatically excluded from vacation day counts
- Import previous year's holidays as template
- Holidays on weekends are "lost" (no automatic moving to Monday)

#### Moved Work Days Configuration

In Hungary, some Saturdays are declared working days to enable long weekends.

**Interface:**
```
Moved Work Days for 2026
(Saturdays declared as working days)

| Date | Reason | Actions |
|------|--------|---------|
| May 10, 2026 | Bridge day for May 1 | [Delete] |

[Add Moved Work Day]
  Date: [Date Picker - Saturdays only]
  Reason: [_______________]
  [Save]
```

**Business Rule:**
- These days are **free days** (company bonus in this system)
- Do NOT block vacation requests on these days
- Do NOT count as workdays for vacation calculation
- For UI clarity: Show with special indicator on calendar

---

## Public Holidays

### 2026 Hungary Public Holidays (Reference)

| Date | Holiday | Notes |
|------|---------|-------|
| Jan 1 | New Year's Day | |
| Mar 15 | Revolution Day (1848) | |
| Apr 18 | Good Friday | Variable date |
| Apr 20 | Easter Monday | Variable date |
| May 1 | Labour Day | |
| Jun 8 | Whit Monday | Variable date |
| Aug 20 | Saint Stephen's Day | National Day |
| Oct 23 | Republic Day (1956) | |
| Nov 1 | All Saints' Day | |
| Dec 25 | Christmas Day | |
| Dec 26 | Second Day of Christmas | |

**Total: 11 public holidays**

### Implementation Notes

- Variable dates (Easter-based) change yearly
- Admin must configure each year
- System should warn if fewer than 11 holidays configured
- Provide import template from previous year

---

## Email Notifications

### SMTP Configuration

**Provided Server (Brevo):**
```
Host: smtp-relay.brevo.com
Port: 587
Security: STARTTLS
Username: a1a936001@smtp-brevo.com
Password: [Password provided separately]
From Email: szabolcs.dekany@bishop-co.com
From Name: Vacation Management System
```

### Email Templates Required

#### 1. User Invitation Email

**Subject:** Invitation to Join Vacation Management System

**Body:**
```
Hello [Name],

You've been invited to join the Vacation Management System at [Company Name].

Click the link below to set your password and activate your account:
[Set Password Link]

This link will expire in 5 days (on [Expiration Date]).

If you did not expect this invitation, please contact your administrator.

Best regards,
HR Team
```

#### 2. Password Reset Email

**Subject:** Password Reset Request - Vacation Management System

**Body:**
```
Hello [Name],

We received a request to reset your password for the Vacation Management System.

Click the link below to reset your password:
[Reset Password Link]

This link will expire in 24 hours.

If you did not request a password reset, please ignore this email.

Best regards,
HR Team
```

#### 3. Admin Notification - New Vacation Request

**Subject:** [Vacation System] New vacation request from [Employee Name]

**Body:**
```
A new vacation request requires your review:

Employee: [Name]
Type: [Vacation/Sick Leave/Sick Day]
Dates: [Start Date] to [End Date]
Duration: [X] workdays
Current Balance: [Used]/[Total] days

Employee Notes: [Notes or "None"]

Review and approve this request:
[Link to Admin Panel]

---
Vacation Management System
```

### Email Sending Logic

- Use asynchronous sending (don't block user actions)
- Log all email attempts (success/failure)
- Retry failed emails (max 3 attempts)
- Queue-based system recommended for scalability

---

## Database Schema Guidance

### Core Entities

#### 1. Users Table
```sql
users
- id (PK)
- email (unique, not null)
- display_name (not null)
- password_hash (not null)
- role (enum: USER, ADMIN)
- is_enabled (boolean, default true)
- is_deleted (boolean, default false) -- soft delete
- invitation_token (nullable, unique)
- invitation_token_expires_at (nullable)
- password_reset_token (nullable, unique)
- password_reset_token_expires_at (nullable)
- created_at
- updated_at
```

#### 2. User Profiles Table
```sql
user_profiles
- id (PK)
- user_id (FK → users, unique)
- birth_year (int, not null)
- first_work_day_current_year (date, not null)
- dependent_children_count (int, default 0)
- dependent_children_disabled_count (int, default 0)
- has_personal_disability (boolean, default false)
- work_location_type (enum: STANDARD, HAZARDOUS)
- is_onboarding_complete (boolean, default false)
- created_at
- updated_at
```

#### 3. Vacation Requests Table
```sql
vacation_requests
- id (PK)
- user_id (FK → users, not null)
- type (enum: VACATION, SICK_LEAVE, SICK_DAY)
- start_date (date, not null)
- end_date (date, not null)
- workdays_count (int, not null) -- calculated
- status (enum: PENDING, APPROVED, REJECTED)
- notes (text, nullable)
- rejection_reason (text, nullable)
- reviewed_by_user_id (FK → users, nullable)
- reviewed_at (timestamp, nullable)
- created_at
- updated_at

-- Indexes
INDEX idx_user_date (user_id, start_date, end_date)
INDEX idx_status (status)
```

#### 4. Admin Extra Days Table
```sql
admin_extra_days
- id (PK)
- user_id (FK → users, not null)
- year (int, not null)
- days (int, not null)
- notes (text, not null)
- added_by_user_id (FK → users, not null)
- created_at

-- Unique constraint
UNIQUE (user_id, year)
```

#### 5. Public Holidays Table
```sql
public_holidays
- id (PK)
- date (date, not null)
- name (varchar, not null)
- year (int, not null)
- created_at

-- Unique constraint
UNIQUE (date)
INDEX idx_year (year)
```

#### 6. Moved Work Days Table
```sql
moved_work_days
- id (PK)
- date (date, not null) -- must be Saturday
- reason (text, not null)
- year (int, not null)
- created_at

-- Unique constraint
UNIQUE (date)
INDEX idx_year (year)
```

#### 7. Yearly Counters Table (Optimization)
```sql
user_yearly_counters
- id (PK)
- user_id (FK → users, not null)
- year (int, not null)
- sick_leave_days_used (int, default 0)
- sick_days_used (int, default 0)
- vacation_days_used (int, default 0)
- updated_at

-- Unique constraint
UNIQUE (user_id, year)
```

### Key Relationships

```
users (1) ──→ (1) user_profiles
users (1) ──→ (N) vacation_requests
users (1) ──→ (N) admin_extra_days
users (1) ──→ (N) vacation_requests [as reviewer]
```

### Liquibase Migration Strategy

**Initial Migration:**
1. Create all tables with FK constraints
2. Seed initial admin user (credentials in environment)
3. Seed 2026 public holidays

**Data Integrity:**
- Cascade on user soft delete: preserve all vacation data
- Prevent hard delete of users with vacation history
- Validate date ranges on insert/update

---

## Business Rules Reference

### Critical Rules Checklist

✅ **Vacation Calculation:**
- Age recalculated every January 1st
- Quarterly pro-rating for mid-year starts
- Child bonuses additive to age-based days
- Admin extra days year-specific, no carryover

✅ **Vacation Usage:**
- No carryover of unused days to next year
- Weekends automatically excluded from vacation periods
- Public holidays don't count against entitlement
- Sick Days (max 4/year) don't count against entitlement
- Sick Leave (employer-paid 15 days) counts against entitlement

✅ **Request Workflow:**
- All requests require admin approval (no auto-approve)
- Users can edit future approved requests (reverts to PENDING)
- Cannot edit or delete past entries
- No overlapping requests allowed per user
- No waiting period after rejection

✅ **Data Integrity:**
- Soft delete only - no data loss
- Historical vacation data preserved
- User profiles editable by admins
- Disabled users retain all data

✅ **Calendar Rules:**
- Weekends excluded from workday calculations
- Public holidays excluded from workday calculations
- Moved work Saturdays treated as free days (company bonus)
- Public holidays on weekends are "lost" (not moved)

### Calculation Examples

**Example 1: Simple Calculation**
```
Employee: Age 42, 1 child
- Age-based (42 years): 29 days
- Child bonus (1 child): +2 days
Total: 31 days
```

**Example 2: Complex Calculation**
```
Employee: Age 28, 3 children (1 disabled), started May 1
- Age-based (28 years): 22 days
- Child bonus (3+ children): +7 days
- Disabled child bonus (1): +2 days
- Subtotal: 31 days
- Q2 pro-rating (75%): 31 × 0.75 = 23.25 → 23 days
Total for 2026: 23 days
```

**Example 3: Admin Extra Days**
```
Employee: Age 35, no children, admin added 5 bonus days
- Age-based (35 years): 25 days
- Admin extra: +5 days
Total for 2026: 30 days
(Admin extra removed automatically on Jan 1, 2027)
```

**Example 4: Workday Calculation**
```
Request: Dec 23-27, 2025
Calendar:
- Dec 23 (Mon): workday = 1
- Dec 24 (Tue): workday = 1
- Dec 25 (Wed): PUBLIC HOLIDAY = 0
- Dec 26 (Thu): PUBLIC HOLIDAY = 0
- Dec 27 (Fri): workday = 1
Total: 3 workdays charged
```

---

## Out of Scope (MVP)

The following features are **explicitly excluded** from the MVP and should not be implemented:

### Deferred to Future Versions

❌ **SSO Integration**
- Google, GitHub, Facebook login
- SAML/OAuth2 providers

❌ **Email Notifications - Approval Results**
- User notification when request approved
- User notification when request rejected
- (Only admin notifications for new requests in MVP)

❌ **Advanced Reporting**
- Excel export of vacation data
- Monthly breakdown reports
- Statistics tables
- Multi-user report generation

❌ **Document Management**
- File upload for users
- Policy documents
- Attachment to vacation requests

❌ **Granular Time Tracking**
- Half-day vacation requests
- Hourly vacation tracking
- Partial day absences

❌ **Team Management Features**
- Understaffing warnings
- Team calendar view
- Department-based approval chains
- Manager hierarchy

❌ **Vacation Carryover**
- Unused days rolling to next year
- Carryover limits or expiration
- "Use it or lose it" notifications

❌ **Mobile Optimization**
- Native mobile apps
- Mobile-specific UI
- Push notifications

❌ **Advanced Calendar Features**
- Drag-and-drop vacation editing
- Multi-select date ranges
- Calendar sync (Google Calendar, Outlook)

### Keep in Mind

- Focus on core vacation management workflow
- Prioritize Hungarian law compliance
- Ensure clean, maintainable code for future enhancements
- Database schema should support future features without major refactoring

---

## Testing Requirements

### Unit Testing (JUnit 5)

**Backend Critical Paths:**
- Vacation day calculation logic (all scenarios)
- Quarterly pro-rating calculations
- Workday counting (weekend/holiday exclusions)
- Overlap detection
- Balance validation
- Date range validation
- Email token generation and validation

**Frontend Critical Paths:**
- Form validation
- Date calculations
- Balance display logic
- Calendar rendering

### Integration Testing (TestContainers)

**Key Flows:**
- User invitation → password setup → onboarding → first vacation request
- Vacation request → admin approval → status update
- Admin edits user profile → recalculation → balance update
- Year rollover → entitlement recalculation

### Edge Cases to Test

1. **Leap year handling** (Feb 29)
2. **Year boundary requests** (Dec 30 - Jan 3)
3. **Public holiday on Monday** (long weekend)
4. **Employee birthday on Dec 31** (age recalculation)
5. **Pro-rating edge dates** (started Mar 31, Jun 30, etc.)
6. **Maximum vacation days** (employee with many children)
7. **Concurrent edit attempts** (optimistic locking)
8. **Token expiration edge cases** (expires during password reset)

---

## Security Considerations

### Authentication
- Bcrypt or Argon2 for password hashing
- Secure token generation (cryptographically secure random)
- Token expiration enforcement
- Rate limiting on login attempts (suggest 5 attempts / 15 min)
- Rate limiting on password reset (suggest 3 requests / hour)

### Authorization
- Role-based access control (RBAC)
- Verify user permissions on every API call
- Prevent horizontal privilege escalation (user A editing user B's data)
- Admin-only endpoints properly protected

### Data Privacy
- Other users' vacation types not visible (privacy)
- Sick leave data treated as sensitive
- Audit logging for admin actions (who edited what)

### Input Validation
- Server-side validation for all inputs
- SQL injection prevention (use parameterized queries)
- XSS prevention (sanitize outputs)
- CSRF protection (Spring Security default)

---

## Performance Considerations

### Database Optimization
- Index on user_id + date range for vacation queries
- Index on status for pending request queries
- Yearly counter table to avoid repeated aggregation
- Pagination for user lists and vacation history

### Caching Strategy
- Public holidays cached per year
- User vacation entitlement cached (invalidate on profile change)
- Static data (moved work days) cached

### Frontend Optimization
- Lazy loading for calendar views
- Debounced search/filter inputs
- Optimistic UI updates for pending requests
- Virtual scrolling for large user lists (admin)

---

## Deployment Considerations

### Environment Variables

```bash
# Database
DB_HOST=localhost
DB_PORT=5432
DB_NAME=vacation_db
DB_USER=vacation_user
DB_PASSWORD=***

# Email
SMTP_HOST=smtp-relay.brevo.com
SMTP_PORT=587
SMTP_USERNAME=a1a936001@smtp-brevo.com
SMTP_PASSWORD=***
SMTP_FROM_EMAIL=szabolcs.dekany@bishop-co.com
SMTP_FROM_NAME=Vacation Management System

# S3 Storage
S3_BUCKET_NAME=ai-hackaton-2026
S3_ACCESS_KEY=***
S3_SECRET_KEY=***
S3_REGION=***

# Application
APP_BASE_URL=https://vacation.company.com
JWT_SECRET=***
INITIAL_ADMIN_EMAIL=admin@company.com
INITIAL_ADMIN_PASSWORD=***
```

### Docker Compose Example

```yaml
version: '3.8'

services:
  db:
    image: postgres:15
    environment:
      POSTGRES_DB: vacation_db
      POSTGRES_USER: vacation_user
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
    ports:
      - "5432:5432"

  backend:
    build: ./backend
    depends_on:
      - db
    environment:
      DB_HOST: db
      DB_PORT: 5432
      # ... other env vars
    ports:
      - "8080:8080"

  frontend:
    build: ./frontend
    depends_on:
      - backend
    environment:
      VITE_API_URL: http://localhost:8080
    ports:
      - "5173:5173"

volumes:
  postgres_data:
```

---

## API Endpoints Suggestion

### Authentication
```
POST   /api/auth/login
POST   /api/auth/logout
POST   /api/auth/password-reset-request
POST   /api/auth/password-reset
POST   /api/auth/set-password (from invitation)
```

### User Profile
```
GET    /api/profile
PUT    /api/profile
PUT    /api/profile/password
```

### Vacation Requests
```
GET    /api/vacation-requests (own requests)
GET    /api/vacation-requests/:id
POST   /api/vacation-requests
PUT    /api/vacation-requests/:id
DELETE /api/vacation-requests/:id
```

### Calendar
```
GET    /api/calendar?start_date=2026-01-01&end_date=2026-01-31&view=monthly
GET    /api/calendar/users (for "show others" toggle)
```

### Admin - Users
```
GET    /api/admin/users
GET    /api/admin/users/:id
PUT    /api/admin/users/:id
POST   /api/admin/users (invite)
PUT    /api/admin/users/:id/enable
PUT    /api/admin/users/:id/disable
POST   /api/admin/users/:id/extra-days
DELETE /api/admin/users/:id/extra-days/:year
```

### Admin - Vacation Management
```
GET    /api/admin/vacation-requests (all pending)
PUT    /api/admin/vacation-requests/:id/approve
PUT    /api/admin/vacation-requests/:id/reject
PUT    /api/admin/vacation-requests/:id (edit any)
DELETE /api/admin/vacation-requests/:id (delete any)
```

### Admin - Holidays
```
GET    /api/admin/holidays?year=2026
POST   /api/admin/holidays
PUT    /api/admin/holidays/:id
DELETE /api/admin/holidays/:id
GET    /api/admin/moved-work-days?year=2026
POST   /api/admin/moved-work-days
DELETE /api/admin/moved-work-days/:id
```

---

## Frontend Component Structure Suggestion

```
src/
├── components/
│   ├── auth/
│   │   ├── LoginForm.tsx
│   │   ├── PasswordResetForm.tsx
│   │   └── SetPasswordForm.tsx
│   ├── layout/
│   │   ├── Sidebar.tsx
│   │   ├── Header.tsx
│   │   └── Layout.tsx
│   ├── calendar/
│   │   ├── WeeklyView.tsx
│   │   ├── MonthlyView.tsx
│   │   ├── YearlyView.tsx
│   │   ├── VacationEntry.tsx
│   │   └── CreateVacationModal.tsx
│   ├── profile/
│   │   ├── ProfileForm.tsx
│   │   └── OnboardingFlow.tsx
│   ├── admin/
│   │   ├── UserManagement.tsx
│   │   ├── UserEditor.tsx
│   │   ├── PendingRequests.tsx
│   │   ├── HolidayManager.tsx
│   │   └── MovedWorkDayManager.tsx
│   └── common/
│       ├── Button.tsx
│       ├── DatePicker.tsx
│       ├── Modal.tsx
│       └── Toast.tsx
├── contexts/
│   ├── AuthContext.tsx
│   └── ToastContext.tsx
├── hooks/
│   ├── useAuth.ts
│   ├── useVacationRequests.ts
│   └── useCalendar.ts
├── services/
│   ├── api.ts
│   ├── authService.ts
│   ├── vacationService.ts
│   └── adminService.ts
├── utils/
│   ├── dateUtils.ts
│   ├── vacationCalculator.ts
│   └── validators.ts
├── types/
│   ├── User.ts
│   ├── VacationRequest.ts
│   └── Holiday.ts
└── App.tsx
```

---

## Backend Package Structure Suggestion

```
src/main/java/com/company/vacation/
├── config/
│   ├── SecurityConfig.java
│   ├── EmailConfig.java
│   └── S3Config.java
├── controller/
│   ├── AuthController.java
│   ├── ProfileController.java
│   ├── VacationController.java
│   └── AdminController.java
├── service/
│   ├── AuthService.java
│   ├── UserService.java
│   ├── VacationService.java
│   ├── VacationCalculationService.java
│   ├── EmailService.java
│   └── AdminService.java
├── repository/
│   ├── UserRepository.java
│   ├── UserProfileRepository.java
│   ├── VacationRequestRepository.java
│   ├── AdminExtraDaysRepository.java
│   ├── PublicHolidayRepository.java
│   └── MovedWorkDayRepository.java
├── model/
│   ├── User.java
│   ├── UserProfile.java
│   ├── VacationRequest.java
│   ├── AdminExtraDays.java
│   ├── PublicHoliday.java
│   └── MovedWorkDay.java
├── dto/
│   ├── LoginRequest.java
│   ├── VacationRequestDto.java
│   ├── UserProfileDto.java
│   └── VacationBalanceDto.java
├── util/
│   ├── DateUtil.java
│   ├── VacationCalculator.java
│   └── TokenGenerator.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   ├── VacationException.java
│   └── UnauthorizedException.java
└── VacationManagementApplication.java
```

---

## Key Implementation Notes

### Vacation Calculation Service

**Core method signatures:**

```java
public class VacationCalculationService {
    
    /**
     * Calculate total vacation entitlement for a user for given year
     */
    public int calculateAnnualEntitlement(UserProfile profile, int year, Integer adminExtraDays);
    
    /**
     * Calculate workdays between dates, excluding weekends and holidays
     */
    public int calculateWorkdays(LocalDate start, LocalDate end, int year);
    
    /**
     * Check if user has sufficient balance for request
     */
    public boolean hasSufficientBalance(Long userId, int year, VacationRequestDto request);
    
    /**
     * Detect overlapping vacation requests
     */
    public boolean hasOverlappingRequests(Long userId, LocalDate start, LocalDate end);
}
```

### Date Utilities

**Weekend/Holiday checking:**

```java
public class DateUtil {
    
    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
    
    public static boolean isPublicHoliday(LocalDate date, List<PublicHoliday> holidays) {
        return holidays.stream()
            .anyMatch(h -> h.getDate().equals(date));
    }
    
    public static int getQuarter(LocalDate date) {
        int month = date.getMonthValue();
        if (month <= 3) return 1;
        if (month <= 6) return 2;
        if (month <= 9) return 3;
        return 4;
    }
    
    public static double getProRatingMultiplier(int quarter) {
        switch(quarter) {
            case 1: return 1.0;
            case 2: return 0.75;
            case 3: return 0.50;
            case 4: return 0.25;
            default: throw new IllegalArgumentException();
        }
    }
}
```

---

## Acceptance Criteria

### User Stories for Testing

**US-1: User Onboarding**
```
As a new user
When I receive an invitation email and click the link
Then I should be able to set my password
And be redirected to complete my profile
And not access other features until profile is complete
```

**US-2: Vacation Request**
```
As a user
When I create a vacation request for 5 workdays
And I have sufficient balance
Then the request should be submitted as PENDING
And appear in my calendar with orange indicator
And subtract from my remaining balance
```

**US-3: Admin Approval**
```
As an admin
When a user submits a vacation request
Then I should receive an email notification
And see the request in my pending queue
And be able to approve or reject with reason
```

**US-4: Yearly Recalculation**
```
As the system
When January 1st arrives
Then all users' vacation entitlements should recalculate based on new age
And previous year's admin extra days should be removed
And usage counters should reset to 0
```

**US-5: Balance Calculation**
```
As a user with age 35 and 2 children
When I view my sidebar
Then I should see 29 total days (25 age-based + 4 child bonus)
And accurate approved/pending/remaining counts
```

---

## Glossary

**Vacation Entitlement**: Total number of paid vacation days a user is entitled to in a calendar year

**Workday**: Monday-Friday, excluding public holidays

**Pro-rating**: Reducing vacation entitlement proportionally based on start date

**Quarterly Pro-rating**: Pro-rating based on which quarter (Q1-Q4) employee started

**Sick Leave**: Documented medical absence counting against vacation entitlement (employer pays 70% for first 15 days)

**Sick Day**: Emergency absence not requiring documentation, company bonus benefit (max 4/year), doesn't count against entitlement

**Moved Work Day**: Saturday declared as working day by government (treated as free day in this system)

**Soft Delete**: Marking record as deleted without removing from database

**Admin Extra Days**: Bonus vacation days manually added by administrator for specific year

**Onboarding**: First-time profile completion process for new users

---

## Support & Maintenance

### Logging Requirements

**Application Logs:**
- All authentication attempts (success/failure)
- All vacation request state changes
- All admin actions (who did what)
- All email sending attempts
- All calculation errors

**Log Levels:**
- ERROR: Failed operations, exceptions
- WARN: Suspicious activities, validation failures
- INFO: State changes, successful operations
- DEBUG: Detailed calculation steps (development only)

### Monitoring Recommendations

- Database query performance
- Email delivery success rate
- API response times
- Failed login attempts (security)
- Vacation calculation errors

### Backup Strategy

- Daily database backups (retention: 30 days)
- Weekly full backups (retention: 1 year)
- Transaction log backups (every 15 minutes)
- Test restore procedure monthly

---

## Development Timeline Suggestion

**For a hackathon context (2-3 days):**

### Day 1: Foundation
- Setup: Docker, PostgreSQL, Spring Boot, React
- Database schema + Liquibase migrations
- Authentication: Login, password reset, invitation flow
- User profile onboarding
- Vacation calculation service (core logic)

### Day 2: Core Features
- Calendar views (weekly, monthly, yearly)
- Vacation request creation + validation
- Admin approval workflow
- Sidebar balance display
- Email notifications (basic)

### Day 3: Admin & Polish
- Admin user management
- Admin holiday configuration
- UI/UX refinements
- Testing critical paths
- Bug fixes
- Deployment

---

## Conclusion

This specification provides a complete blueprint for implementing the Vacation Management System MVP. The focus is on:

1. **Legal Compliance**: Accurate Hungarian labor law calculations
2. **User Experience**: Intuitive calendar interface and onboarding
3. **Admin Control**: Comprehensive user and holiday management
4. **Data Integrity**: Soft deletes, audit trails, historical preservation
5. **Scalability**: Clean architecture for future enhancements

**Success Metrics:**
- Users can calculate entitlement accurately based on profile
- Vacation requests prevent overlaps and balance overruns
- Admins can approve/reject within 2 clicks
- Zero data loss (soft delete only)
- All Hungarian labor law rules enforced

Good luck with the hackathon! 🚀

---

**Document Version**: 1.0  
**Last Updated**: February 6, 2026  
**Author**: AI Hackathon Specification Team  
**Status**: Ready for Development
