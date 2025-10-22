import java.io.*;
import java.sql.*;
import java.util.*;

public class Main
{
    public static void main(String[] args)
    {
        Scanner scanner = new Scanner(System.in);

        Properties props = new Properties();
        String filePath = "src" + File.separator + "config.properties";

        try (FileInputStream fis = new FileInputStream(filePath))
        {
            props.load(fis);
        } catch (IOException e)
        {
            System.out.println("Could not read config file: " + e.getMessage());
            return;
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password");

        try (Connection conn = DriverManager.getConnection(url, user, password))
        {
            System.out.println("Connection successful!");

            createBooksTable(conn);
            seedBooksIfEmpty(conn);
            createBorrowTable(conn);
            createLoanTable(conn);

            while (true)
            {
                System.out.println("\n--- Library Menu ---");
                System.out.println("1. List all books");
                System.out.println("2. List all available books");
                System.out.println("3. Borrow a book");
                System.out.println("4. Return a book");
                System.out.println("5. Show all borrowers");
                System.out.println("6. Show loan history");
                System.out.println("7. Exit");
                System.out.print("Choose an option: ");

                String choice = scanner.nextLine();

                switch (choice)
                {
                    case "1":
                        System.out.println("\n---Book library (All):---");
                        showAll(conn);
                        break;

                    case "2":
                        System.out.println("\n---Book library (Available to borrow):---");
                        showAvailable(conn);
                        break;

                    case "3":
                        System.out.print("Enter borrower's name: ");
                        String username = scanner.nextLine();
                        borrow(conn, username, scanner);
                        break;

                    case "4":
                        System.out.println("Enter book name: ");
                        returnBook(conn, scanner);
                        break;

                    case "5":
                        System.out.println("\n---List of Borrowers:---");
                        showBorrowers(conn);
                        break;

                    case "6":
                        System.out.println("\n---Loan history:---");
                        showLoanHistory(conn);
                        break;

                    case "7":
                        System.out.println("Exiting...");
                        scanner.close();
                        return;

                    default:
                        System.out.println("Invalid option. Enter 1-7.");
                }
            }

        } catch (SQLException e)
        {
            System.out.println("Connection failed: " + e.getMessage());
        }

    }

    private static void showAll(Connection conn)
    {
        String sql = "SELECT id, title, author, available FROM books ORDER BY id";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                System.out.printf("%d | %s by %s | Available: %s%n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"),
                        rs.getBoolean("available") ? "Yes" : "No");
            }
        }
        catch (SQLException e)
        {
            System.out.println("Error showing all books: " + e.getMessage());
        }
    }

    private static void showAvailable(Connection conn)
    {
        String sql = "SELECT * FROM books WHERE available = true ORDER BY id";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                System.out.printf("%d | %s by %s%n",
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getString("author"));
            }
        }
        catch (SQLException e)
        {
            System.out.println("Error showing available books: " + e.getMessage());
        }
    }

    private static void createBooksTable(Connection conn)
    {
        String sql = """
            CREATE TABLE IF NOT EXISTS books (
                id SERIAL PRIMARY KEY,
                title VARCHAR(100),
                author VARCHAR(100),
                available BOOLEAN
            );
        """;

        try (Statement stmt = conn.createStatement())
        {
            stmt.execute(sql);
            System.out.println("Table 'books' created or already exists.");
        } catch (SQLException e)
        {
            System.out.println("Could not create  table books: " + e.getMessage());
        }
    }

    private static void seedBooksIfEmpty(Connection conn)
    {
        String checkSql = "SELECT COUNT(*) FROM books";

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql))
        {

            if (rs.next() && rs.getInt(1) == 0)
            {
                System.out.println("Seeding books...");

                String insertSql = "INSERT INTO books (title, author, available) VALUES (?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql))
                {
                    conn.setAutoCommit(false);

                    ps.setString(1, "Gone Girl");
                    ps.setString(2, "Gillian Flynn");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.setString(1, "Sharp Objects");
                    ps.setString(2, "Gillian Flynn");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.setString(1, "Dark Places");
                    ps.setString(2, "Gillian Flynn");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.setString(1, "The First Bad Man");
                    ps.setString(2, "Miranda July");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.setString(1, "No One Belongs Here More Than You");
                    ps.setString(2, "Miranda July");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.setString(1, "All Fours");
                    ps.setString(2, "Miranda July");
                    ps.setBoolean(3, true);
                    ps.addBatch();

                    ps.executeBatch();
                    conn.commit();
                    System.out.println("Books inserted.");
                } catch (SQLException e)
                {
                    conn.rollback();
                    System.out.println("Failed to insert books: " + e.getMessage());
                } finally
                {
                    conn.setAutoCommit(true);
                }
            } else
            {
                System.out.println("Books already exist. Skipped seeding.");
            }

        } catch (SQLException e)
        {
            System.out.println("Error checking book count: " + e.getMessage());
        }
    }

    private static void createBorrowTable(Connection conn)
    {
        String sql = """
            CREATE TABLE IF NOT EXISTS borrowers (
                id SERIAL PRIMARY KEY,
                name VARCHAR(100)
            );
        """;

        try (Statement stmt = conn.createStatement())
        {
            stmt.execute(sql);
            System.out.println("Table 'borrowers' created or already exists.");
        } catch (SQLException e)
        {
            System.out.println("Could not create table borrowers: " + e.getMessage());
        }
    }

    private static void createLoanTable(Connection conn)
    {
        String sql = """
            CREATE TABLE IF NOT EXISTS loans (
                id SERIAL PRIMARY KEY,
                book_id INT REFERENCES books(id),
                borrower_id INT REFERENCES borrowers(id),
                loan_date DATE
            );
        """;

        try (Statement stmt = conn.createStatement())
        {
            stmt.execute(sql);
            System.out.println("Table 'loans' created or already exists.");
        } catch (SQLException e)
        {
            System.out.println("Could not create table loans: " + e.getMessage());
        }
    }

    private static int getOrCreateBorrower(Connection conn, String name) throws SQLException
    {
        String selectSql = "SELECT id FROM borrowers WHERE name = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectSql))
        {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            if (rs.next())
            {
                return rs.getInt("id");
            }
        }

        String insertSql = "INSERT INTO borrowers (name) VALUES (?) RETURNING id";
        try (PreparedStatement ps = conn.prepareStatement(insertSql))
        {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            if (rs.next())
            {
                return rs.getInt("id");
            }
            else
            {
                throw new SQLException("Failed to insert new borrower.");
            }
        }
    }

    private static void borrow(Connection conn, String name, Scanner scanner)
    {
        try
        {
            int borrowerId = getOrCreateBorrower(conn, name);

            showAvailable(conn);

            System.out.print("Enter the ID of the book to borrow: ");
            int bookId = Integer.parseInt(scanner.nextLine());

            String checkSql = "SELECT available FROM books WHERE id = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql))
            {
                checkStmt.setInt(1, bookId);
                ResultSet rs = checkStmt.executeQuery();

                if (rs.next())
                {
                    if (!rs.getBoolean("available"))
                    {
                        System.out.println("That book is already borrowed.");
                        return;
                    }
                }
                else
                {
                    System.out.println("Book not found.");
                    return;
                }
            }

            String insertLoan = "INSERT INTO loans (book_id, borrower_id, loan_date) VALUES (?, ?, CURRENT_DATE)";
            String updateBook = "UPDATE books SET available = false WHERE id = ?";

            try (PreparedStatement loanStmt = conn.prepareStatement(insertLoan);
                 PreparedStatement bookStmt = conn.prepareStatement(updateBook))
            {
                loanStmt.setInt(1, bookId);
                loanStmt.setInt(2, borrowerId);
                loanStmt.executeUpdate();

                bookStmt.setInt(1, bookId);
                bookStmt.executeUpdate();

                System.out.println("Book borrowed successfully.");
            }

        }
        catch (SQLException | NumberFormatException e)
        {
            System.out.println("Error during borrowing: " + e.getMessage());
        }
    }

    private static void returnBook(Connection conn, Scanner scanner)
    {
        System.out.print("Enter the book title to return: ");
        String titlePart = scanner.nextLine();

        String searchSql = "SELECT id, title FROM books WHERE title ILIKE ? AND available = false";

        try (PreparedStatement stmt = conn.prepareStatement(searchSql))
        {
            stmt.setString(1, "%" + titlePart + "%");
            ResultSet rs = stmt.executeQuery();

            List<Integer> bookIds = new ArrayList<>();
            int index = 1;

            System.out.println("Matching borrowed books:");
            while (rs.next()) {
                int bookId = rs.getInt("id");
                String title = rs.getString("title");
                bookIds.add(bookId);
                System.out.printf("%d. %s%n", index++, title);
            }

            if (bookIds.isEmpty())
            {
                System.out.println("No borrowed books found matching that title.");
                return;
            }

            System.out.print("Enter the number of the book you want to return: ");
            int choice = Integer.parseInt(scanner.nextLine());

            if (choice < 1 || choice > bookIds.size())
            {
                System.out.println("Invalid choice.");
                return;
            }

            int bookIdToReturn = bookIds.get(choice - 1);

            // Now update the book to mark it as available
            String updateSql = "UPDATE books SET available = true WHERE id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql))
            {
                updateStmt.setInt(1, bookIdToReturn);
                updateStmt.executeUpdate();
                System.out.println("Book returned successfully.");
            }

        } catch (SQLException e)
        {
            System.out.println("Error returning book: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Please enter a valid number.");
        }
    }

    private static void showBorrowers(Connection conn)
    {
        String sql = "SELECT * FROM borrowers ORDER BY id";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                System.out.printf("%d | %s%n", rs.getInt("id"), rs.getString("name"));
            }
        }
        catch (SQLException e)
        {
            System.out.println("Error showing borrowers: " + e.getMessage());
        }
    }

    private static void showLoanHistory(Connection conn)
    {
        String sql = """
        SELECT loans.id, books.title, borrowers.name, loans.loan_date
        FROM loans
        JOIN books ON loans.book_id = books.id
        JOIN borrowers ON loans.borrower_id = borrowers.id
        ORDER BY loans.loan_date DESC;
    """;
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                System.out.printf("Loan ID %d | %s borrowed '%s' on %s%n",
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("title"),
                        rs.getDate("loan_date").toString());
            }
        }
        catch (SQLException e)
        {
            System.out.println("Error showing loan history: " + e.getMessage());
        }
    }
}
