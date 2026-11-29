package com.bank.atm;

import com.bank.atm.cli.AtmCli;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Entry point: runs the ATM CLI on standard input and output. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        AtmCli.createDefault(AtmCli.DEFAULT_PROMPT).run(in, out);
    }
}
