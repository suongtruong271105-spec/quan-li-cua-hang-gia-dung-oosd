
package com.householdstore.initializer;

import org.salespointframework.core.DataInitializer;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class UserDataInitializer implements DataInitializer {

    private static final Logger LOG =
            LoggerFactory.getLogger(UserDataInitializer.class);

    private final UserAccountManagement userAccountManagement;

    public UserDataInitializer(
            UserAccountManagement userAccountManagement) {

        this.userAccountManagement = userAccountManagement;
    }

    @Override
    public void initialize() {

        // Khởi tạo tài khoản quản lý
        if (userAccountManagement
                .findByUsername("manager").isEmpty()) {

            userAccountManagement.create(
                "manager",
                UnencryptedPassword.of("Manager123"),
                Role.of("MANAGER")
            );

            LOG.info("Created default manager account.");
        }

        // Khởi tạo tài khoản nhân viên
        if (userAccountManagement
                .findByUsername("staff").isEmpty()) {

            userAccountManagement.create(
                "staff",
                UnencryptedPassword.of("Staff123"),
                Role.of("STAFF")
            );

            LOG.info("Created default staff account.");
        }

        if (userAccountManagement.findByUsername("staff2").isEmpty()) {

            userAccountManagement.create(
                "staff2",
                UnencryptedPassword.of("123"),
                Role.of("STAFF")
            );
        }
    }
}
