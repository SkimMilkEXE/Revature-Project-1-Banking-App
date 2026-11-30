package com.revature.dao.postgres;

import com.revature.config.SQLConnectionFactory;
import com.revature.dao.AccountDao;
import com.revature.exception.DataAccessException;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresAccountDao implements AccountDao {

    @Override
    public Account create(int customerId, AccountType accountType) {
        String sql = "INSERT INTO accounts (customer_id, account_type) VALUES (?, ?) RETURNING *";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setString(2, accountType.name());
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return map(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not open account for customer " + customerId, e);
        }
    }

    @Override
    public Optional<Account> findById(int accountId) {
        String sql = "SELECT * FROM accounts WHERE account_id = ?";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load account " + accountId, e);
        }
    }

    @Override
    public List<Account> findByCustomerId(int customerId) {
        String sql = "SELECT * FROM accounts WHERE customer_id = ? ORDER BY account_id";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Account> accounts = new ArrayList<>();
                while (rs.next()) {
                    accounts.add(map(rs));
                }
                return accounts;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load accounts for customer " + customerId, e);
        }
    }

    @Override
    public boolean updateStatus(int accountId, AccountStatus status) {
        String sql = "UPDATE accounts SET status = ? WHERE account_id = ?";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, accountId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not change status of account " + accountId, e);
        }
    }

    private static Account map(ResultSet rs) throws SQLException {
        Account account = new Account();
        account.setAccountId(rs.getInt("account_id"));
        account.setCustomerId(rs.getInt("customer_id"));
        account.setAccountType(AccountType.valueOf(rs.getString("account_type")));
        account.setBalance(rs.getBigDecimal("balance"));
        account.setStatus(AccountStatus.valueOf(rs.getString("status")));
        account.setOpenedAt(rs.getObject("opened_at", OffsetDateTime.class));
        return account;
    }
}
