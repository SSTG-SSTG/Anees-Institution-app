# Implementation Plan - Comprehensive In-App User Management (Create, Modify, Delete Users)

Expand the `UserManagementScreen` to allow owners to:
1. **View** all registered staff/owner user accounts from Firestore.
2. **Create** new user accounts.
3. **Modify** existing user passwords and roles.
4. **Delete** user accounts.

## User Review Required

> [!IMPORTANT]
> - **Full User Control:** Owners will see a list of users, can tap to edit their password/role, delete accounts, or add new users directly from the app interface.

## Proposed Changes

### [ViewModel]

- **[MODIFY] [AneesViewModel.kt](file:///C:/Users/91908/AndroidStudioProjects/AneesInstitution/app/src/main/java/com/sstg/aneesinstitution/viewmodel/AneesViewModel.kt)**:
  - Add functions for `fetchUsers`, `createUser`, `updateUser`, and `deleteUser` against Firestore `users` collection.

### [UI Screens]

- **[NEW] [UserManagementScreen.kt](file:///C:/Users/91908/AndroidStudioProjects/AneesInstitution/app/src/main/java/com/sstg/aneesinstitution/ui/screens/UserManagementScreen.kt)**:
  - List of users with Edit & Delete options, plus an Add User form.
- **[MODIFY] [DashboardScreen.kt](file:///C:/Users/91908/AndroidStudioProjects/AneesInstitution/app/src/main/java/com/sstg/aneesinstitution/ui/screens/DashboardScreen.kt)**:
  - Add "Manage Users" action card for the owner role.
- **[MODIFY] [MainActivity.kt](file:///C:/Users/91908/AndroidStudioProjects/AneesInstitution/app/src/main/java/com/sstg/aneesinstitution/MainActivity.kt)**:
  - Add navigation route for `UserManagementScreen`.

## Verification Plan

### Automated Tests
- Run Gradle build (`gradle_build("app:assembleDebug")`) to ensure zero compilation errors.

### Manual Verification
- Test creating, modifying, and deleting staff/owner accounts in the new User Management screen.
