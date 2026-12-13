package console;

import exception.EmsException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import validation.Validator;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

/**
 * Utility class to handle console user input safely.
 * Belongs to Module 2 (Event Management).
 *
 * Prevents common Scanner newline/buffer issues by consistently reading full lines
 * and parsing them. Validates input formats and types without crashing.
 */
public class ConsoleInput {

    private static final Scanner SCANNER = new Scanner(System.in);

    private ConsoleInput() {
        // Utility class; prevent instantiation
    }

    /**
     * Reads a non-empty string from the console.
     * Continues prompting until the user provides non-whitespace text.
     *
     * @param prompt The message displayed to the user
     * @return Valid non-empty trimmed string
     */
    public static String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println(">> Error: Input cannot be empty. Please enter a valid value.");
        }
    }

    /**
     * Reads a valid positive integer (> 0).
     * Continues prompting until a valid integer greater than 0 is entered.
     *
     * @param prompt The message displayed to the user
     * @return Positive integer value
     */
    public static int readPositiveInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value > 0) {
                    return value;
                }
                System.out.println(">> Error: Value must be a positive number greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println(">> Error: Invalid number format. Please enter digits only.");
            }
        }
    }

    /**
     * Reads a valid Event ID (positive integer).
     *
     * @param prompt The message displayed to the user
     * @return Valid event ID (> 0)
     */
    public static int readValidEventId(String prompt) {
        return readId(prompt, "event");
    }

    /**
     * A check applied to a value typed by the user. Throw ValidationException or
     * ResourceNotFoundException to make the console explain the problem and ask again.
     */
    @FunctionalInterface
    public interface InputCheck<T> {
        void check(T value) throws EmsException;
    }

    /**
     * Reads a numeric ID. Re-prompts with "Invalid <label> ID." until a positive number is entered.
     */
    public static int readId(String prompt, String label) {
        return readPositiveInt(prompt, "Invalid " + label + " ID.");
    }

    /**
     * Reads a positive integer, showing the given message for any invalid input.
     */
    public static int readPositiveInt(String prompt, String errorMessage) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine();
            try {
                return Validator.parsePositiveInt(input, errorMessage);
            } catch (ValidationException e) {
                System.out.println(">> Error: " + e.getMessage());
            }
        }
    }

    /**
     * Reads a positive integer and applies an extra check (e.g. "category exists").
     * Invalid or rejected values are explained and the user is asked again. Other errors
     * (such as a database failure) are passed to the caller so the loop cannot spin forever.
     */
    public static int readPositiveInt(String prompt, String errorMessage, InputCheck<Integer> check)
            throws EmsException {
        while (true) {
            int value = readPositiveInt(prompt, errorMessage);
            try {
                check.check(value);
                return value;
            } catch (ValidationException | ResourceNotFoundException e) {
                System.out.println(">> Error: " + e.getMessage());
            }
        }
    }

    /**
     * Reads a line of text and validates it. The user is asked again until the check passes.
     * Database failures are passed to the caller.
     */
    public static String readValidated(String prompt, InputCheck<String> check) throws EmsException {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().trim();
            try {
                check.check(input);
                return input;
            } catch (ValidationException | ResourceNotFoundException e) {
                System.out.println(">> Error: " + e.getMessage());
            }
        }
    }

    /**
     * Reads a date (DD-MM-YYYY) and applies an extra check (e.g. "not in the past").
     */
    public static LocalDate readDate(String prompt, InputCheck<LocalDate> check) throws EmsException {
        while (true) {
            LocalDate date = readDate(prompt);
            try {
                check.check(date);
                return date;
            } catch (ValidationException e) {
                System.out.println(">> Error: " + e.getMessage());
            }
        }
    }

    /**
     * Reads a date in DD-MM-YYYY format and converts it to a LocalDate.
     * Validates both the format and the real-world calendar validity (e.g., leap years, days in month).
     *
     * @param prompt The message displayed to the user
     * @return Valid LocalDate object
     */
    public static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().trim();
            try {
                // Strict parsing (rejects e.g. 31-02-2026) via the shared validator
                return Validator.parseDate(input);
            } catch (ValidationException e) {
                System.out.println(">> Error: " + e.getMessage());
            }
        }
    }

    /**
     * Reads an integer menu choice within a specified range [min, max].
     *
     * @param prompt The message displayed to the user
     * @param min    Minimum valid option number
     * @param max    Maximum valid option number
     * @return Valid integer choice within range
     */
    public static int readMenuChoice(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = SCANNER.nextLine().trim();
            try {
                int choice = Integer.parseInt(input);
                if (choice >= min && choice <= max) {
                    return choice;
                }
                System.out.println(">> Error: Please select an option between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println(">> Error: Invalid choice. Please enter a valid number.");
            }
        }
    }

    /**
     * Prints a numbered menu and returns the text of the chosen option.
     * Used so that each role can be shown only its own options.
     */
    public static String readOption(List<String> options) {
        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i));
        }
        System.out.println("====================================");
        int choice = readMenuChoice("Enter your choice (1-" + options.size() + "): ", 1, options.size());
        return options.get(choice - 1);
    }

    /**
     * Reads a Yes/No confirmation from the user.
     * Accepts 'Y', 'YES', 'N', 'NO' (case-insensitive).
     *
     * @param prompt The message displayed to the user
     * @return true if user confirmed with Yes, false if No
     */
    public static boolean readConfirmation(String prompt) {
        while (true) {
            System.out.print(prompt + " (Y/N): ");
            String input = SCANNER.nextLine().trim().toUpperCase();
            if (input.equals("Y") || input.equals("YES")) {
                return true;
            } else if (input.equals("N") || input.equals("NO")) {
                return false;
            }
            System.out.println(">> Error: Please answer with 'Y' (Yes) or 'N' (No).");
        }
    }
}
