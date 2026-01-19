# Loan Application System - Production Ready Backend

A comprehensive loan management system built with Spring Boot for the Kenyan market, featuring M-Pesa integration for loan disbursements and repayments.

## 🚀 Features

### Core Capabilities
1. **Customer Management**
    - Customer registration and account opening
    - Credit limit and score tracking
    - Profile management

2. **Loan Workflow**
    - Customer applies for a loan
    - Loan Officer initiates the loan in the system
    - Approver reviews and approves/rejects the loan
    - Automatic disbursement to customer's M-Pesa upon approval
    - Complete loan lifecycle tracking

3. **Payment Processing**
    - M-Pesa integration for disbursements (B2C)
    - M-Pesa integration for repayments (C2B)
    - Multiple payment methods support
    - Automatic loan balance updates

4. **Reporting & Analytics**
    - Daily, weekly, and monthly reports
    - Custom date range reports
    - Dashboard statistics
    - Track disbursed loans, pending loans, arrears, and paid loans
    - Transaction history and audit logs

5. **Security**
    - JWT-based authentication
    - Role-based access control (RBAC)
    - Password encryption with BCrypt
    - Secure API endpoints

## 🏗️ Technology Stack

- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **Database**: PostgreSQL
- **Security**: Spring Security + JWT
- **Database Migration**: Flyway
- **Build Tool**: Maven
- **Payment Integration**: Safaricom Daraja API (M-Pesa)

## 📋 Prerequisites

- Java 17 or higher
- PostgreSQL 14 or higher
- Maven 3.8+
- M-Pesa Daraja API credentials (Consumer Key, Consumer Secret, etc.)

## 🔧 Installation & Setup

### 1. Clone the Repository
```bash
git clone <repository-url>
cd loan-application-system
```

### 2. Database Setup
```bash
# Create PostgreSQL database
createdb loandb

# Or using psql
psql -U postgres
CREATE DATABASE loandb;
```

### 3. Configure Environment Variables
Create a `.env` file or set environment variables:

```bash
# Database
DB_USERNAME=loanuser
DB_PASSWORD=loanpass

# JWT
JWT_SECRET=your-super-secret-jwt-key-change-this-in-production

# M-Pesa Daraja API Configuration
MPESA_CONSUMER_KEY=your-consumer-key
MPESA_CONSUMER_SECRET=your-consumer-secret
MPESA_SHORTCODE=your-shortcode
MPESA_PASSKEY=your-passkey
MPESA_INITIATOR_NAME=your-initiator-name
MPESA_SECURITY_CREDENTIAL=your-security-credential
MPESA_CALLBACK_URL=https://yourdomain.com/api/v1/mpesa/callback
```

### 4. Update application.yml
Edit `src/main/resources/application.yml` with your configurations.

### 5. Build the Application
```bash
mvn clean install
```

### 6. Run the Application
```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## 📚 API Documentation

### Authentication

#### Register Customer
```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "email": "customer@example.com",
  "password": "Password@123",
  "firstName": "John",
  "lastName": "Doe",
  "phoneNumber": "254712345678",
  "nationalId": "12345678",
  "address": "Nairobi, Kenya"
}
```

#### Login
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "customer@example.com",
  "password": "Password@123"
}
```

### Loan Management

#### Initiate Loan (Loan Officer)
```http
POST /api/v1/loans/initiate
Authorization: Bearer <token>
Content-Type: application/json

{
  "customerId": 1,
  "principalAmount": 50000,
  "tenureMonths": 12,
  "purpose": "Business expansion"
}
```

#### Approve/Reject Loan (Approver)
```http
POST /api/v1/loans/approve
Authorization: Bearer <token>
Content-Type: application/json

{
  "loanId": 1,
  "approved": true,
  "remarks": "Approved based on credit history"
}
```

#### Get Loan Details
```http
GET /api/v1/loans/{loanId}
Authorization: Bearer <token>
```

#### Get Customer Loans
```http
GET /api/v1/loans/customer/{customerId}
Authorization: Bearer <token>
```

#### Get Loans by Status
```http
GET /api/v1/loans/status/{status}
Authorization: Bearer <token>
```

Status options: `DRAFT`, `PENDING_APPROVAL`, `APPROVED`, `REJECTED`, `DISBURSED`, `ACTIVE`, `CLOSED`, `DEFAULTED`

### Repayments

#### Record Repayment
```http
POST /api/v1/loans/repayment
Authorization: Bearer <token>
Content-Type: application/json

{
  "loanId": 1,
  "amount": 5000,
  "paymentMethod": "MPESA",
  "transactionReference": "MPE123456",
  "remarks": "Monthly payment"
}
```

#### Get Loan Repayments
```http
GET /api/v1/loans/{loanId}/repayments
Authorization: Bearer <token>
```

### Reports

#### Daily Report
```http
GET /api/v1/reports/daily?date=2024-01-15
Authorization: Bearer <token>
```

#### Weekly Report
```http
GET /api/v1/reports/weekly?weekStart=2024-01-15
Authorization: Bearer <token>
```

#### Monthly Report
```http
GET /api/v1/reports/monthly?year=2024&month=1
Authorization: Bearer <token>
```

#### Custom Report
```http
GET /api/v1/reports/custom?startDate=2024-01-01T00:00:00&endDate=2024-01-31T23:59:59
Authorization: Bearer <token>
```

#### Dashboard Statistics
```http
GET /api/v1/reports/dashboard
Authorization: Bearer <token>
```

#### Get Arrears (Overdue Loans)
```http
GET /api/v1/reports/arrears
Authorization: Bearer <token>
```

#### Get Paid Loans
```http
GET /api/v1/reports/paid
Authorization: Bearer <token>
```

## 👥 User Roles & Permissions

### CUSTOMER
- Register and login
- View own loans
- Make repayments

### LOAN_OFFICER
- Initiate loans for customers
- View all customers
- Generate reports

### APPROVER
- Approve or reject loans
- View all loans
- Generate reports

### ADMIN
- All permissions
- System administration

## 🔐 Default Users

The system comes with pre-configured users for testing:

| Email | Password | Role |
|-------|----------|------|
| admin@loanapp.com | Admin@123 | ADMIN |
| officer@loanapp.com | Officer@123 | LOAN_OFFICER |
| approver@loanapp.com | Approver@123 | APPROVER |

**⚠️ Change these passwords in production!**

## 📱 M-Pesa Integration

### Setup Daraja API
1. Register at [Safaricom Daraja Portal](https://developer.safaricom.co.ke/)
2. Create an app to get Consumer Key and Secret
3. Configure Lipa Na M-Pesa Online (STK Push)
4. Set up B2C (Business to Customer) for disbursements
5. Update the configuration in `application.yml`

### Disbursement Flow
1. Loan gets approved by an Approver
2. System automatically calls M-Pesa B2C API
3. Money is sent directly to customer's phone
4. Transaction ID is recorded in the loan record

### Repayment Flow
1. Customer receives STK push prompt
2. Customer enters M-Pesa PIN
3. System receives callback with transaction details
4. Loan balance is automatically updated

## 📊 Database Schema

### Main Tables
- `users` - Customer and employee records
- `loans` - Loan applications and details
- `loan_repayments` - Payment transactions
- `transaction_logs` - Audit trail of all transactions

## 🚀 Deployment

### Production Checklist
- [ ] Change all default passwords
- [ ] Update JWT secret with a strong key
- [ ] Configure production database
- [ ] Set up M-Pesa production credentials
- [ ] Enable HTTPS
- [ ] Configure proper logging
- [ ] Set up monitoring and alerts
- [ ] Configure backup strategy
- [ ] Set up rate limiting
- [ ] Review and update CORS settings

### Docker Deployment
```dockerfile
FROM openjdk:17-jdk-slim
WORKDIR /app
COPY target/loan-application-system-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Build and run:
```bash
docker build -t loan-app .
docker run -p 8080:8080 --env-file .env loan-app
```

## 🧪 Testing

Run tests:
```bash
mvn test
```

## 📝 Logging

Logs are written to:
- Console: Real-time application logs
- File: `logs/loan-application.log`

## 🤝 Support

For issues or questions, contact your development team or create an issue in the repository.

## 📄 License

Proprietary - All rights reserved

---

**Note**: This system handles sensitive financial data. Ensure proper security measures are in place before deploying to production.