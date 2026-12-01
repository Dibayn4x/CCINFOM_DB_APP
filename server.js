const express = require('express');
const path = require('path');

const app = express();
app.use(express.json());
app.use(express.static(path.join(__dirname, 'cogs_ui'))); // put index.html in /public

app.use('/api/users', require('./routes/users'));
app.use('/api/transactions', require('./routes/transactions'));
app.use('/api/transaction-details', require('./routes/transactionDetails'));
// Groupmates: add app.use('/api/games', ...), '/api/developers', etc. here

app.listen(3000, () => console.log('Cogs running at http://localhost:3000'));
