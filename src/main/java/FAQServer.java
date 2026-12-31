import java.io.*;
import java.net.*;
import java.util.*;

public class FAQServer {
private static final int PORT = 5000;
private static final Map<String, String> faqs = new HashMap<>();

static {
faqs.put("how do i request additional budget for a project?", "Send the admin a budget request with the project name, amount needed, and reason. Work beyond the approved budget should not start until the admin approves it.");
faqs.put("what should i do if a project is delayed?", "Update the project status and progress, note the reason for the delay, and inform the admin the same day so a revised timeline can be agreed.");
faqs.put("how do i get approval for hiring more workers?", "Share the number of workers, job types, and daily wages with the admin. Add them in Workers Management once approval is received.");
faqs.put("who approves a change in the construction plan?", "Plan changes need admin approval first. Do not start changed work on site until the admin confirms it in writing.");
faqs.put("how do i report a safety issue on site?", "Stop the unsafe work immediately, inform the admin right away, and upload site photos of the issue so it can be reviewed.");
faqs.put("when are supervisor progress reports due?", "Progress reports are due at the end of each week. Update project progress, expenses, and site photos before submitting.");
}

public static void startServer() {
try (ServerSocket serverSocket = new ServerSocket(PORT)) {
System.out.println("FAQ Server started on port " + PORT);
System.out.println("Waiting for supervisor connections...");

while (true) {
try (
Socket socket = serverSocket.accept();
BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
PrintWriter output = new PrintWriter(socket.getOutputStream(), true)
) {
System.out.println("Supervisor connected: " + socket.getInetAddress());

String question;
while ((question = input.readLine()) != null) {
if (question.equalsIgnoreCase("exit")) break;

String answer = faqs.getOrDefault(
question.trim().toLowerCase(),
"Sorry, this question is not available in our FAQs."
);

output.println(answer);
System.out.println("Q: " + question + " -> A: " + answer);
}
System.out.println("Supervisor disconnected.");
}
}
} catch (IOException e) {
System.out.println("FAQ Server Error: " + e.getMessage());
}
}

public static void main(String[] args) {
startServer();
}
}