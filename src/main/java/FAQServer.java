import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.Map;
public class FAQServer {
private static final int PORT = 5000;
// Stores hardcoded FAQ questions and answers.
private static final Map<String, String> faqs = new LinkedHashMap<>();
static {
faqs.put(
"How can I check construction progress?",
"You can check construction progress through your project dashboard."
);
faqs.put(
"When will the next construction stage begin?",
"The next stage begins after the current stage is completed."
);
faqs.put(
"Can I see the latest site photos?",
"Yes, you can view the latest site photos in the Site Photos section."
);
faqs.put(
"How often is construction progress updated?",
"The supervisor updates construction progress regularly."
);
faqs.put(
"Who should I contact about construction delays?",
"You should contact your assigned supervisor."
);
}

// Starts the FAQ socket server.
public static void startServer() {
try (ServerSocket serverSocket = new ServerSocket(PORT)) {
System.out.println("FAQ Server started on port " + PORT);
System.out.println("Waiting for homeowner connections...");
while (true) {
Socket clientSocket = serverSocket.accept();
System.out.println("Homeowner connected: "
+ clientSocket.getInetAddress());
handleClient(clientSocket);
}
} catch (IOException e) {
System.out.println("FAQ Server Error: " + e.getMessage());
}
}
// Receives homeowner questions and sends matching answers.
private static void handleClient(Socket clientSocket) {
try (
Socket socket = clientSocket;
BufferedReader input = new BufferedReader(
new InputStreamReader(socket.getInputStream())
);
PrintWriter output = new PrintWriter(
socket.getOutputStream(), true
)
) {
String question;
while ((question = input.readLine()) != null) {
if (question.equalsIgnoreCase("exit")) {
break;
}
String answer = findAnswer(question);
output.println(answer);
System.out.println("Question: " + question);
System.out.println("Answer: " + answer);
}
} catch (IOException e) {
System.out.println("Client connection error: " + e.getMessage());
}
System.out.println("Homeowner disconnected.");
}
// Searches for the answer to the received question.
private static String findAnswer(String question) {
for (Map.Entry<String, String> faq : faqs.entrySet()) {
if (faq.getKey().equalsIgnoreCase(question.trim())) {
return faq.getValue();
}
}
return "Sorry, this question is not available in our FAQs.";
}
// Main method to run the FAQ server.
public static void main(String[] args) {
startServer();
}
}