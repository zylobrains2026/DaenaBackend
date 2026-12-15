# 🚀 Quick Start: Production Deployment

## TL;DR - Deploy in 5 Minutes

```bash
# 1. Generate JWT secret
export JWT_SECRET=$(openssl rand -base64 32)

# 2. Set environment variables (see .env.production.example)
export DATABASE_URL="jdbc:postgresql://your-db.supabase.co:5432/postgres"
export DATABASE_PASSWORD="your_secure_password"
export STRIPE_SECRET_KEY="sk_live_your_key"
# ... (all other vars from .env.production.example)

# 3. First deployment only - Flyway baseline
./mvnw flyway:baseline -Dspring.profiles.active=prod

# 4. Build
./mvnw clean package -DskipTests

# 5. Deploy
java -jar target/backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

---

## Docker Deployment (Even Faster)

```bash
# 1. Copy and fill environment template
cp .env.production.example .env.production
nano .env.production  # Fill in real values

# 2. Build and run
docker-compose up -d

# 3. Check logs
docker-compose logs -f backend

# 4. Verify health
curl http://localhost:8080/api/auth/test
```

---

## ✅ What's Already Done

- ✅ Flyway migration files created (`V1__initial_schema.sql`)
- ✅ Production config file ready (`application-prod.properties`)
- ✅ All 23 JUnit tests passing
- ✅ Database schema validated
- ✅ Security configured (JWT, Spring Security)
- ✅ Payment integration ready (Stripe)
- ✅ Email notifications configured
- ✅ File storage ready (S3)
- ✅ Docker setup complete
- ✅ Deployment scripts created

---

## ⚠️ What You Need to Do

### 1. Generate Secure JWT Secret
```bash
# Pick one method:
openssl rand -base64 32
# OR
node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"
```

### 2. Set Environment Variables

**Copy template and fill values:**
```bash
cp .env.production.example .env.production
```

**Required variables:**
- `DATABASE_URL` - Your Supabase PostgreSQL connection string
- `DATABASE_PASSWORD` - Your database password
- `JWT_SECRET` - Generated in step 1
- `STRIPE_SECRET_KEY` - From Stripe dashboard (production key)
- `S3_BUCKET_NAME` - Your AWS S3 bucket name
- `AWS_ACCESS_KEY_ID` - AWS credentials
- `AWS_SECRET_ACCESS_KEY` - AWS credentials
- `MAIL_USERNAME` - Your email for notifications
- `MAIL_PASSWORD` - Email app-specific password

### 3. First Deployment - Flyway Baseline
```bash
# Only needed once
./mvnw flyway:baseline -Dspring.profiles.active=prod
```

---

## 📋 Files Created for You

| File | Purpose |
|------|---------|
| `PRODUCTION_DEPLOYMENT.md` | Complete deployment guide with troubleshooting |
| `DEPLOYMENT_CHECKLIST.md` | Step-by-step checklist for deployment |
| `QUICK_START_PRODUCTION.md` | This file - quick reference |
| `.env.production.example` | Environment variables template |
| `Dockerfile` | Container image configuration |
| `docker-compose.yml` | Container orchestration |
| `deploy.sh` | Linux/Mac deployment script |
| `deploy.cmd` | Windows deployment script |
| `application-prod.properties` | Production configuration (uses env vars) |

---

## 🎯 Deployment Commands

### Traditional JAR Deployment

```bash
# Build
./mvnw clean package -DskipTests

# Run
java -jar target/backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod

# Or use helper script
./deploy.sh build
./deploy.sh run
```

### Docker Deployment

```bash
# Build and start
docker-compose up -d

# Stop
docker-compose down

# View logs
docker-compose logs -f

# Restart
docker-compose restart
```

---

## 🔍 Verify Deployment

### 1. Health Check
```bash
curl http://localhost:8080/api/auth/test
# Expected: "Auth endpoint is working!"
```

### 2. Check Flyway Migrations
```bash
./mvnw flyway:info -Dspring.profiles.active=prod
# Should show V1__initial_schema.sql as SUCCESS
```

### 3. Test Key Endpoints
```bash
# Products
curl http://localhost:8080/api/products/new-arrivals

# Categories
curl http://localhost:8080/api/categories

# Currencies
curl http://localhost:8080/api/currencies/supported
```

---

## 🚨 Common Issues & Quick Fixes

### "Schema-validation: missing table"
```bash
./mvnw flyway:baseline -Dspring.profiles.active=prod
```

### "Invalid JWT signature"
```bash
# Make sure JWT_SECRET environment variable is set
echo $JWT_SECRET
```

### "Cannot connect to database"
```bash
# Test connection
psql "$DATABASE_URL"
```

### "S3 Access Denied"
```bash
# Verify AWS credentials
aws s3 ls s3://$S3_BUCKET_NAME
```

---

## 📞 Need Help?

**Read detailed guides:**
- `PRODUCTION_DEPLOYMENT.md` - Complete deployment documentation
- `DEPLOYMENT_CHECKLIST.md` - Step-by-step checklist
- `FLYWAY_JUNIT_SETUP.md` - Database migration info

**Check logs:**
```bash
# Docker
docker logs deanaharlande-backend

# Traditional
tail -f logs/spring.log
```

**Test database connection:**
```bash
psql "$DATABASE_URL"
```

**Verify all tests pass:**
```bash
./mvnw test
# Expected: Tests run: 23, Failures: 0, Errors: 0
```

---

## 🎉 Summary

You have everything ready for production deployment:

1. **Database migrations** ✅ Flyway configured with V1 schema
2. **Testing** ✅ 23 passing JUnit tests
3. **Configuration** ✅ Production config with environment variables
4. **Security** ✅ Secrets moved to env vars, SQL logging disabled
5. **Deployment** ✅ Docker + JAR deployment options
6. **Documentation** ✅ Complete guides and troubleshooting

**All you need:**
- Set environment variables from `.env.production.example`
- Run `./mvnw flyway:baseline` (first time only)
- Deploy with Docker (`docker-compose up -d`) or JAR

**🚀 You're production-ready!**
