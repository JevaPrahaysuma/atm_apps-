# ATM CLI

A command line simulation of an ATM interacting with a retail bank, written in plain Java 21
with no runtime dependencies. JUnit 5 is used for the tests only.

## Requirements

- JDK 21 or newer, with `java` on the `PATH` (or `JAVA_HOME` set).
- Internet access on the first run: the Maven Wrapper downloads Maven 3.9.9 and JUnit.
  You do not need to install Maven yourself.

## Running

```bash
./start.sh
```

`start.sh` builds the application quietly (`./mvnw package`, tests skipped so it starts fast) and
then starts the CLI. Build output is shown only if the build fails. All data is kept in memory, so
**each run starts with an empty bank**.

On Windows, run it from Git Bash or WSL. You can also build with `mvnw.cmd package` and then
run `java -jar target/atm.jar`.

Commands can also be piped in, which is useful for scripting:

```bash
printf 'login Alice\ndeposit 100\nlogout\n' | ./start.sh
```

## Commands

| Command                      | Description                                                      |
|------------------------------|------------------------------------------------------------------|
| `login [name]`               | Logs in as this customer, creating the customer if they do not exist |
| `deposit [amount]`           | Deposits this amount; outstanding debts are repaid first        |
| `withdraw [amount]`          | Withdraws this amount (cannot exceed the balance)                |
| `transfer [target] [amount]` | Transfers this amount to the target customer                     |
| `logout`                     | Logs out of the current customer                                 |
| `help`                       | Lists all commands *(extra)*                                     |
| `exit`                       | Logs out and closes the ATM *(extra; end of input works too)*    |

### Example session

```
$ login Alice
Hello, Alice!
Your balance is $0

$ deposit 100
Your balance is $100

$ logout
Goodbye, Alice!

$ login Bob
Hello, Bob!
Your balance is $0

$ deposit 80
Your balance is $80

$ transfer Alice 50
Transferred $50 to Alice
Your balance is $30

$ transfer Alice 100
Transferred $30 to Alice
Your balance is $0
Owed $70 to Alice

$ deposit 30
Transferred $30 to Alice
Your balance is $0
Owed $40 to Alice

$ logout
Goodbye, Bob!

$ login Alice
Hello, Alice!
Your balance is $210
Owed $40 from Bob

$ transfer Bob 30
Your balance is $210
Owed $10 from Bob

$ logout
Goodbye, Alice!

$ login Bob
Hello, Bob!
Your balance is $0
Owed $10 to Alice

$ deposit 100
Transferred $10 to Alice
Your balance is $90

$ logout
Goodbye, Bob!
```

This exact session is checked by an automated test
(`AtmCliIntegrationTest.reproducesTheSampleSessionFromTheProblemStatement`).

### Errors

Invalid input never stops the application. The command is rejected with no side effects, an
`Error: ...` line explains why, and the next command can be typed. For example:

```
$ withdraw 50
Error: You are not logged in. Use 'login [name]' first

$ login Alice
Hello, Alice!
Your balance is $0

$ deposit 12.345
Error: Invalid amount '12.345'. Use a positive number with at most 2 decimals, e.g. 100 or 12.50

$ withdraw 50
Error: Insufficient funds: cannot withdraw $50, your balance is $0
```

## Testing

```bash
./mvnw test          # Windows: mvnw.cmd test
```

The test suite covers:

- **Unit tests**: `Money` parsing, formatting and arithmetic; customer name validation; session
  state; command-line tokenizing; and every `Bank` rule (transfers, debts, FIFO repayment,
  cascading repayment, conservation of money).
- **Integration tests**: `AtmCliIntegrationTest` drives the whole application through its text
  interface. It replays the sample session byte for byte and feeds it many invalid inputs.

## Design

```
com.bank.atm
├── Main                     entry point: wires stdin/stdout to the CLI
├── cli                      text interface (input parsing, output wording)
│   ├── AtmCli               read-eval-print loop and error handling policy
│   ├── CommandLine          tokenizes one input line
│   ├── Command              one interface per command; returns a CommandResult and does no I/O
│   ├── CommandRegistry      name → command lookup, also used by help
│   ├── AccountPresenter     all user-facing wording in one place
│   └── command/             Login, Deposit, Withdraw, Transfer, Logout, Help, Exit
├── session/AtmSession       who is logged in
├── domain                   business rules, with no knowledge of the CLI
│   ├── Bank                 domain service: deposit / withdraw / transfer / debt settlement
│   ├── Money                immutable BigDecimal value object (exact cents, never negative)
│   ├── Customer             identity + balance (only Bank can change the balance)
│   ├── DebtLedger           who owes whom, kept in insertion order for FIFO repayment
│   └── *Result, AccountSummary, Debt   immutable records describing outcomes
├── repository               CustomerRepository interface + in-memory implementation
└── exception                AtmException hierarchy for expected, user-facing failures
```

Key decisions:

- **Layering.** The domain knows nothing about the console. Commands translate text into domain
  calls, and `AccountPresenter` translates results back into text. Another front end (REST, GUI)
  could reuse `Bank` unchanged.
- **Open for extension.** A new command is one new `Command` class plus one `register(...)` line.
  A persistent store is a new `CustomerRepository` implementation.
- **Commands return output instead of printing it.** This keeps them pure and easy to test, and
  `AtmCli` is the only class that does I/O.
- **Money is a value object on `BigDecimal`.** Floating point is never used for money. Input is
  checked against a strict pattern, so `1e3`, `-5`, `1,000` and `NaN` are all rejected.
- **Rich results instead of `void`.** For example, `TransferResult` states how much was offset
  against debt, how much was actually moved and how much became new debt, so the CLI can describe
  exactly what happened.
- **Exceptions.** `AtmException` subclasses are expected failures, and their message is shown to the
  user. Any other exception is a bug: it is logged to stderr, the user sees a generic message, and
  the session continues.
- **Atomic operations.** Each `Bank` operation validates everything before changing any state and
  is `synchronized`. A failed command leaves no partial changes, and the bank would stay
  consistent if several sessions ever shared it.

## Business rules and assumptions

The problem statement leaves several cases open. These are the rules implemented, derived from
the sample session where possible:

1. **Transfer beyond the balance creates a debt.** The available balance is transferred, and the
   shortfall is recorded as a debt to the target (sample: `transfer Alice 100` with $30).
2. **Deposits repay debts first.** Repayments are printed as `Transferred $X to Y`, and only the
   remainder increases the balance (sample: `deposit 30` while owing $70).
3. **Transferring to someone who owes you cancels their debt first.** No money moves in that case
   (sample: Alice `transfer Bob 30` while Bob owes $40 leaves Alice's balance at $210 and Bob's
   debt at $10). If the amount exceeds the debt, the debt is cleared and only the excess is paid
   from the balance.
4. **Incoming transfers also repay the recipient's own debts.** This is not shown in the sample.
   It makes credits behave the same way whether they come from a deposit or a transfer, and it
   keeps the invariant *a customer who owes money has a zero balance*. Repayment can cascade along
   a chain of debts (A pays B, B then pays C). This always ends, because total debt shrinks with
   each step.
5. **Multiple creditors are repaid oldest debt first (FIFO).**
6. **There is no limit on how much can be owed.** The specification does not mention one. A credit
   limit would be a small check in `Bank.transfer`.
7. **Withdrawals cannot exceed the balance** and never create debt (an ATM cannot hand out money
   the customer does not have). They fail with an error and nothing changes.
8. **The transfer target must already exist.** Customers are only created by `login`, so a typo
   cannot silently create an account. Transferring to yourself is rejected.
9. **Amounts** must be positive, with at most 2 decimals and at most 15 integer digits. Whole
   amounts are displayed without decimals (`$100`) and others with cents (`$12.50`).
10. **Customer names are case-insensitive** (`alice` logs in as `Alice`) and keep the spelling used
    when the customer was registered. Names are 1–32 characters: letters or digits, plus
    `_ . ' -` after the first character.
11. **Only one customer can be logged in at a time.** `login` while logged in is rejected
    (`logout` first), and a rejected login does not register anyone.
12. **Command names are case-insensitive,** extra whitespace is ignored, blank lines are skipped,
    and a wrong number of arguments shows the command's usage.

### Idempotency

A real ATM talks to the bank over a network. If the response to `withdraw 50` is lost, the ATM
cannot tell whether the bank applied it, and a blind retry could dispense or debit twice. For this
reason `Bank` offers `deposit`, `withdraw` and `transfer` overloads that take an
`IdempotencyKey`, chosen by the client per business intent (for example `atm-17/txn-000123`):

- Same key, same request: the original result is returned and nothing is applied again.
- Same key, different request (other amount, customer or operation): rejected with
  `IdempotencyConflictException`.
- Failed operations are not remembered. They changed nothing, so a retry runs again.
- The last 10,000 keys are kept (bounded memory). A production system would store them in a
  persistent table with a retention period longer than any client's retry window.

`login` is naturally idempotent: logging in twice with the same name never creates a second
customer. `logout` changes nothing when repeated; it only reports that nobody is logged in.

The interactive CLI deliberately uses the overloads **without** a key. A person who types
`deposit 100` twice means to deposit twice, and the problem statement gives no way to label a
command as a retry. Deduplicating identical commands would therefore be wrong.
`BankIdempotencyTest` covers the keyed API.

### Deviations from the sample output

- The sample prints `your balance is $30` once with a lower-case `y`. That looks like a typo, so
  the application always prints `Your balance is ...`.
- Extra output, which the statement allows: a welcome line at start-up, a `$ ` prompt, a blank
  line after each response for readability, `Error: ...` messages, and the `help` and `exit`
  commands.
