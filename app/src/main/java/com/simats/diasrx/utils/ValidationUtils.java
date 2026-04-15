package com.simats.diasrx.utils;

import java.util.regex.Pattern;

public class ValidationUtils {

    // Name: Letters, dots, and spaces only, 2-50 characters
    private static final String NAME_PATTERN = "^[a-zA-Z\\s.]{2,50}$";
    
    // Phone: Exactly 10 digits
    private static final String PHONE_PATTERN = "^[0-9]{10}$";
    
    // Password: Min 6 chars, at least one letter and one number
    private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d@$!%*?&]{6,}$";
    
    // Age: 0 to 120
    private static final String AGE_PATTERN = "^(0|[1-9][0-9]?|120)$";
    
    // Email: Standard email pattern
    private static final String EMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    public static boolean isValidName(String name) {
        return name != null && Pattern.compile(NAME_PATTERN).matcher(name).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && Pattern.compile(PHONE_PATTERN).matcher(phone).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && Pattern.compile(PASSWORD_PATTERN).matcher(password).matches();
    }

    public static boolean isValidAge(String age) {
        return age != null && Pattern.compile(AGE_PATTERN).matcher(age).matches();
    }

    public static boolean isValidEmail(String email) {
        return email != null && Pattern.compile(EMAIL_PATTERN).matcher(email).matches();
    }
}
