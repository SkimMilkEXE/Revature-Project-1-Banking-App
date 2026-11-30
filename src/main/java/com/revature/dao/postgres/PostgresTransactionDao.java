package com.revature.dao.postgres;

import com.revature.config.SQLConnectionFactory;
import com.revature.dao.TransactionDao;
import com.revature.exception.DataAccessException;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class PostgresTransactionDao implements TransactionDao {

    @Override
    public Transaction deposit(int accountId, BigDecimal amount, String description) {
        return inTransaction("Could not deposit to account " + accountId, connection ->
                record(connection, accountId, TransactionType.DEPOSIT, amount, null, null, description));
    }

    @Override
    public Transaction withdraw(int accountId, BigDecimal amount, String description) {
        return inTransaction("Could not withdraw from account " + accountId, connection ->
                record(connection, accountId, TransactionType.WITHDRAWAL, amount, null, null, description));
    }

    @Override
    public Transaction transfer(int fromAccountId, int toAccountId, BigDecimal amount,
                                Integer employeeId, String description) {
        String error = "Could not transfer from account " + fromAccountId + " to account " + toAccountId;
        return inTransaction(error, connection -> {
            Transaction out = record(connection, fromAccountId, TransactionType.TRANSFER_OUT,
                    amount, toAccountId, employeeId, description);
            record(connection, toAccountId, TransactionType.TRANSFER_IN,
                    amount, fromAccountId, employeeId, description);
            return out;
        });
    }

    @Override
    public List<Transaction> findByAccountId(int accountId, TransactionType type, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder("SELECT * FROM transactions WHERE account_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(accountId);
        if (type != null) {
            sql.append(" AND transaction_type = ?");
            params.add(type.name());
        }
        if (from != null) {
            sql.append(" AND created_at >= ?");
            params.add(from);
        }
        if (to != null) {
            // Before the start of the next day, so the whole "to" day is included.
            sql.append(" AND created_at < ?");
            params.add(to.plusDays(1));
        }
        sql.append(" ORDER BY created_at DESC, transaction_id DESC");

        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                List<Transaction> transactions = new ArrayList<>();
                while (rs.next()) {
                    transactions.add(map(rs));
                }
                return transactions;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load transactions for account " + accountId, e);
        }
    }

    /**
     * Changes one account's balance and inserts the matching transaction row, on the caller's connection.
     */
    private Transaction record(Connection connection, int accountId, TransactionType type, BigDecimal amount,
                               Integer relatedAccountId, Integer employeeId, String description)
            throws SQLException {
        boolean moneyIn = type == TransactionType.DEPOSIT || type == TransactionType.TRANSFER_IN;
        BigDecimal change = moneyIn ? amount : amount.negate();

        BigDecimal balanceAfter;
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE accounts SET balance = balance + ? WHERE account_id = ? RETURNING balance")) {
            update.setBigDecimal(1, change);
            update.setInt(2, accountId);
            try (ResultSet rs = update.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Account " + accountId + " does not exist");
                }
                balanceAfter = rs.getBigDecimal("balance");
            }
        }

        String insertSql = "INSERT INTO transactions (account_id, transaction_type, amount, balance_after, "
                + "related_account_id, initiated_by_employee_id, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING *";
        try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
            insert.setInt(1, accountId);
            insert.setString(2, type.name());
            insert.setBigDecimal(3, amount);
            insert.setBigDecimal(4, balanceAfter);
            insert.setObject(5, relatedAccountId, Types.INTEGER);
            insert.setObject(6, employeeId, Types.INTEGER);
            insert.setString(7, description);
            try (ResultSet rs = insert.executeQuery()) {
                rs.next();
                return map(rs);
            }
        }
    }

    /**
     * Runs the work as one JDBC transaction: commits if it all succeeds, rolls back if any step fails.
     */
    private Transaction inTransaction(String errorMessage, SqlWork work) {
        try (Connection connection = SQLConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Transaction result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            // The database's CHECK constraints reject overdrafts and amounts of zero or less.
            throw PostgresErrors.translate(e, errorMessage + ": " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface SqlWork {
        Transaction run(Connection connection) throws SQLException;
    }

    private static Transaction map(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction();
        transaction.setTransactionId(rs.getInt("transaction_id"));
        transaction.setAccountId(rs.getInt("account_id"));
        transaction.setTransactionType(TransactionType.valueOf(rs.getString("transaction_type")));
        transaction.setAmount(rs.getBigDecimal("amount"));
        transaction.setBalanceAfter(rs.getBigDecimal("balance_after"));
        transaction.setRelatedAccountId(rs.getObject("related_account_id", Integer.class));
        transaction.setInitiatedByEmployeeId(rs.getObject("initiated_by_employee_id", Integer.class));
        transaction.setDescription(rs.getString("description"));
        transaction.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return transaction;
    }
}
