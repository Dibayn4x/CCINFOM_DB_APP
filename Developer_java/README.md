# Cogs: Developer Records and Customer Game Ownership Report (Banzon)

## SQL files (run in this order)
1. `schema.sql`: the users table (already made by the group)
2. `sql/developers.sql`: the developers table and 10 sample developers
3. `sql/test_stub_other_tables.sql`: TEST ONLY sample games, library and purchases.
   Skip this once the real tables are done.

`sql/developer_queries.sql` is not run. It lists all the SQL used, for the documentation.

## Java files
| File | What it does |
|---|---|
| `db/DBConnection.java` | Connects to the database |
| `model/Developer.java` | Holds one developer and their games |
| `dao/DeveloperDAO.java` | Add, rename, delete, view and list developers |
| `report/CustomerOwnershipReport.java` | Customer Game Ownership Report |
| `DeveloperDemo.java` | Runs everything to test it |

## How to run
1. Add the MySQL JDBC driver (`mysql-connector-j`). Maven users: it's already in `pom.xml`.
2. Put your MySQL password in `DBConnection.java`.
3. Run `DeveloperDemo.java`.
