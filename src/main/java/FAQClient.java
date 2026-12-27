import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;
public class FAQClient {
public static void main(String[] args) {
try (
Socket socket = new Socket("localhost", 5000);
BufferedReader input = new BufferedReader(
new InputStreamReader(socket.getInputStream())
);
PrintWriter output = new PrintWriter(
socket.getOutputStream(), true
);
Scanner scanner = new Scanner(System.in)
) {
System.out.println("Connected to FAQ Server!");
while (true) {
System.out.println("\nEnter your FAQ question:");
System.out.println("Type exit to disconnect.");
String question = scanner.nextLine();
output.println(question);
if (question.equalsIgnoreCase("exit")) {
break;
}
String answer = input.readLine();
System.out.println("\nServer Answer: " + answer);
}
} catch (IOException e) {
System.out.println("Connection Error: " + e.getMessage());
}
}
}