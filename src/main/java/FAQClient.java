import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

/**
* Socket client for the FAQ server.
* The dashboard FAQ page and the console demo below
* both use askQuestion() to talk to FAQServer.
*/
public class FAQClient {
private static final String HOST = "localhost";
private static final int PORT = 5000;
public static String askQuestion(String question) throws IOException {
try (
Socket socket = new Socket(HOST, PORT);
PrintWriter output = new PrintWriter(
socket.getOutputStream(), true);
BufferedReader input = new BufferedReader(
new InputStreamReader(
socket.getInputStream()))
) {
output.println(question);
String answer = input.readLine();
return answer != null
? answer : "No answer received.";
}
}

public static void main(String[] args) {
Scanner scanner = new Scanner(System.in);

System.out.println("Connected to FAQ Server!");

while (true) {
System.out.println("\nEnter your FAQ question:");
System.out.println("Type exit to disconnect.");
String question = scanner.nextLine();

if (question.equalsIgnoreCase("exit")) {
break;
}

try {
System.out.println("\nServer Answer: "
+ askQuestion(question));
} catch (IOException e) {
System.out.println(
"Connection Error: " + e.getMessage());
break;
}
}
}
}
