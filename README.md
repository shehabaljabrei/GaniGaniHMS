# GaniGani Hospital Management System

A Java desktop application developed as a university group project for Object-Oriented Development with Java (OODJ) at Asia Pacific University (APU), Malaysia.

## Overview

The system demonstrates hospital workflows through four user roles: Admin Staff, Medical Manager, Doctor and Patient. It uses a Swing graphical interface and text files to store records locally.

## My contribution

My assigned role in the team was Admin Staff. My work focused on:

- Login and role-based navigation
- User account management (add, edit and delete)
- Hospital asset and facility management
- Department rates and administrative configuration
- Doctor-to-manager assignment

This repository contains the integrated group project, not solely my individual work.

## Technologies

- Java 17 (JDK 17 or compatible newer JDK)
- Java Swing
- Apache Maven
- Apache NetBeans
- Object-oriented programming: abstraction, inheritance, encapsulation and polymorphism
- Local text-file storage

## Running the application

**Windows:** Install a JDK and make sure `java` and `javac` are available on your PATH. Double-click `RUN_HMS.bat`.

**macOS / Linux:** Open a terminal in the project directory and run:

```sh
sh run-hms.sh
```

Both scripts compile the project and copy fictional demo records from `data-demo/` to `data/` when the latter does not exist.

**NetBeans:** Copy the `data-demo` folder as a new folder named `data` inside the project directory if it does not already exist. Open the directory containing `pom.xml` as a Maven project, and run the project.

## Demo accounts

All accounts below are fictional. The shared demo password is `Demo1234`.

| Role | Email |
| --- | --- |
| Admin Staff | admin@example.com |
| Medical Manager | manager@example.com |
| Doctor | doctor@example.com |
| Patient | patient@example.com |

## Project structure

```text
src/main/java/   Java source code and Swing forms
data-demo/       Fictional starter records
data/            Local runtime records (not tracked by Git)
pom.xml          Maven configuration
RUN_HMS.bat      Windows launcher
run-hms.sh       macOS / Linux launcher
```

## Limitations

This is an academic prototype, not a production healthcare system. It stores records and passwords in plain text and does not implement production-grade security or compliance. Do not use real patient records, passwords or other confidential information. Original project records have been excluded.
