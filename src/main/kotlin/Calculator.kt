package org.example

fun add(a: Double, b: Double): Double = a + b

fun subtract(a: Double, b: Double): Double = a - b

fun multiply(a: Double, b: Double): Double = a * b

fun divide(a: Double, b: Double): Double {
    if (b == 0.0) {
        throw IllegalArgumentException("Cannot divide by zero")
    }
    return a / b
}
fun parseNumber(input: String?): Double? {
    return input?.trim()?.toDoubleOrNull()
}

fun main() {
    println("Welcome to the Kotlin Calculator!")
    println("Type 'quit' at any prompt to exit.")

    while (true) {
        print("Enter first number: ")
        val firstInput = readlnOrNull()?.trim() ?: break
        if (firstInput == "quit") break

        val first = parseNumber(firstInput)
        if (first == null) {
            println("Invalid number. Try again.")
            continue
        }

        print("Enter operator (+, -, *, /): ")
        val operator = readlnOrNull()?.trim() ?: break
        if (operator == "quit") break

        print("Enter second number: ")
        val secondInput = readlnOrNull()?.trim() ?: break
        if (secondInput == "quit") break

        val second = parseNumber(secondInput)
        if (second == null) {
            println("Invalid number. Try again.")
            continue
        }

        try {
            val result = when (operator) {
                "+" -> add(first, second)
                "-" -> subtract(first, second)
                "*" -> multiply(first, second)
                "/" -> divide(first, second)
                else -> {
                    println("Unknown operator: $operator")
                    continue
                }
            }
            println("Result: $result")
        } catch (e: IllegalArgumentException) {
            println("Error: ${e.message}")
        }
    }

    println("Goodbye!")
}
