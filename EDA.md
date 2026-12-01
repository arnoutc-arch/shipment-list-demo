# Shipment List Demo

## Event-Driven Shipment Processing with Validation, EventBridge, Lambda and SQS

This project demonstrates a modern event-driven architecture implemented using:

- Spring Boot
- Amazon EventBridge
- AWS Lambda
- Amazon SQS
- JSON Schema Validation
- Dead Letter Queues (DLQ)
- Terraform
- LocalStack

The solution validates shipment events before allowing them to be consumed by downstream systems.

---

# Business Scenario

A logistics organisation receives shipment requests through an API.

Before shipment data can be consumed by downstream systems:

- the event must be validated
- invalid events must be quarantined
- valid events must be distributed to multiple independent consumers

This solution implements that pattern using EventBridge, Lambda and SQS.

---

# Architecture

```text
                     +----------------+
                     | Shipment API   |
                     | Spring Boot    |
                     +--------+-------+
                              |
                              |
                              v
                  +----------------------+
                  | shipment-raw-bus     |
                  | EventBridge          |
                  +----------+-----------+
                             |
                             |
                             v
                +-------------------------+
                | Validation Lambda       |
                | JSON Schema Validation  |
                +-----------+-------------+
                            |
          +-----------------+----------------+
          |                                  |
          | Valid                            | Invalid
          |                                  |
          v                                  v

+------------------------+      +--------------------------+
| shipment-validated-bus |      | shipment-validation-dlq |
+-----------+------------+      +--------------------------+
            |
            |
            +-------------------------------+
            |               |               |
            v               v               v

   +---------------+ +---------------+ +---------------+
   | Audit Queue   | | Export Queue  | | Download Queue|
   +---------------+ +---------------+ +---------------+

           Audit           Export           Download
         Consumer         Consumer          Consumer
```

---

# Components

## Shipment API

The Shipment API is implemented using Spring Boot.

The API receives shipment creation requests and publishes shipment events to EventBridge.

### Endpoint

```http
POST /api/shipment
```

### Example Request

```json
{
  "shipmentId": "26c09286-a00c-11ed-a8fc-0242ac128551",
  "recipient": {
    "name": "Lila Cator Torres",
    "address": {
      "postalCode": "SE171EQ",
      "street": "Mawes House",
      "number": "1207",
      "city": "London",
      "additionalInfo": ""
    }
  },
  "sender": {
    "name": "Warehouse Elephant & Castle London",
    "address": {
      "postalCode": "SE17 15SE",
      "street": "Southwark",
      "number": "15",
      "city": "London",
      "additionalInfo": "new shipment with light blue barbauls"
    }
  },
  "weight": 12.5,
  "imageLink": null,
  "status": "CREATED",
  "createdAt": "2026-12-01T21:37:33Z"
}
```

---

## shipment-raw-bus

The raw EventBridge bus receives all shipment events from the API.

No validation is performed at this stage.

Event Type:

```text
ShipmentCreated
```

---

## Validation Lambda

The Lambda function performs:

1. Receives events from the raw EventBridge bus
2. Extracts the shipment payload
3. Validates against a JSON Schema
4. Republishes valid events
5. Sends invalid events to the DLQ

Lambda:

```text
shipment-event-validator
```

---

## JSON Schema Validation

The validator loads:

```text
schema/shipment-created-schema.json
```

Example:

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "title": "ShipmentCreated",
  "type": "object",
  "required": [
    "shipmentId",
    "sender",
    "recipient",
    "status",
    "createdAt"
  ]
}
```

---

## Validation DLQ

Queue:

```text
shipment-validation-dlq
```

Invalid events are routed here.

Example validation failure:

```json
{
  "validationError": "required property 'status' not found",
  "originalEvent": "{...}"
}
```

This allows invalid events to be investigated without impacting downstream consumers.

---

## shipment-validated-bus

Only validated shipment events are published to this EventBridge bus.

Successful validation prevents invalid events from entering the downstream ecosystem.

---

## Consumer Queues

### Audit Queue

Purpose:

```text
Maintain shipment audit history
```

Queue:

```text
shipment-audit-queue
```

---

### Export Queue

Purpose:

```text
Export validated shipments
to external partners
```

Queue:

```text
shipment-export-queue
```

---

### Download Queue

Purpose:

```text
Generate downloadable
shipment artefacts
```

Queue:

```text
shipment-download-queue
```

---

# Prerequisites

Required software:

- Java 17
- Maven
- Docker Desktop
- LocalStack
- Terraform
- Bruno (optional)

Verify installations:

```bash
java -version
mvn -version
terraform version
docker version
```

---

# Running the Solution

## 1. Start LocalStack

```bash
lstk start
```

or

```bash
lstk start -d
```

---

## 2. Deploy Infrastructure

```bash
cd terraform

lstk terraform init

lstk terraform apply --auto-approve
```

Expected resources:

```text
shipment-raw-bus

shipment-validated-bus

shipment-event-validator

shipment-audit-queue

shipment-export-queue

shipment-download-queue

shipment-validation-dlq
```

---

## 3. Start Spring Boot Application in LocalStack

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Verify:

```text
Started ShipmentListDemoApplication
```

---

# Demonstration Walkthrough

---

## Demonstration 1 - Happy Path

### Step 1 - Create Shipment

Use Bruno to create a shipment.

Request:

```json
{
  "shipmentId": "26c09286-a00c-11ed-a8fc-0242ac128557",
  "recipient": {
    "name": "Arnout Cator",
    "address": {
      "postalCode": "SE171EQ",
      "street": "Mawes House",
      "number": "1207",
      "city": "London",
      "additionalInfo": ""
    }
  },
  "sender": {
    "name": "Warehouse Elephant & Castle London",
    "address": {
      "postalCode": "SE17 15SE",
      "street": "Southwark",
      "number": "15",
      "city": "London",
      "additionalInfo": "new shipment with light yellow barbauls"
    }
  },
  "weight": 12.5,
  "imageLink": null,
  "status": "CREATED",
  "createdAt":"2026-12-01T17:48:14Z"

}
```

---

### Step 2 - Observe Event Publication

Application log:

```text
Published shipment event
```

The event is sent to:

```text
shipment-raw-bus
```

---

### Step 3 - Observe Validation

Lambda log:

```text
Shipment event validated successfully
```

and:

```text
PutEventsResponse(FailedEntryCount=0)
```

This demonstrates successful schema validation.

---

### Step 4 - Verify Fan-Out

Pause consumers temporarily.

Check queue contents:

```bash
lstk aws sqs receive-message \
  --queue-url \
  https://localhost.localstack.cloud:4566/000000000000/shipment-audit-queue
```

Repeat for:

```text
shipment-download-queue
shipment-export-queue
```

Expected:

```json
{
  "Messages": [...]
}
```

This demonstrates EventBridge fan-out.

---

### Step 5 - Re-enable Consumers

Restart the application with consumers enabled.

Create another shipment.

Observe:

```text
AuditConsumer
ExportConsumer
DownloadConsumer
```

processing the same validated event independently.

---

## Demonstration 2 - Validation Failure

### Step 1 - Create Invalid Shipment
Remove from the payload in Bruno: status and createdAt

Submit:

```json
{
  "shipmentId": "26c09286-a00c-11ed-a8fc-0242ac128558",
  "recipient": {
    "name": "Arnout Cator",
    "address": {
      "postalCode": "SE171EQ",
      "street": "Mawes House",
      "number": "1207",
      "city": "London",
      "additionalInfo": ""
    }
  },
  "sender": {
    "name": "Warehouse Elephant & Castle London",
    "address": {
      "postalCode": "SE17 15SE",
      "street": "Southwark",
      "number": "15",
      "city": "London",
      "additionalInfo": "new shipment with light turquoise barbauls"
    }
  },
  "weight": 12.5,
  "imageLink": null
}
```

---

### Step 2 - Observe Validation Failure

Lambda:

```text
Shipment validation failed
```

Example validation error:

```text
required property 'recipient' not found
```

---

### Step 3 - Check Dead Letter Queue

```bash
lstk aws sqs receive-message \
  --queue-url \
  https://localhost.localstack.cloud:4566/000000000000/shipment-validation-dlq
```

Example:

```json
{
  "validationError":
    "required property 'recipient' not found",

  "originalEvent":
    "{...}"
}
```

---

### Step 4 - Show Downstream Protection

Verify:

```text
shipment-audit-queue
shipment-export-queue
shipment-download-queue
```

received no messages.

This demonstrates that invalid events never reach downstream systems.

---

# Useful Commands

## List EventBridge Buses

```bash
lstk aws events list-event-buses
```

---

## List EventBridge Rules

```bash
lstk aws events list-rules \
  --event-bus-name shipment-validated-bus
```

---

## Inspect EventBridge Rule Targets

```bash
lstk aws events list-targets-by-rule \
  --rule shipment-created \
  --event-bus-name shipment-validated-bus
```

---

## Inspect SQS Messages

```bash
lstk aws sqs receive-message \
  --queue-url <QUEUE_URL>
```

---

## Invoke Validation Lambda

```bash
lstk aws lambda invoke \
  --function-name shipment-event-validator \
  --cli-binary-format raw-in-base64-out \
  --payload file://payload.json \
  response.json
```

---

## View Lambda Logs

```bash
lstk logs shipment-event-validator
```

---

## View Queue Counts

```bash
lstk aws sqs get-queue-attributes \
  --queue-url <QUEUE_URL> \
  --attribute-names \
  ApproximateNumberOfMessages \
  ApproximateNumberOfMessagesNotVisible
```

---

# Architectural Patterns Demonstrated

## Event Validation Gateway

Events are validated before reaching consumers.

---

## Dead Letter Queue

Invalid events are isolated and retained for investigation.

---

## Event Fan-Out

A single event is distributed to multiple consumers.

---

## Loose Coupling

Consumers are independent and can evolve separately.

---

## Event Replay Readiness

DLQ content can be repaired and replayed.

---

## Local Cloud Development

The entire solution runs locally using:

- LocalStack
- Terraform
- Spring Boot
- Maven

without requiring an AWS account.

---

# Demonstration Outcome

This demo successfully demonstrates:

✅ Shipment creation

✅ EventBridge integration

✅ Lambda-based JSON Schema validation

✅ Dead Letter Queue handling

✅ EventBridge event republishing

✅ Event fan-out

✅ Independent consumers

✅ Fully local AWS development using LocalStack

✅ Production-ready event-driven architecture patterns