# Phase 2: Quick Start Guide

## Environment Setup

1. **Copy .env.example to .env**:
   ```bash
   cp .env.example .env
   ```

2. **Generate JWT Secret** (Base64-encoded 32+ bytes):
   ```bash
   # On macOS/Linux:
   echo -n "your-very-long-secret-key-with-at-least-32-bytes-for-hs256" | base64
   
   # On Windows PowerShell:
   [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes("your-very-long-secret-key-with-at-least-32-bytes-for-hs256"))
   ```

3. **Update .env with generated JWT_SECRET**

## Backend Startup

1. **Build and compile**:
   ```bash
   cd backend
   mvn clean compile
   ```

2. **Start the application**:
   ```bash
   mvn spring-boot:run
   ```

3. **Verify**:
   - OpenAPI/Swagger UI: http://localhost:8080/swagger-ui.html
   - Health check: http://localhost:8080/api/actuator/health

## Frontend Startup

1. **Install dependencies**:
   ```bash
   cd frontend
   npm install
   ```

2. **Start dev server**:
   ```bash
   npm run dev
   ```

3. **Access application**:
   - http://localhost:5173

## Testing Workflows

### 1. Login Flow
```bash
# 1. Navigate to login
http://localhost:5173/login

# 2. Try login with seed data (created via V2__auth_tables.sql)
# Note: You'll need to create a user via backend first
# Admin user creation is planned for Phase 3

# For testing, create admin user via backend:
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "username": "admin",
  "email": "admin@jscarrera.cl",
  "password": "Admin@2025",
  "roleId": 1
}

# Then login:
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "Admin@2025"
}

# Response:
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "user": {
    "id": 1,
    "username": "admin",
    "email": "admin@jscarrera.cl",
    "role": "ADMIN",
    "active": true
  },
  "permissions": ["USER_CREATE", "USER_READ", "USER_UPDATE", "USER_DELETE", ...]
}
```

### 2. Protected Route Access
```bash
# Without token → Redirects to /login
GET http://localhost:5173/admin/users

# With token in localStorage → Renders layout + users table
# Login first, token auto-stored in localStorage
```

### 3. Permission-Based UI
- After login as ADMIN: See all menu items + all table actions
- After login as MECANICO: See only Orders menu item
- After login as RECEPCION: See Orders + Create/Update actions

### 4. Token Refresh
```bash
# Access token expires in 15 minutes
# Frontend should implement auto-refresh before expiration

POST http://localhost:8080/api/auth/refresh
Authorization: Bearer <old_access_token>

# Gets new access token without re-login
```

### 5. Logout
```bash
POST http://localhost:8080/api/auth/logout
Authorization: Bearer <access_token>

# Clears localStorage on frontend
# Revokes refresh tokens on backend
```

## API Endpoints

### Authentication
- `POST /api/auth/login` - Login (public)
- `GET /api/auth/me` - Current user (protected)
- `POST /api/auth/logout` - Logout (protected)
- `POST /api/auth/refresh` - Refresh token (public, but validates token)

### Users (All protected with @PreAuthorize)
- `GET /api/users` - List all users (USER_READ)
- `GET /api/users/{id}` - Get user (USER_READ)
- `POST /api/users` - Create user (USER_CREATE)
- `PUT /api/users/{id}` - Update user (USER_UPDATE)
- `DELETE /api/users/{id}` - Delete user (USER_DELETE)

### Roles (All protected with @PreAuthorize)
- `GET /api/roles` - List all roles (ROLE_READ)
- `GET /api/roles/{id}` - Get role (ROLE_READ)
- `POST /api/roles` - Create role (ROLE_CREATE)
- `PUT /api/roles/{id}` - Update role (ROLE_UPDATE)
- `DELETE /api/roles/{id}` - Delete role (ROLE_DELETE)

### Settings (All protected with @PreAuthorize)
- `GET /api/settings` - List all settings (SETTINGS_READ)
- `GET /api/settings/{key}` - Get setting (SETTINGS_READ)
- `POST /api/settings` - Create setting (SETTINGS_CREATE)
- `PUT /api/settings/{key}` - Update setting (SETTINGS_UPDATE)
- `DELETE /api/settings/{key}` - Delete setting (SETTINGS_DELETE)

## Database Schema

### Tables Created (V2__auth_tables.sql)
1. **roles** - 4 default roles: ADMIN, RECEPCION, MECANICO, GERENCIA
2. **permissions** - 16 permissions for CRUD operations
3. **users** - User accounts with BCrypt password hash
4. **role_permissions** - M:N junction table
5. **refresh_tokens** - Secure token storage with expiration
6. **workshop_settings** - Key-value configuration

### Default Roles & Permissions
| Role | Permissions |
|------|------------|
| ADMIN | All 16 permissions |
| RECEPCION | ORDER_CREATE, ORDER_READ, ORDER_UPDATE |
| MECANICO | ORDER_READ, ORDER_UPDATE |
| GERENCIA | ORDER_READ, USER_READ, SETTINGS_READ |

## Security Notes

### Passwords
- Encoded with BCrypt (strength 12)
- Never stored in plain text
- Minimum 8 characters recommended for production

### Tokens
- Access Token: 15 minutes
- Refresh Token: 7 days
- Both signed with HS256
- Stored in localStorage (frontend) and database (backend)

### Production Checklist
- [ ] Change default JWT_SECRET
- [ ] Use HTTPS only
- [ ] Set secure CORS origins
- [ ] Enable HSTS headers
- [ ] Implement rate limiting on /auth/login
- [ ] Add token rotation on refresh
- [ ] Configure monitoring/logging
- [ ] Set up audit trail
- [ ] Enable database backups

## Troubleshooting

### Backend
| Issue | Solution |
|-------|----------|
| "Invalid JWT secret" | Ensure JWT_SECRET is Base64-encoded and 32+ bytes |
| "Access Denied" | Check user's role has required permission |
| "User not found" | Verify user exists and is active |
| Port 8080 already in use | Change spring.application.port in application.yml |

### Frontend
| Issue | Solution |
|-------|----------|
| "Cannot read useAuth" | Ensure App.tsx wrapped with <AuthProvider> |
| Blank login page | Check network tab - /api/auth/login reachable |
| Tokens not persisting | Check localStorage not disabled in browser |
| Permission always false | Verify permissions array populated after login |

### Database
| Issue | Solution |
|-------|----------|
| Migration fails | Ensure PostgreSQL running and credentials correct |
| Foreign key constraint error | Check roles exist before inserting users |
| "Duplicate key value" | Table already exists; check ddl-auto=validate in application.yml |

## File Structure

```
backend/
├── src/main/java/cl/jscarrera/taller/
│   ├── auth/
│   │   ├── config/SecurityConfig.java
│   │   ├── controller/AuthController.java
│   │   ├── dto/LoginRequest.java, LoginResponse.java, UserDTO.java, RoleDTO.java
│   │   ├── entity/User.java, Role.java, Permission.java, RefreshToken.java
│   │   ├── repository/UserRepository.java, RoleRepository.java, PermissionRepository.java, RefreshTokenRepository.java
│   │   ├── security/JwtTokenProvider.java, JwtAuthenticationFilter.java
│   │   └── service/AuthService.java
│   ├── user/
│   │   ├── controller/UserController.java
│   │   ├── dto/CreateUserRequest.java, UpdateUserRequest.java
│   │   └── service/UserService.java
│   ├── role/
│   │   ├── controller/RoleController.java
│   │   └── service/RoleService.java
│   ├── permission/
│   │   ├── dto/PermissionDTO.java
│   │   └── service/PermissionService.java
│   └── settings/
│       ├── controller/WorkshopSettingsController.java
│       ├── dto/SettingsDTO.java
│       ├── entity/WorkshopSettings.java
│       ├── repository/WorkshopSettingsRepository.java
│       └── service/WorkshopSettingsService.java
├── src/test/java/...AuthControllerTest.java
└── src/main/resources/
    └── db/migration/V2__auth_tables.sql

frontend/
├── src/
│   ├── api/authService.ts
│   ├── components/
│   │   ├── auth/ProtectedRoute.tsx
│   │   └── layout/Layout.tsx, Sidebar.tsx, Topbar.tsx
│   ├── context/AuthContext.tsx
│   ├── hooks/usePermissions.ts, useTheme.ts
│   ├── pages/
│   │   ├── auth/LoginPage.tsx
│   │   └── admin/AdminUsersPage.tsx
│   ├── types/auth.ts
│   └── App.tsx (updated)
```

## Next Steps (Phase 3)

1. **Admin Dashboard** - Create/edit/delete users via UI
2. **User Profile** - Change password, profile picture
3. **Activity Logging** - Audit trail for all actions
4. **Email Notifications** - Password reset, login alerts
5. **Business Logic** - Service orders, vehicle tracking

## References

- [Spring Security Documentation](https://spring.io/projects/spring-security)
- [JJWT Library](https://github.com/jwtk/jjwt)
- [JWT.io](https://jwt.io)
- [React Context API](https://react.dev/reference/react/useContext)
- [TypeScript Handbook](https://www.typescriptlang.org/docs/)
- [Tailwind CSS](https://tailwindcss.com/docs)

## Support

For issues or questions:
1. Check PHASE2.md for detailed documentation
2. Review error messages in browser console (frontend) or server logs (backend)
3. Verify all environment variables set correctly
4. Ensure database migrations completed successfully

---

**Phase 2 Implementation: Complete** ✓

All JWT authentication components tested and ready for Phase 3 business logic implementation.
