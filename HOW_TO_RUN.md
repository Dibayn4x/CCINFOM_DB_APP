# How to run Cogs (Java + MySQL)

## 1. Set up the database
In MySQL Workbench (or the terminal), run these files in this order:
1. `schema.sql`
2. `Developer_sql/developers.sql`
3. `Game_sql/games.sql`
4. `DATABASE/transactions.sql`
5. `DATABASE/transaction_detail.sql`
6. `UserLists_sql/user_lists.sql`

To start over: `DROP DATABASE cogs;` then run them again.

## 2. Connect Java to MySQL
- Put your MySQL password in `Developer_java/DBConnection.java`.
  (Change it back to `PUT YOUR ROOT PASSWORD HERE` before you commit!)
- Add the `mysql-connector-j` jar: Java Projects panel → Referenced Libraries → +.

## 3. Start the app
- Open `Server_java/CogsServer.java` and click **Run** above `main`.
- When the terminal says `Cogs running at http://localhost:3000`, open that address in your browser.
- Sign in with a Steam ID from the users table, e.g. **1001**. Any password works for now.

Stop the server with the trash-can icon in the terminal.

## Who made what
| Folder | Part |
|---|---|
| `Developer_java`, `Developer_sql` | Developers + Customer Ownership Report (Banzon) |
| `Game_java`, `Game_sql` | Games + Game Library, Genre and Purchase reports |
| `UserLists_java`, `UserLists_sql` | Library, Favorites, Wishlist (all members) |
| `Transaction_java`, `DATABASE` | Transactions + Transaction details (Narvasa) |
| `Server_java` | Web server + Users (Aquino) |
| `cogs_ui` | The web page |
