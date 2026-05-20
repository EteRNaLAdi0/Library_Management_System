# Environment Setup Guide

## Requirements

- Java 21
- Maven
- MySQL 8+
- A browser

## MySQL Import

```bash
mysql -u root -p < database/schema.sql
```

## PowerShell Environment Variables

```powershell
$env:DB_USER="root"
$env:DB_PASSWORD="your_mysql_password"
$env:DB_URL="jdbc:mysql://localhost:3306/library_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:APP_PORT="8080"
```

## Run

```bash
mvn compile exec:java
```

Open:

```text
http://localhost:8080
```

## npm Install Commands

No npm commands are required for this version because the frontend is static HTML/CSS/JavaScript and the backend is Java-only.

## Demo Credentials

```text
Admin:   admin@library.com / admin123
Student: rahul@student.com / student123
```
