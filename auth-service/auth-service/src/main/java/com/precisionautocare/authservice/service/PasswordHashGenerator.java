package com.precisionautocare.authservice;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Scanner;

public class PasswordHashGenerator {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        System.out.print("Enter your new password: ");
        String password = scanner.nextLine();

        String hashedPassword = encoder.encode(password);

        System.out.println("BCrypt hash:");
        System.out.println(hashedPassword);

        scanner.close();
    }
}