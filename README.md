# Suvadhari Web Application

A comprehensive full-stack healthcare web application built with modern web technologies. Suvadhari connects patients, doctors, pharmacies, and administrators in an integrated healthcare platform.

## Features

✅ **Multi-Role User System**
- Patient registration and profile management
- Doctor profiles and credentials
- Pharmacy management
- Admin dashboard and controls

✅ **Authentication & Security**
- User registration with email verification
- Secure login system
- Password reset functionality
- Rate-limited authentication endpoints
- Address encryption with bcrypt

✅ **User Pages**
- Home page with features overview
- About Us information
- Contact Us form
- How It Works guide
- User authentication pages (Login, Registration, Password Reset)
- Email verification flow

✅ **Docker Support**
- Containerized frontend and backend
- Docker Compose for easy deployment
- Development and production ready

## Tech Stack

### Frontend
- **React** 19.2.0 - UI library
- **Vite** 7.3.1 - Build tool and dev server
- **React Router DOM** 7.13.1 - Client-side routing
- **Tailwind CSS** 4.2.1 - Utility-first CSS framework
- **ESLint** - Code quality and style enforcement

### Backend (microservices, see [Backend/README.md](Backend/README.md))
- **admin_api** - Spring Boot 4.2 / Java 17: users, registration, login, JWT access + refresh tokens
- **PostgreSQL** (Flyway migrations) - users, credentials, roles, profiles, hospitals, reference data
- **MongoDB** - patient observations, pharmacy profiles, family networks
- **Spring Security** (OAuth2 resource server, HS256 JWT), **Spring Mail**, BCrypt, AES-256-GCM for national IDs

### DevTools
- **Tailwind CSS Forms Plugin** - Enhanced form styling
- **PostCSS** - CSS transformations

## Project Structure

```
.
├── Client/                          # React frontend application
│   ├── src/
│   │   ├── components/             # Reusable components
│   │   │   ├── DatePicker.jsx
│   │   │   ├── Dropdown.jsx
│   │   │   ├── Footer.jsx
│   │   │   └── Navbar.jsx
│   │   ├── Pages/
│   │   │   └── Public/             # Public pages
│   │   │       ├── Home Page.jsx
│   │   │       ├── AboutUs.jsx
│   │   │       ├── ContactUs.jsx
│   │   │       ├── Features.jsx
│   │   │       ├── HowItWorks.jsx
│   │   │       ├── Login.jsx
│   │   │       ├── Registration.jsx
│   │   │       ├── ForgotPassword.jsx
│   │   │       ├── ResetPassword.jsx
│   │   │       ├── VerifyEmail.jsx
│   │   │       └── Success pages
│   │   ├── App.jsx                 # Main app component
│   │   ├── main.jsx                # Entry point
│   │   └── assets/                 # Static assets
│   ├── package.json
│   ├── vite.config.js
│   └── Dockerfile
│
├── Backend/                         # Microservices, one folder per service
│   ├── README.md                   # Service list and how to add a service
│   └── admin_api/                  # Spring Boot: users, registration, login, tokens
│       ├── src/main/java/com/suvadhari/adminapi/
│       ├── src/main/resources/     # application.yml, Flyway migrations, seed data, mail templates
│       ├── pom.xml
│       ├── .env.example            # Copy to .env
│       └── Dockerfile
│
├── docker-compose.yml              # Docker Compose configuration
└── README.md                        # This file
```

## Prerequisites

Before running the application, ensure you have:

- **Java 17** and **Maven** (or the bundled `mvnw`) for the backend services
- **Node.js** and **npm** for the frontend
- **PostgreSQL** and **MongoDB** (local or cloud)
- **Docker** and **Docker Compose** (for containerized deployment)

## Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd "Suvadhari Web Application/Web"
```

### 2. Install Dependencies

#### Backend
Maven downloads the dependencies on the first build of each service.

#### Frontend
```bash
cd Client
npm install
```

### 3. Environment Configuration

#### Backend Configuration
Each service has its own `.env`. For admin_api, copy `Backend/admin_api/.env.example` to
`Backend/admin_api/.env` and fill it in (PostgreSQL, MongoDB, `JWT_SECRET`, e-mail,
`NATIONAL_ID_ENCRYPTION_KEY`). See [Backend/admin_api/README.md](Backend/admin_api/README.md).

#### Frontend Configuration
Create a `.env` file in the `Client/` directory:

```env
VITE_API_BASE_URL=http://localhost:5000/api
```

## Running the Application

### Option 1: Using Docker Compose (Recommended)

```bash
# From the project root directory
docker-compose up --build
```

This will start:
- Frontend: http://localhost:3001
- admin_api: http://localhost:5000

### Option 2: Local Development

#### Terminal 1 - admin_api
```bash
cd Backend/admin_api
mvn spring-boot:run
```
admin_api runs on: http://localhost:5000

#### Terminal 2 - Frontend
```bash
cd Client
npm run dev
```
Frontend runs on: http://localhost:4000

## API Endpoints

All endpoints are currently served by **admin_api** (`http://localhost:5000/api`).
The full, current list is in [Backend/admin_api/README.md](Backend/admin_api/README.md#endpoints):
`/api/auth/**` (register, verify, login, refresh, logout, password reset, me), `/api/users`,
`/api/reference-data`, `/api/hospital/**` and `/api/patient/**`.

## Development Guide

### Running Tests
```bash
# Backend tests (admin_api; uses an embedded PostgreSQL, no Docker or MongoDB needed)
cd Backend/admin_api
mvn test

# Frontend tests
cd ../Client
npm run test
```

### Building for Production

#### Frontend Build
```bash
cd Client
npm run build
```
Output files are in `Client/dist/`

#### Backend Production
```bash
cd Backend/admin_api
mvn package
java -jar target/admin-api.jar
```

### Code Quality

#### Lint Frontend
```bash
cd Client
npm run lint
```

## Features in Detail

### User Registration Flow
1. User selects role (Patient, Doctor, Pharmacy, etc.)
2. Completes registration form
3. Receives verification email
4. Verifies email with code
5. Activation after admin approval (if needed)

### Email Verification
- Automated verification code generation
- Email transmission via Spring Mail (SMTP)
- Expiring verification codes
- Resend verification option

### Security Features
- Password hashing with bcrypt
- Rate limiting on authentication endpoints
- CORS protection
- Environment-based configuration
- Secure session management

## Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## Troubleshooting

### Port Already in Use
If ports 3000 or 5000 are already in use:
- Change `ADMIN_API_PORT` in `Backend/admin_api/.env`
- Change Vite port in `Client/vite.config.js`

### Database Connection Error
- Ensure PostgreSQL and MongoDB are running and the `suvadhari` database exists
- Verify the `POSTGRES_*` and `MONGO_URI` values in `Backend/admin_api/.env`

### Email Not Sending
- Verify `EMAIL` / `EMAIL_PASSWORD` in `Backend/admin_api/.env` (Gmail needs an App Password)
- Check email service provider security settings

### Docker Build Fails
```bash
# Clean and rebuild
docker-compose down
docker-compose build --no-cache
docker-compose up
```

## License

This project is licensed under the ISC License - see your LICENSE file for details.

## Support

For issues, questions, or suggestions, please:
1. Check existing GitHub issues
2. Create a new issue with detailed description
3. Contact the development team

---

**Last Updated:** March 7, 2026
