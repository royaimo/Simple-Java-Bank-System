package banking;

import org.sqlite.SQLiteDataSource;

import java.io.File;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;

public class Main {

    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        //Pasar los argumentos al ejecutar: Configura en tu IDE los argumentos del
        // programa (por ejemplo: -fileName miBBDD) para que args tenga un valor y no falle al arrancar.
        String fileName = args[1];

        createDatabase(fileName);

        try {
            while (true) {
                System.out.print("""
                        1. Create an account
                        2. Log into account
                        0. Exit
                        """);
                switch (sc.nextInt()) {
                    case 1:
                        createAccount(fileName);
                        break;
                    case 2:
                        logIntoAccount(fileName);
                        break;
                    case 0:
                        System.out.println("Bye!");
                        return;
                    default:
                        System.out.println("Invalid option, choose again");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();

        }

    }

//__________________________ hasta aqui main() --------------------------------


    private static void logIntoAccount(String fileName) {
        int option = 0;

        System.out.println("Enter your card number:");
        String cardNum = sc.next();
        System.out.println("Enter your PIN:");
        String pin = sc.next();

        Map<String, String> account = Account.getAccount(cardNum, pin, fileName);

        if (account.isEmpty()) {
            System.out.println("Wrong card number or PIN!");
        } else {
            System.out.println("You have successfully logged in!");
            boolean exit = false;
            while (!exit) {
                System.out.print("""
                        1. Balance
                        2. Add income
                        3. Do transfer
                        4. Close account
                        5. Log out
                        0. Exit
                        """);
                option = sc.nextInt();
                switch (option) {
                    case 1:
                        //show balance
                        showBalance(cardNum, pin, fileName);
                        break;
                    case 2:
                        //add income
                        addIncome(cardNum, fileName);
                        break;
                    case 3:
                        //do tranfer
                        transferMoney(cardNum, pin, fileName);
                        break;
                    case 4:
                        //close account
                        closeAccount(cardNum,fileName);
                        exit = true;
                        break;
                    case 5:
                        logOut();
                        exit = true;
                        break;
                    case 0:
                        System.out.println("Bye!");
                        System.exit(0);
                        break;
                    default:
                        System.out.println("Invalid OPTION, PLEASE choose again");
                }
            }
        }
    }

    private static void showBalance(String cardNum, String pin, String fileName) {
        Integer balance = Account.getBalance(cardNum, pin, fileName);
        System.out.println("Balance: " + balance);
    }

    private static void addIncome(String cardNum, String fileName) {
        System.out.println("Enter income: ");
        Integer income = Integer.parseInt(sc.next());

        Account.addIncome(cardNum, fileName, income);
    }

    private static void transferMoney(String cardNum, String pin, String fileName) {
        System.out.println("Transfer");
        System.out.println("Enter card number: ");
        String targetCardNumber = sc.next();

        //ver numero cuenta para que no transfiera a la misma
        String originCardNumber = Account.consultCardNumber(cardNum, fileName);
        if (originCardNumber.equals(targetCardNumber)) {
            System.out.println("You can't transfer money to the same account!");
            return;
        }

        boolean isValid = Account.validateLuthNumber(targetCardNumber);
//        System.out.println("Luth validation is valid " + isValid);
        if (!isValid) {
            System.out.println("Probably you made a mistake in the card number. Please try again!");
            return;
        }

        //If the receiver's card number doesn’t exist, you should output:
        // Such a card does not exist.
        boolean existTargetCardNumber = Account.checkReceiversCardExistence(targetCardNumber, fileName);
        if (!existTargetCardNumber) {
            System.out.println("Such a card does not exist.");
            return;
        }

        //asking for the amuount to transfer
        System.out.println("Enter how much money you want to transfer: ");
        int moneyToTransfer = sc.nextInt();

        //ver balance para que no transfiera dinero demas
        Integer accountBalance = Account.getBalance(cardNum, pin, fileName);
        if (moneyToTransfer > accountBalance) {
            System.out.println("Not enough money!");
            return;
        }

        //todo Make the transaction operation
        Account.executeTransaction(originCardNumber, targetCardNumber, moneyToTransfer, fileName);
        System.out.println("Success!");
    }

    private static void createAccount(String fileName) {
        Account account = new Account();
        long accountNum = account.getAccountNum();
        int pin = account.getPin();

        saveCard(accountNum, pin, fileName);

        System.out.println("Your card has been created");
        System.out.println("Your card number:");
        System.out.println(accountNum);
        System.out.println("Your card PIN:");
        System.out.println(pin);
    }

    private static void createDatabase(String fileName) {
        String url = "jdbc:sqlite:" + fileName;

        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);


        try (Connection con = dataSource.getConnection()) {
//            System.out.println("conectado");
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS cards(" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "number TEXT UNIQUE," +
                        "pin TEXT," +
                        "balance INTEGER DEFAULT 0)"
                );
//                System.out.println("statement ejecutado createDatabase()");
//                System.out.println("Ruta exacta: " + new File(fileName).getAbsolutePath());

            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void saveCard(long accountNum, int pin, String fileName) {
        String url = "jdbc:sqlite:" + fileName;

        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        try (Connection cn = dataSource.getConnection()) {

            try (Statement st = cn.createStatement()) {
                st.executeUpdate("INSERT INTO cards(number, pin) values ("
                        + accountNum + ","
                        + pin + ")"
                );
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void logOut() {
        System.out.println("You have successfully logged out!");
    }

    private static void closeAccount(String cardNum, String fileName) {
        Account.closePersonalAccount(cardNum, fileName);
        System.out.println("The account has been closed!");
    }

}
//______________________ hasta aqui clase Main _______________________________


//number = 4000 00(bin) 69 7890 342(accountNum) 9(checkSum)
class Account {
    private final static long BIN = 400000; //Bank Indent. Number(BIN)
    private long accountNum = 0;
    private int checkSum = 0;
    private int pin = 0;

    public Account() {
        try {
            Random random = new Random();
            String accountPart = String.format("%09d", random.nextInt(1_000_000_000));
            checkSum = generateChecksum(BIN + accountPart);

            String number = BIN + accountPart + checkSum;
            this.accountNum = Long.parseLong(number);
            this.pin = createPIN();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private int generateChecksum(String theNumber) {
        int[] digits = new int[theNumber.length()];

        for (int i = 0; i < digits.length; i++) {
            digits[i] = Character.getNumericValue(theNumber.charAt(i));
        }

        //si el numero tiene 15 posiciones, arranca desde digits.length - 1,
        //si tendria 16 posiciones desde digits.length - 2,
        //de esta manera siempre arranca de la posicion 14.
        for (int i = digits.length - 1; i >= 0; i -= 2) {
            digits[i] = digits[i] * 2;
            if (digits[i] > 9) {
                digits[i] = digits[i] - 9;
            }
        }

        //sumo los digitos y debe dar numero % 10 = 0 (multiplos de 10)
        int sum = 0;
        for (Integer i : digits) {
            sum += i;
        }

        // Calculamos cuánto falta para el próximo múltiplo de 10 (evitando que dé 10).
        // checkSum: es el último dígito de la tarjeta, elegido para que la suma total
        // de Luhn sea múltiplo de 10.
        int checkSum = (10 - (sum % 10)) % 10;

        return checkSum;
    }

    public static boolean validateLuthNumber(String number) {
        if (number == null || number.length() != 16) {
            return false;
        }

        //number : 400000844943340 3
        //creo array integer con el tamanio de number
        int[] numbers = new int[number.length()];

        //guardo el number en el array integer, pero trasformandolo de String a Integer
        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = Character.getNumericValue(number.charAt(i));
        }

        //Cuando le pases la tarjeta completa de 16 dígitos para validarla,
        // el último dígito no se multiplica, así que el bucle de multiplicación arrancará
        // en numbers.length - 2
        //number : 400000844943340 3
        for (int i = numbers.length - 2; i >= 0; i -= 2) {
            numbers[i] = numbers[i] * 2;
            if (numbers[i] > 9) {
                numbers[i] = numbers[i] - 9;
            }
        }

        //sumo los digitos y debe dar numero % 10 = 0 (divisores de 10)
        int sum = 0;
        for (Integer i : numbers) {
            sum += i;
        }

        return sum % 10 == 0;
    }

    public static Map<String, String> getAccount(String cardNum, String pin, String fileName) {
        Map<String, String> account = new HashMap<>();

        //1.Configurar la consulta
        String myQuery = "SELECT * FROM cards WHERE number = ? AND pin = ?";

        // 2. Configuras tu dataSource
        String url = "jdbc:sqlite:" + fileName;
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        // Usas dataSource.getConnection() dentro del try-with-resources
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(myQuery);
        ) {
//            System.out.println("conectado getAccount()");

            // Llenas los signos de interrogación (?)
            ps.setString(1, cardNum);
            ps.setString(2, pin);

            // Ejecutas la consulta
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    account.put(rs.getString("number"), rs.getString("pin"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return account;
    }


    public long getAccountNum() {
        return accountNum;
    }

    private int createPIN() {
        return (int) (Math.random() * 9000) + 1000;
    }

    public int getPin() {
        return pin;
    }

    public static Integer getBalance(String cardNum, String pin, String fileName) {
        String query = "SELECT balance FROM cards WHERE number = ? AND pin = ?";

        String url = "jdbc:sqlite:" + fileName;
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        // Usas dataSource.getConnection() dentro del try-with-resources
        Integer balance = 0;
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
        ) {
//            System.out.println("conectado getBalance()");

            // Llenas los signos de interrogación (?)
            ps.setString(1, cardNum);
            ps.setString(2, pin);

            // Ejecutas la consulta
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    balance = rs.getInt("balance");
                    return balance;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return balance;
    }

    public static void addIncome(String cardNum, String fileName, Integer income) {
        String query = "UPDATE cards SET balance = balance + ? WHERE number = ?";
        String url = "jdbc:sqlite:" + fileName;

        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

//            System.out.println("conectado addIncome()");

            ps.setInt(1, income);
            ps.setString(2, cardNum);

            ps.executeUpdate();
            System.out.println("Income was added");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static String consultCardNumber(String cardNum, String fileName) {
        String query = "SELECT number FROM cards WHERE number = ?";

        String url = "jdbc:sqlite:" + fileName;
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        // Usas dataSource.getConnection() dentro del try-with-resources
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
        ) {
//            System.out.println("conectado consultCardNumber()");

            // Llenas los signos de interrogación (?)
            ps.setString(1, cardNum);

            // Ejecutas la consulta
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("number");
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;// si la tarjeta no existe devuelve null
    }

    //checkReceiversCardExistence(targetCardNumber, fileName)
    public static boolean checkReceiversCardExistence(String number, String fileName) {
        String query = "SELECT number FROM cards WHERE number = ?";

        String url = "jdbc:sqlite:" + fileName;

        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
        ) {
            ps.setString(1, number);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    return true;// si la tarjeta existe devuelve true
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;// sino devuelve false
    }

    public static void executeTransaction(String originCardNumber, String targetCardNumber, int moneyToTransfer, String fileName) {
        String queryToRestMoney = "UPDATE cards SET balance = balance - ? WHERE number = ?";
        String queryToAddMoney = "UPDATE cards SET balance = balance + ? WHERE number = ?";

        String url = "jdbc:sqlite:" + fileName;
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);// Inicia la transacción

            try (PreparedStatement restPs = con.prepareStatement(queryToRestMoney);
                 PreparedStatement addPs = con.prepareStatement(queryToAddMoney)) {

                //System.out.println("executing executeTransaction()");

                // 1. Restar dinero al origen
                restPs.setInt(1, moneyToTransfer);
                restPs.setString(2, originCardNumber);
                restPs.executeUpdate();

                addPs.setInt(1, moneyToTransfer);
                addPs.setString(2, targetCardNumber);
                addPs.executeUpdate();

                con.commit();//confirma ambos cambios juntos

            } catch (SQLException ex) {
                con.rollback(); // Deshace todo_ si algo falla
                ex.printStackTrace();
            }
        } catch (
                SQLException e) {
            e.printStackTrace();
        }
    }

    public static void closePersonalAccount(String cardNum, String fileName) {
        String query = "DELETE FROM cards WHERE number = ?";

        String url = "jdbc:sqlite:" + fileName;
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url);

        try(Connection con = dataSource.getConnection();
            PreparedStatement ps = con.prepareStatement(query);
        ){

            ps.setString(1, cardNum);
            ps.executeUpdate();

        }catch (SQLException e){
            e.printStackTrace();
        }
    }
}