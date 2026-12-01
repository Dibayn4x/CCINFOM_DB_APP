const mysql = require('mysql2/promise');

module.exports = mysql.createPool({
  host: process.env.DB_HOST || 'localhost',
  user: process.env.DB_USER || 'root',
  password: process.env.DB_PASSWORD || 'PUT YOUR ROOT PASSWORD HERE',
  database: process.env.DB_NAME || 'cogs',
  waitForConnections: true,
  connectionLimit: 10,
});
