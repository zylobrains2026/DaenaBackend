# Production Deployment Checklist

## ✅ Pre-Deployment Status

### Flyway Migration Setup
- [x] **V1__initial_schema.sql created** - Complete database schema with 20+ tables
- [x] **Flyway enabled** - `spring.flyway.enabled=true`
- [x] **Hibernate in validate mode** - `spring.jpa.hibernate.ddl-auto=validate`
- [x] **Migration location configured** - `spring.flyway.locations=classpath:db/migration`

### Testing
- [x] **23 JUnit tests passing**
  - 1 BackendApplicationTests
  - 3 AuthControllerTest
  - 5 OrderNumberGeneratorTest
  - 7 CategoryServiceTest
  - 7 JwtTokenProviderTest

### Configuration Files
- [x] **application.properties** - Development config (with hardcoded values)
- [x] **application-prod.properties** - Production config (using environment variables)
- [x] **.env.production.example** - Template for environment variables
- [x] **Dockerfile** - Multi-stage containerized deployment
- [x] **docker-compose.yml** - Container orchestration
- [x] **deploy.sh** - Linux/Mac deployment script
- [x] **deploy.cmd** - Windows deployment script
- [x] **.gitignore updated** - Excludes .env files and secrets

---

## 🚨 Critical Security Actions Required

### 1. Generate JWT Secret
```bash
# Generate secure 256-bit key
node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"
```

**Current Issue:** `application.properties` has placeholder JWT secret
```properties
❌ jwt.secret=your-super-secret-jwt-key-change-this-in-production-must-be-at-least-256-bits-long
```

### 2. Secure Database Credentials
**Current Issue:** Hardcoded database password in `application.properties`
```properties
❌ spring.datasource.password=${DATABASE_PASSWORD}
```

**Action:** Use environment variable `${DATABASE_PASSWORD}` in production

### 3. Update Stripe Keys to Production
**Current Issue:** Test keys in `application.properties`
```properties
❌ stripe.api.secret-key=${STRIPE_SECRET_KEY}
```

**Action:** Get production keys from Stripe Dashboard

### 4. Disable SQL Logging
**Current Issue:** All SQL queries are logged
```properties
❌ spring.jpa.show-sql=true
❌ spring.jpa.properties.hibernate.format_sql=true
```

**Fixed in:** `application-prod.properties` (both set to `false`)

### 5. Remove Dev Mode Currency Forcing
**Current Issue:** Forces USD currency
```properties
❌ app.dev.force-currency=USD
```

**Fixed in:** `application-prod.properties` (removed)

---

## 📋 Deployment Steps

### Option A: Traditional JAR Deployment

#### Step 1: Set Environment Variables
```bash
# Linux/Mac - Create .env.production
export DATABASE_URL="jdbc:postgresql://db.sapfspjpiemuxnkqrkno.supabase.co:5432/postgres"
export DATABASE_USERNAME="postgres"
export DATABASE_PASSWORD="your_secure_password"
export JWT_SECRET="$(openssl rand -base64 32)"
export STRIPE_SECRET_KEY="sk_live_your_production_key"
export STRIPE_PUBLISHABLE_KEY="pk_live_your_production_key"
export STRIPE_WEBHOOK_SECRET="whsec_your_webhook_secret"
export S3_BUCKET_NAME="deanaharlande-products"
export S3_REGION="ap-south-1"
export AWS_ACCESS_KEY_ID="your_aws_key"
export AWS_SECRET_ACCESS_KEY="your_aws_secret"
export MAIL_USERNAME="noreply@deanaharlande.com"
export MAIL_PASSWORD="your_app_password"

# Windows - Use set command
set DATABASE_URL=jdbc:postgresql://...
set JWT_SECRET=your_generated_secret
# ... etc
```

#### Step 2: Run Flyway Baseline (First Time Only)
```bash
# If production database already has tables
./mvnw flyway:baseline -Dspring.profiles.active=prod

# Windows
mvnw.cmd flyway:baseline -Dspring.profiles.active=prod
```

#### Step 3: Build Production JAR
```bash
./mvnw clean package -DskipTests

# Windows
mvnw.cmd clean package -DskipTests
```

#### Step 4: Deploy
```bash
java -jar target/backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod

# Or use deployment script
./deploy.sh build
./deploy.sh run

# Windows
deploy.cmd build
deploy.cmd run
```

---

### Option B: Docker Deployment (Recommended)

#### Step 1: Create .env.production
```bash
# Copy template
cp .env.production.example .env.production

# Edit with real values
nano .env.production
```

#### Step 2: Build and Run
```bash
# Build Docker image
docker-compose build

# Start container
docker-compose up -d

# Check logs
docker-compose logs -f backend

# Check health
curl http://localhost:8080/api/auth/test
```

#### Step 3: Verify Migration
```bash
# Enter container
docker exec -it deanaharlande-backend sh

# Check Flyway status
./mvnw flyway:info -Dspring.profiles.active=prod
```

---

## 🔍 Post-Deployment Verification

### 1. Health Check
```bash
curl http://your-domain.com/api/auth/test
# Expected: "Auth endpoint is working!"
```

### 2. Database Migration Status
```bash
./mvnw flyway:info -Dspring.profiles.active=prod
```

Expected output:
```
+-----------+---------+---------------------+------+---------------------+---------+----------+
| Category  | Version | Description         | Type | Installed On        | State   | Undoable |
+-----------+---------+---------------------+------+---------------------+---------+----------+
|           | 1       | initial schema      | SQL  | 2024-12-15 10:30:00 | Success | No       |
+-----------+---------+---------------------+------+---------------------+---------+----------+
```

### 3. Test API Endpoints
```bash
# Products
curl http://your-domain.com/api/products/collection-highlights
curl http://your-domain.com/api/products/new-arrivals
curl http://your-domain.com/api/products/best-sellers

# Categories
curl http://your-domain.com/api/categories

# Currencies
curl http://your-domain.com/api/currencies/supported

# Admin (with auth token)
curl -H "Authorization: Bearer YOUR_JWT_TOKEN" \
     http://your-domain.com/api/admin/products
```

### 4. Test File Upload (S3)
```bash
curl -X POST http://your-domain.com/api/admin/files/upload \
     -H "Authorization: Bearer YOUR_JWT_TOKEN" \
     -F "file=@test-image.jpg" \
     -F "type=product"
```

### 5. Test Email Notifications
```bash
# Trigger password reset email
curl -X POST http://your-domain.com/api/auth/forgot-password \
     -H "Content-Type: application/json" \
     -d '{"email":"test@example.com"}'
```

---

## 🚨 Troubleshooting

### Issue: "Schema-validation: missing table [users]"
**Solution:**
```bash
# Run Flyway baseline
./mvnw flyway:baseline -Dspring.profiles.active=prod
./mvnw spring-boot:run -Dspring.profiles.active=prod
```

### Issue: "Invalid JWT signature"
**Solution:** JWT_SECRET environment variable not set or changed
```bash
# Verify secret is set
echo $JWT_SECRET

# Regenerate tokens after secret change
```

### Issue: "Could not connect to database"
**Solution:** Check database URL and credentials
```bash
# Test connection with psql
psql "$DATABASE_URL"

# Or
psql -h db.sapfspjpiemuxnkqrkno.supabase.co -U postgres -d postgres
```

### Issue: "S3 Access Denied"
**Solution:** Check IAM permissions
```bash
# Test AWS credentials
aws s3 ls s3://$S3_BUCKET_NAME --region $S3_REGION

# Required IAM permissions:
# - s3:PutObject
# - s3:GetObject
# - s3:DeleteObject
```

### Issue: "Email sending failed"
**Solution:** Check SMTP credentials and app-specific password
```bash
# For Gmail, enable 2FA and create app-specific password
# https://support.google.com/accounts/answer/185833

# Test SMTP connection
telnet smtp.gmail.com 587
```

---

## 🎯 Performance Tuning

### Database Connection Pool
Add to `application-prod.properties`:
```properties
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=20000
```

### JVM Memory Settings
```bash
# Adjust based on server resources
java -Xms512m -Xmx2048m -XX:+UseG1GC \
     -jar target/backend-0.0.1-SNAPSHOT.jar \
     --spring.profiles.active=prod
```

### Database Indexes
```sql
-- Add indexes for frequently queried columns
CREATE INDEX idx_products_slug ON products(slug);
CREATE INDEX idx_products_category_id ON products(category_id);
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_product_variants_product_id ON product_variants(product_id);
```

---

## 📊 Monitoring

### Application Logs
```bash
# Docker
docker logs -f deanaharlande-backend

# Traditional
tail -f logs/spring.log
```

### Database Monitoring
```sql
-- Active connections
SELECT count(*) FROM pg_stat_activity;

-- Slow queries
SELECT pid, now() - query_start as duration, query
FROM pg_stat_activity
WHERE state = 'active'
ORDER BY duration DESC
LIMIT 10;

-- Database size
SELECT pg_size_pretty(pg_database_size('postgres'));

-- Table sizes
SELECT 
    schemaname,
    tablename,
    pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) AS size
FROM pg_tables
WHERE schemaname = 'public'
ORDER BY pg_total_relation_size(schemaname||'.'||tablename) DESC;
```

### S3 Usage
```bash
# Check bucket size
aws s3 ls s3://$S3_BUCKET_NAME --summarize --human-readable --recursive

# List recent uploads
aws s3 ls s3://$S3_BUCKET_NAME --recursive | sort | tail -20
```

---

## 🔄 Rollback Procedure

### Rollback Application
```bash
# Stop current version
docker-compose down

# Checkout previous version
git checkout v1.0.0

# Rebuild and deploy
docker-compose up -d --build
```

### Rollback Database (Emergency Only)
```bash
# Restore from backup
psql $DATABASE_URL < /backups/db-backup-20241215.sql

# Or use Supabase point-in-time recovery
# (Available in Supabase Pro plan)
```

---

## 📝 Final Checklist Before Going Live

- [ ] All environment variables set on production server
- [ ] JWT secret is secure 256-bit key (not placeholder)
- [ ] Database credentials are secure (not hardcoded)
- [ ] Stripe production keys configured
- [ ] S3 bucket created and accessible
- [ ] Email SMTP working and tested
- [ ] Flyway baseline executed successfully
- [ ] All 23 tests passing: `./mvnw test`
- [ ] Production build successful: `./mvnw clean package`
- [ ] Health check endpoint responding: `/api/auth/test`
- [ ] All API endpoints tested with real data
- [ ] File upload to S3 tested
- [ ] Email notifications tested (password reset, order confirmation)
- [ ] Payment flow tested with Stripe test mode first
- [ ] SSL certificate configured (HTTPS)
- [ ] CORS configured for frontend domain
- [ ] Firewall rules configured (allow port 8080 or 443)
- [ ] Database backup strategy in place
- [ ] Monitoring tools configured (logs, alerts)
- [ ] Load testing completed
- [ ] Security audit performed

---

## 🎉 You're Ready for Production!

**Current Status:**
- ✅ Flyway migrations in place
- ✅ 23 JUnit tests passing
- ✅ Production configuration ready
- ✅ Deployment scripts created
- ✅ Docker setup complete
- ⚠️ **Need to set environment variables**
- ⚠️ **Need to run Flyway baseline**
- ⚠️ **Need to verify all endpoints**

**Next Actions:**
1. Generate secure JWT secret
2. Set all environment variables
3. Run Flyway baseline
4. Build and deploy
5. Verify all endpoints
6. Monitor for 24-48 hours

**📞 Support:**
- Flyway docs: https://flywaydb.org/documentation/
- Spring Boot docs: https://docs.spring.io/spring-boot/
- Docker docs: https://docs.docker.com/

---

**🚀 Deploy command:**
```bash
# Quick start
./deploy.sh build && ./deploy.sh run

# Docker
docker-compose up -d
```
