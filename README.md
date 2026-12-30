# Product Inventory Management

A web application that imports product inventory from an Excel file and shows it on a dashboard with stock age and summary figures.

| Layer | Technology |
| --- | --- |
| Frontend | Angular 22, Angular Material, served by Nginx |
| Backend | Java 27, Spring Boot 4.2, Apache POI |
| Database | PostgreSQL 18, schema managed by Flyway |

## Deploy locally

The only requirement is Docker with Compose, such as [Docker Desktop](https://www.docker.com/products/docker-desktop/). Java, Node.js and PostgreSQL run in containers, so you do not install them.

1. Start Docker, then clone this repository and open its folder:

   ```bash
   git clone https://github.com/nishit321/product-inventory-management.git
   cd product-inventory-management
   ```

2. Build and start the application. The first build downloads the dependencies, so it takes longer than later ones.

   ```bash
   docker-compose up --build -d
   ```

   If `docker-compose` is not found, use `docker compose` (with a space) in every command.

3. Check that `db` and `backend` are `healthy` and `frontend` is `Up`:

   ```bash
   docker-compose ps
   ```

4. Open <http://localhost:8080>.

| Task | Command |
| --- | --- |
| Follow the logs | `docker-compose logs -f` |
| Stop, keeping the data | `docker-compose down` |
| Stop and delete all imported data | `docker-compose down -v` |

**Port 8080 already in use?** Copy `.env.example` to `.env`, set `APP_PORT` to a free port such as `8090`, repeat step 2 and open that port instead.

## Test the application

Start with an empty database, click **Import Data** and upload the files from `samples/` in this order:

| File | Expected result |
| --- | --- |
| `1-valid.xlsx` | 36 of 36 rows imported. The cards show 36 products and a total value of $1,799,424.37. |
| `1-valid.xlsx` again | 0 of 36 imported. Every row is reported as a duplicate, and the existing data is unchanged. |
| `2-formulas.xlsx` | 3 of 6 imported. The others report `#DIV/0!`, a circular reference and an unknown function. |
| `3-duplicates.xlsx` | 2 of 3 imported. Row 3 repeats the SKU and purchase date of row 2. |
| `4-invalid-rows.xlsx` | 1 of 6 imported. The others list each invalid cell and the reason. |
| `5-missing-columns.xlsx` | The file is rejected because Unit Price and Quantity are missing. |

The cards now show 42 products and a total value of $1,802,522.95. Average stock age depends on today's date.

Then click any column header to sort, and use the controls below the table to change page or page size. **Download sample** on the page gives the same file as `1-valid.xlsx`.

## Excel file format

Use the first sheet of an `.xlsx` file, with these headers above the data. Columns can be in any order, and extra columns are ignored.

| Column | Type | Rule | Example |
| --- | --- | --- | --- |
| Product SKU | Text | Required, at most 100 characters | `SKU-0001` |
| Product Name | Text | Required, at most 255 characters | `Desk Lamp` |
| Category | Text | Required, at most 100 characters | `Furniture` |
| Purchase Date | Text | **`yyyy-MM-dd`**, not in the future | `2025-01-31` |
| Unit Price | Currency | Zero or more, rounded to 2 decimals | `24.99` |
| Quantity | Number | Whole number, zero or more | `10` |

- **Purchase Date** also accepts `yyyy/MM/dd`, `d-MMM-yyyy` (`31-Jan-2025`), `d MMM yyyy` (`31 Jan 2025`) and real Excel date cells. Dates like `05/01/2025` are rejected because they could mean May or January. If your files use them, set the right format in `IMPORT_DATE_FORMATS`.
- **Product SKU + Purchase Date** must be unique. SKUs are case-sensitive.
- Any cell can contain a formula.
- A file can have at most 10,000 data rows and 5 MB.

## Settings

All settings are optional. Copy `.env.example` to `.env` to change them, then run `docker-compose up -d`. The database settings only apply when the database is first created.

| Setting | Default | Purpose |
| --- | --- | --- |
| `APP_PORT` | `8080` | Port of the web application |
| `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | `inventory` | Database credentials. Change the password outside local use. |
| `TZ` | `UTC` | Time zone that defines "today" for stock age |
| `IMPORT_DATE_FORMATS` | see `.env.example` | Accepted formats for text dates |

## How an import works

1. **File check:** the file must be a readable `.xlsx` of at most 5 MB, with all six columns and 1 to 10,000 data rows. Otherwise the whole file is rejected.
2. **Formula evaluation:** formulas are recalculated by the backend. Excel errors, circular references and unsupported functions are reported for that cell.
3. **Row validation:** every invalid cell is reported with its row, column and reason.
4. **Duplicate check:** SKU + purchase date is compared within the file and against saved products. A unique constraint in the database covers simultaneous uploads.
5. **Save:** valid rows are saved in one transaction, and the others are listed on the dashboard.

## Architecture

```text
Browser -> Nginx (Angular files, /api proxy) -> Spring Boot -> PostgreSQL
```

Only the Nginx port is published. Both applications are organised by feature, with shared code kept separate.

```text
backend/src/main/java/com/inventory/
  common/               Error handling, page response, clock
  product/              Entity, repository, service, sorting; web/ has the controller
  productimport/        Import workflow, row mapping, cell validation
    excel/              The only code that uses Apache POI
    web/                Upload controller
frontend/src/app/
  core/                 Converts API failures to readable errors
  shared/               Stat card, paging types, utilities
  features/inventory/
    data/               API client, models, and the store that holds page state
    dashboard/          The page; the other folders are its components
```

### API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/products/import` | Import a file (multipart field `file`) |
| `GET` | `/api/products?page=0&size=10&sort=productSku,asc` | Sorted page of products with stock age |
| `GET` | `/api/products/categories` | Categories for the filter |
| `GET` | `/api/products/summary` | Summary card figures |

Filtering, sorting and pagination all run in the database, so the browser only receives one page. Any table column can be used in `sort`, and `size` is at most 100. The list accepts these optional filters, which are combined:

| Filter | Matches |
| --- | --- |
| `search` | Text contained in the SKU or name, ignoring case |
| `category` | Exact category |
| `purchasedFrom`, `purchasedTo` | Purchase date range, such as `2025-01-31`, including both ends |
| `minPrice`, `maxPrice` | Unit price range, including both ends |

Errors use the standard problem detail format (RFC 9457).

## Development

Run the automated tests from the repository root. The backend tests start a temporary PostgreSQL through Docker, so Java and Maven are not needed locally. The frontend tests need Node.js 24.

```bash
# Backend
docker run --rm -v "$PWD/backend":/w -w /w -v inventory-m2:/root/.m2 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.10.3-eclipse-temurin-27 mvn verify

# Frontend
cd frontend && npm ci && npm test -- --watch=false
```

The backend command is for Docker Desktop. On Linux, add `--add-host=host.docker.internal:host-gateway`.

For frontend work with live reload, start the application with Docker, then run `npm ci` and `npm start` in `frontend/` and open <http://localhost:4200>. API calls go to port 8080.

## Decisions

The brief leaves these points open. The first four were raised with the customer, who left the database, the handling of invalid rows and the date format to us, and asked for new uploads to add to the existing data.

| Question | Decision |
| --- | --- |
| Which database? | PostgreSQL, so data survives restarts and the unique rule is enforced |
| Some rows are invalid or duplicated? | Import the good rows and report the rest |
| Second upload? | Adds to existing data; existing products are never overwritten |
| Which date format? | `yyyy-MM-dd`, plus a few unambiguous formats. See [Excel file format](#excel-file-format). |
| Total number of products? | Counts rows, so a SKU bought on two dates counts twice |
| Average stock age? | Simple average across rows, not weighted by quantity |
| Do filters change the summary card? | No, it always covers the whole inventory |
| File type and currency? | `.xlsx` and USD |

---

## Original requirements

Converted from `Full-Stack-dev-technical-test.pdf`.

Create a simple Product Inventory Management application that will read an Excel file with the following columns:

| Column | Type |
| --- | --- |
| Product SKU | Text |
| Product Name | Text |
| Category | Text |
| Purchase Date | Text |
| Unit Price | Currency |
| Quantity | Number |

**Product SKU + Purchase Date combination should be unique.**

You need to create a web application:

1. **Backend:** any technology of your choice. Preferred: Java (latest release), Spring Boot.
2. **Frontend:** any JS framework of your choice. Preferred: Angular (latest release).

**The application should run via docker-compose.**

### Backend application requirements

- Implement proper error handling for duplicate entries and evaluating formulas in Excel
- Add basic data validation for Excel format

### Frontend application requirements

- **Dashboard Page** should consist of a sortable, paginated table displaying the uploaded Excel entries
- Additionally it should also display **Stock Age (Days)**
  - Age = days between today and purchase date
- There should be an **Import Data** button prominently displayed to upload the Excel file
- Include a simple summary card showing:
  - Total number of products
  - Total inventory value (Unit Price × Quantity)
  - Average stock age
