#!/bin/bash

# =====================================================
# Production Deployment Script
# =====================================================
# Usage: ./deploy.sh [baseline|build|run]

set -e  # Exit on error

PROFILE="prod"
JAR_NAME="backend-0.0.1-SNAPSHOT.jar"
JAR_PATH="target/$JAR_NAME"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Function to print colored output
print_step() {
    echo -e "${GREEN}==>${NC} $1"
}

print_error() {
    echo -e "${RED}ERROR:${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}WARNING:${NC} $1"
}

# Check if .env.production exists
check_env_vars() {
    print_step "Checking environment variables..."
    
    required_vars=(
        "DATABASE_URL"
        "DATABASE_USERNAME"
        "DATABASE_PASSWORD"
        "JWT_SECRET"
        "STRIPE_SECRET_KEY"
        "S3_BUCKET_NAME"
        "AWS_ACCESS_KEY_ID"
        "AWS_SECRET_ACCESS_KEY"
        "MAIL_USERNAME"
        "MAIL_PASSWORD"
    )
    
    missing_vars=()
    
    for var in "${required_vars[@]}"; do
        if [ -z "${!var}" ]; then
            missing_vars+=("$var")
        fi
    done
    
    if [ ${#missing_vars[@]} -ne 0 ]; then
        print_error "Missing required environment variables:"
        for var in "${missing_vars[@]}"; do
            echo "  - $var"
        done
        echo ""
        echo "Please set these variables or source .env.production:"
        echo "  export DATABASE_URL=\"jdbc:postgresql://...\""
        echo "  export JWT_SECRET=\"...\""
        echo "  # etc."
        exit 1
    fi
    
    print_step "✓ All required environment variables are set"
}

# Run Flyway baseline
run_baseline() {
    print_step "Running Flyway baseline..."
    ./mvnw flyway:baseline -Dspring.profiles.active=$PROFILE
    print_step "✓ Flyway baseline completed"
}

# Build the application
build_app() {
    print_step "Building production JAR..."
    ./mvnw clean package -DskipTests
    
    if [ ! -f "$JAR_PATH" ]; then
        print_error "JAR file not found at $JAR_PATH"
        exit 1
    fi
    
    print_step "✓ Build completed: $JAR_PATH"
}

# Run the application
run_app() {
    print_step "Starting production server..."
    print_warning "Make sure environment variables are exported!"
    
    java -Xms512m -Xmx2048m \
         -jar "$JAR_PATH" \
         --spring.profiles.active=$PROFILE
}

# Main script logic
case "${1:-}" in
    baseline)
        check_env_vars
        run_baseline
        ;;
    build)
        build_app
        ;;
    run)
        check_env_vars
        if [ ! -f "$JAR_PATH" ]; then
            print_error "JAR not found. Run './deploy.sh build' first"
            exit 1
        fi
        run_app
        ;;
    *)
        echo "Usage: $0 {baseline|build|run}"
        echo ""
        echo "Commands:"
        echo "  baseline  - Run Flyway baseline (first deployment only)"
        echo "  build     - Build production JAR"
        echo "  run       - Run production server"
        echo ""
        echo "Example deployment flow:"
        echo "  1. Set environment variables (export or source .env.production)"
        echo "  2. ./deploy.sh baseline    # First time only"
        echo "  3. ./deploy.sh build"
        echo "  4. ./deploy.sh run"
        exit 1
        ;;
esac
