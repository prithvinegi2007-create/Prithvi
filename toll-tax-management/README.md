# Toll Tax Management System

A menu-driven, command-line Toll Tax Management System built with
Python. The application manages vehicle toll collection, yearly passes,
exemption categories, and transaction records. It stores records locally
in JSON files so data can be loaded again when the program is restarted.

------------------------------------------------------------------------

## Features

-   **Password-Protected Access**: Requires an administrator password
    before opening the management menu. Access is denied after three
    incorrect attempts.
-   **Vehicle-Based Toll Collection**: Supports cars, buses, trucks,
    bikes, and rickshaws, with a separate toll rate for each vehicle
    type.
-   **Same-Day Repeat Travel Discount**: A vehicle making another toll
    crossing on the same date is charged half the standard toll.
-   **Yearly Pass Management**: Issues a 365-day pass for a selected
    vehicle type and records its issue and expiry dates.
-   **Pass Verification**: Checks whether a vehicle's yearly pass is
    active or expired.
-   **Exemption Handling**: Supports Army personnel and high-ranking
    government officers. The operator must enter the department/unit and
    card number for an exempt transaction.
-   **Transaction History**: Displays all recorded toll transactions and
    yearly pass issuances.
-   **Record Search**: Filters transaction records by vehicle number,
    date, or both.
-   **Collection Summary**: Calculates total recorded collection,
    including toll payments and yearly pass fees.
-   **JSON Data Storage**: Saves transaction and pass information in
    `tollrecords.json` and `tollpasses.json`.

------------------------------------------------------------------------

## Toll Rates & Yearly Pass Fees

  Vehicle Type     Toll Rate   Yearly Pass Fee
  -------------- ----------- -----------------
  Car                    ₹50           ₹10,000
  Bus                   ₹100           ₹20,000
  Truck                 ₹150           ₹30,000
  Bike                   ₹20            ₹4,000
  Rickshaw               ₹35            ₹7,000

### Toll Rules

-   A vehicle's first regular crossing on a date is charged the standard
    toll rate.
-   A subsequent crossing by the same vehicle on the same date is
    charged half the standard toll.
-   A valid yearly pass makes toll charges free for the covered vehicle.
-   Army personnel and high-ranking government officers are exempt when
    the required department/unit and card number are entered.
-   Yearly passes are valid for 365 days from the issue date.

------------------------------------------------------------------------

## Quick Start (Local)

### Prerequisites

-   Python 3.6 or later
-   A terminal or command prompt

The project uses Python standard-library modules (`json` and `datetime`)
and does not require third-party packages.

### 1. Get the Project

Clone the repository or download the project files, then open a terminal
in the project directory.

### 2. Run the Application

``` bash
python "Toll Tax Management.py"
```

On systems where `python` points to Python 2 or is not configured, use:

``` bash
python3 "Toll Tax Management.py"
```

### 3. Log In

Enter the password configured in the `PWD` variable in the Python source
file. The application allows up to three attempts.

> **Security note:** The current program stores the password directly in
> the source code. Change it before sharing the project, and do not use
> this implementation for production or sensitive deployments without
> adding proper credential handling.

------------------------------------------------------------------------

## Application Menu

After successful login, the application provides these options:

    Option Operation
  -------- --------------------------------------
         1 Show toll rates and yearly pass fees
         2 Collect toll
         3 Issue yearly pass
         4 Check yearly pass
         5 Show all records
         6 Display total collection
         7 Search records
         8 Exit

------------------------------------------------------------------------

## Data Storage

The application uses two JSON files in the current working directory:

  -----------------------------------------------------------------------
  File                                Purpose
  ----------------------------------- -----------------------------------
  `tollrecords.json`                  Stores toll transactions and yearly
                                      pass issuance entries

  `tollpasses.json`                   Stores yearly pass details,
                                      including vehicle type, issue date,
                                      expiry date, and fee
  -----------------------------------------------------------------------

The files are created or updated when the application saves data. If a
file is missing or contains invalid JSON when loaded, the application
starts with an empty collection for that file.

**Important:** Keep these JSON files to retain the application's records
between runs. Back them up regularly if the records are important.

------------------------------------------------------------------------

## Project Structure

``` text
Toll-Tax-Management/
├── README.md
├── Toll Tax Management.py
├── tollrecords.json     # Created by the application when data is saved
└── tollpasses.json      # Created by the application when data is saved
```

------------------------------------------------------------------------

## Technical Details

-   **Language:** Python
-   **Interface:** Command-line interface (CLI)
-   **Persistence:** Local JSON files
-   **Standard Libraries:** `json`, `datetime`

### Limitations

-   The application is designed as a local, single-user command-line
    program.
-   The password is hardcoded in the source file; there is no
    user-management or password-hashing system.
-   JSON files provide basic local persistence, not concurrent or
    centralized database storage.
-   The program does not provide a graphical interface, online payment
    integration, or network-based toll-plaza connectivity.

------------------------------------------------------------------------

## Future Improvements

-   Move credentials to environment variables and implement secure
    password hashing.
-   Add a database such as SQLite or PostgreSQL for more robust record
    management.
-   Introduce a graphical interface or web-based dashboard.
-   Add receipt generation and export options for reports.
-   Add automated tests and stronger validation for dates, vehicle
    numbers, and stored records.

------------------------------------------------------------------------

## License

No license has been specified for this project. Add a license file if
you intend to distribute or reuse the project publicly.
