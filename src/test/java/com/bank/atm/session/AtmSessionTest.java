package com.bank.atm.session;

import com.bank.atm.domain.Customer;
import com.bank.atm.exception.SessionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtmSessionTest {

    private final AtmSession session = new AtmSession();
    private final Customer alice = new Customer("Alice");

    @Test
    void startsLoggedOut() {
        assertTrue(session.currentCustomer().isEmpty());
        assertThrows(SessionException.class, session::requireCustomer);
        assertThrows(SessionException.class, session::logout);
    }

    @Test
    void loginThenLogout() {
        session.login(alice);
        assertSame(alice, session.requireCustomer());
        assertSame(alice, session.logout());
        assertTrue(session.currentCustomer().isEmpty());
    }

    @Test
    void cannotLoginTwice() {
        session.login(alice);
        assertThrows(SessionException.class, () -> session.login(new Customer("Bob")));
        assertSame(alice, session.requireCustomer());
    }
}
