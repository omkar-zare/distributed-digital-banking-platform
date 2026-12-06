package com.banking.platform.account.api.repository;

import com.banking.platform.account.api.model.Account;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repository interface for storing bank accounts in the MongoDB database.
 * It provides CRUD operations and other database-related functionality.
 */
public interface AccountRepository extends MongoRepository<Account, String> {
}
