# Vehicle Parking Management and Ticketing System (JDBC)

## Aim
To implement a Java-JDBC solution for tracking vehicle entry and exit times to manage slot availability and calculate parking fees.

## Abstract
This application tracks the real-time availability of parking slots. When a vehicle enters, a timestamped record is inserted into the database. Upon exit, the JDBC application updates the record, calculates the total parked duration, and computes the final fee.

## Features
- **JDBC completely**: Utilizes raw JDBC `Connection`, `Statement`, `PreparedStatement` and `ResultSet` to interact directly with MySQL.
- **Relational Integrity**: `Tickets` properly relate `Vehicles` to specific `ParkingSlots`.
- **Automated setup**: Code executes table creation and seating mock slots during the first start up.
- **Dynamic Fee tracking**: Fee and timing logic leverage SQL `CURRENT_TIMESTAMP` and `TIMESTAMPDIFF`. Rates are dynamically pulled from the `database.properties` file.

## Setup Instructions

### Pre-Requisite
1. Java 11 or higher installed (`java -version`).
2. Maven installed (`mvn -version`).
3. MySQL server running locally.

### Database Configuration
Before running, create your database in MySQL:
```sql
CREATE DATABASE IF NOT EXISTS parking_db;
```

Update your connection credentials inside `src/main/resources/database.properties`:
```properties
db.url=jdbc:mysql://localhost:3306/parking_db?createDatabaseIfNotExist=true&useSSL=false
db.user=root
db.password=your_password
```

### Running the application via Maven
You can execute standard maven goals to test the application natively.

1. Compile and Package the application (build fat jar):
```bash
mvn clean compile package
```

2. Run the application:
```bash
java -jar target/VehicleParkingSystem-1.0-SNAPSHOT-jar-with-dependencies.jar
```

Alternatively run via Maven plugin:
```bash
mvn exec:java -Dexec.mainClass="com.parking.Main"
```
