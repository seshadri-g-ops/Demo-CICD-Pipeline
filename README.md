# Universal Cart Service

A Spring Boot microservice for managing shopping carts with Firestore backend and automated cart archival using Google Cloud Tasks.

## Features

- **Cart Management**: Create, retrieve, update, and delete shopping carts
- **Cursor-based Pagination**: Efficient pagination for listing carts
- **Idempotency Support**: Prevent duplicate operations using idempotency keys
- **Automated Cart Archival**: Scheduled jobs to archive expired carts using Cloud Scheduler and Cloud Tasks
- **Firestore Integration**: NoSQL database for cart storage
- **OpenAPI Documentation**: Swagger UI for API exploration

## Tech Stack

- Java 21
- Spring Boot 3.5.7
- Google Cloud Firestore
- Google Cloud Tasks
- Google Cloud Scheduler
- Maven
- Lombok

## Prerequisites

- Java 21 or higher
- Maven 3.6+
- Google Cloud Project with Firestore and Cloud Tasks enabled
- gcloud CLI (for deployment)

## Local Development

### Running Locally

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

The application will start on `http://localhost:8081` with the `local` profile.

**Note**: In local mode, Cloud Tasks operations are mocked and will not actually enqueue tasks.

### Accessing Swagger UI

Once the application is running, access the API documentation at:
```
http://localhost:8081/swagger-ui.html
```

## GCP Deployment Setup

### 1. Create Service Accounts

```bash
# Service account for Cloud Scheduler
gcloud iam service-accounts create cart-cloud-scheduler-sa \
  --display-name="Cart Cloud Scheduler Service Account" \
  --project=test-oms-dev

# Service account for Cloud Tasks
gcloud iam service-accounts create cart-cloud-tasks-sa \
  --display-name="Cart Cloud Tasks Service Account" \
  --project=test-oms-dev
```

### 2. Create Cloud Tasks Queue

```bash
gcloud tasks queues create archive-cart-queue \
  --location=asia-southeast1 \
  --project=test-oms-dev
```

### 3. Grant IAM Permissions

```bash
# Allow Cloud Scheduler SA to invoke the service
gcloud run services add-iam-policy-binding universal-cart \
  --member="serviceAccount:cart-cloud-scheduler-sa@test-oms-dev.iam.gserviceaccount.com" \
  --role="roles/run.invoker" \
  --region=asia-southeast1 \
  --project=test-oms-dev

# Allow Cloud Tasks SA to invoke the archive endpoint
gcloud run services add-iam-policy-binding universal-cart \
  --member="serviceAccount:cart-cloud-tasks-sa@test-oms-dev.iam.gserviceaccount.com" \
  --role="roles/run.invoker" \
  --region=asia-southeast1 \
  --project=test-oms-dev

# Grant Cloud Tasks enqueuer permission to the scheduler SA
gcloud projects add-iam-policy-binding test-oms-dev \
  --member="serviceAccount:cart-cloud-scheduler-sa@test-oms-dev.iam.gserviceaccount.com" \
  --role="roles/cloudtasks.enqueuer"
```

### 4. Create Cloud Scheduler Job

```bash
# Replace YOUR_SERVICE_URL with your actual Cloud Run service URL
gcloud scheduler jobs create http scan-expired-carts-job \
  --location=asia-southeast1 \
  --schedule="0 */6 * * *" \
  --uri="https://YOUR_SERVICE_URL/internal/jobs/scan-expired-carts" \
  --http-method=POST \
  --oidc-service-account-email=cart-cloud-scheduler-sa@test-oms-dev.iam.gserviceaccount.com \
  --oidc-token-audience="https://YOUR_SERVICE_URL" \
  --project=test-oms-dev
```

**Important**: The `--oidc-token-audience` must be the full base URL of your service (without the path).

### 5. Verify Configuration

Update `src/main/resources/config/application-dev.yaml` with your environment-specific values:

```yaml
universal-cart:
  jobs:
    archive:
      target-url: https://YOUR_SERVICE_URL/internal/jobs/archive-cart
      queue:
        project-id: test-oms-dev
        location-id: asia-southeast1
        queue-id: archive-cart-queue
        service-account-email: cart-cloud-tasks-sa@test-oms-dev.iam.gserviceaccount.com
```

## API Endpoints

### Cart Management
- `POST /v1/cart` - Create a new cart
- `GET /v1/cart/{cartId}` - Get cart by ID
- `GET /v1/cart` - List all carts (with pagination)
- `PUT /v1/cart/{cartId}` - Update cart
- `DELETE /v1/cart/{cartId}` - Delete cart

### Internal Jobs (Scheduled)
- `POST /internal/jobs/scan-expired-carts` - Scan and enqueue expired carts for archival
- `POST /internal/jobs/archive-cart` - Archive a specific expired cart

## Cart Archival Flow

1. **Cloud Scheduler** triggers `/internal/jobs/scan-expired-carts` every 6 hours
2. The service queries Firestore for carts with `expirationDate <= now()`
3. For each expired cart, a **Cloud Task** is enqueued to `/internal/jobs/archive-cart`
4. Cloud Tasks invokes the archive endpoint with OIDC authentication
5. The cart is moved from the active collection to the archive collection in a Firestore transaction

## Testing

```bash
# Run all tests
mvn test

# Run with coverage
mvn clean test jacoco:report
```

## Troubleshooting

### Cloud Scheduler returns 500 error

**Possible causes**:
- OIDC audience mismatch - ensure `--oidc-token-audience` matches your service base URL
- Missing IAM permissions - verify service accounts have `roles/run.invoker`
- Queue name mismatch - check `queue-id` in application-dev.yaml matches the actual queue name
- Missing configuration - verify all queue properties are set in application.yaml

**Check application logs**:
```bash
gcloud logging read "resource.type=cloud_run_revision AND resource.labels.service_name=universal-cart" \
  --limit=50 \
  --project=test-oms-dev
```

### Cloud Tasks not being created

**Verify**:
- Cloud Tasks queue exists: `gcloud tasks queues describe archive-cart-queue --location=asia-southeast1`
- Service account has `roles/cloudtasks.enqueuer` permission
- Application configuration has correct `project-id`, `location-id`, and `queue-id`

## Configuration Reference

See `src/main/resources/config/application-dev.yaml` for all available configuration options.

## License

Proprietary - test
