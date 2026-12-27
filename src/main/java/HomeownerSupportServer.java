import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

public class HomeownerSupportServer {

    public static final int DEFAULT_PORT = 5050;
    private static final int CLIENT_TIMEOUT_MS = 15000;

    private static final Map<String, String> FAQS = new LinkedHashMap<>();

    static {
        FAQS.put(
                "How can I check construction progress?",
                "Open the 'My Projects' tab to see each project's progress %, status, and budget."
        );
        FAQS.put(
                "When will the next construction stage begin?",
                "The next stage begins after the supervisor marks the current stage complete."
        );
        FAQS.put(
                "Can I see the latest site photos?",
                "Yes. Open the 'Site Photos' tab and click Refresh to view the latest uploaded photos."
        );
        FAQS.put(
                "How often is construction progress updated?",
                "Your assigned supervisor updates progress regularly; check 'Progress History' for timestamps."
        );
        FAQS.put(
                "Who should I contact about construction delays?",
                "Contact your assigned supervisor listed in the 'My Projects' tab, or ask a question in 'Ask Supervisor'."
        );
        FAQS.put(
                "How do I ask a question about a specific photo?",
                "Go to the 'Ask Supervisor' tab, pick a construction photo, type your question, and click Submit."
        );
        FAQS.put(
                "How is my remaining budget calculated?",
                "Remaining budget equals Total Budget minus Amount Spent for each project."
        );
    }

    private final int requestedPort;
    private final IntFunction<String> statusProvider;

    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public HomeownerSupportServer() {
        this(DEFAULT_PORT, HomeownerSupportServer::fetchStatusFromDatabase);
    }

    public HomeownerSupportServer(int port) {
        this(port, HomeownerSupportServer::fetchStatusFromDatabase);
    }

    public HomeownerSupportServer(int port, IntFunction<String> statusProvider) {
        this.requestedPort = port;
        this.statusProvider = statusProvider;
    }

    public static String[] getPresetQuestions() {
        return FAQS.keySet().toArray(new String[0]);
    }

    public static String findFaqAnswer(String question) {
        if (question == null || question.trim().isEmpty()) {
            return "Please enter a question.";
        }

        String cleaned = question.trim();
        String lower = cleaned.toLowerCase();

        // 1. Exact match (case-insensitive)
        for (Map.Entry<String, String> entry : FAQS.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(cleaned)) {
                return entry.getValue();
            }
        }

        // 2. Simple keyword matching for custom typed questions
        if (lower.contains("budget") || lower.contains("money") || lower.contains("spent") || lower.contains("cost")) {
            return FAQS.get("How is my remaining budget calculated?");
        }
        if (lower.contains("photo") || lower.contains("image") || lower.contains("picture")) {
            return FAQS.get("Can I see the latest site photos?");
        }
        if (lower.contains("delay") || lower.contains("late") || lower.contains("slow") || lower.contains("contact")) {
            return FAQS.get("Who should I contact about construction delays?");
        }
        if (lower.contains("stage") || lower.contains("phase") || lower.contains("next")) {
            return FAQS.get("When will the next construction stage begin?");
        }
        if (lower.contains("ask") || lower.contains("question") || lower.contains("supervisor")) {
            return FAQS.get("How do I ask a question about a specific photo?");
        }
        if (lower.contains("often") || lower.contains("update") || lower.contains("history")) {
            return FAQS.get("How often is construction progress updated?");
        }
        if (lower.contains("progress") || lower.contains("status") || lower.contains("percent")) {
            return FAQS.get("How can I check construction progress?");
        }

        return "No instant FAQ match found. Please submit a custom question in the 'Ask Supervisor' tab.";
    }

    public String handleCommand(String rawCommand) {
        if (rawCommand == null || rawCommand.isBlank()) {
            return "ERROR: Empty request.";
        }

        String command = rawCommand.trim();

        if (command.equalsIgnoreCase("EXIT")) {
            return "Goodbye!";
        }

        if (command.regionMatches(true, 0, "FAQ:", 0, 4)) {
            String question = command.substring(4).trim();
            return findFaqAnswer(question);
        }

        if (command.regionMatches(true, 0, "STATUS:", 0, 7)) {
            String idText = command.substring(7).trim();
            try {
                int homeownerId = Integer.parseInt(idText);
                if (homeownerId <= 0) {
                    return "ERROR: Homeowner ID must be positive.";
                }
                return statusProvider.apply(homeownerId);
            } catch (NumberFormatException ex) {
                return "ERROR: Invalid homeowner ID.";
            }
        }

        return "ERROR: Unknown command. Use FAQ:<question>, STATUS:<homeownerId>, or EXIT.";
    }

    public void start() throws IOException {
        try {
            serverSocket = new ServerSocket(requestedPort);
        } catch (BindException ex) {
            throw new BindException("Port " + requestedPort + " is already in use.");
        }

        running = true;
        System.out.println("Homeowner Support Server started on port " + serverSocket.getLocalPort());
        System.out.println("Waiting for homeowner client connections...");

        try {
            while (running) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());
                new Thread(new ClientHandler(clientSocket), "homeowner-client-" + clientSocket.getPort()).start();
            }
        } catch (SocketException ex) {
            if (running) {
                throw ex;
            }
        } finally {
            stop();
        }
    }

    public void startInBackground() throws IOException {
        try {
            serverSocket = new ServerSocket(requestedPort);
        } catch (BindException ex) {
            throw new BindException("Port " + requestedPort + " is already in use.");
        }

        running = true;

        Thread acceptThread = new Thread(() -> {
            try {
                while (running) {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(new ClientHandler(clientSocket), "homeowner-client-" + clientSocket.getPort()).start();
                }
            } catch (IOException ex) {
                if (running) {
                    System.out.println("Server accept error: " + ex.getMessage());
                }
            }
        }, "homeowner-support-server");

        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // Closing during shutdown
            }
        }
    }

    public int getLocalPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : requestedPort;
    }

    public boolean isRunning() {
        return running && serverSocket != null && !serverSocket.isClosed();
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (Socket client = this.socket;
                 DataInputStream in = new DataInputStream(client.getInputStream());
                 DataOutputStream out = new DataOutputStream(client.getOutputStream())) {

                client.setSoTimeout(CLIENT_TIMEOUT_MS);

                while (true) {
                    String request;
                    try {
                        request = in.readUTF();
                    } catch (EOFException ex) {
                        break;
                    }

                    String response = handleCommand(request);
                    out.writeUTF(response);
                    out.flush();

                    System.out.println("[" + client.getRemoteSocketAddress() + "] "
                            + request + " -> " + response.replace('\n', ' '));

                    if (request.trim().equalsIgnoreCase("EXIT")) {
                        break;
                    }
                }
            } catch (IOException ex) {
                System.out.println("Client session ended: " + ex.getMessage());
            }
        }
    }

    private static String fetchStatusFromDatabase(int homeownerId) {
        HomeownerDAO dao = new HomeownerDAO();
        try {
            List<HomeownerDAO.ProjectSummary> projects = dao.getProjectsForHomeowner(homeownerId);
            if (projects.isEmpty()) {
                return "You currently have no assigned construction projects.";
            }

            int totalProgress = 0;
            StringBuilder summary = new StringBuilder();
            summary.append("Projects found: ").append(projects.size()).append("\n");

            for (HomeownerDAO.ProjectSummary p : projects) {
                totalProgress += p.getProgressPercent();
                summary.append("- ")
                        .append(p.getProjectName())
                        .append(": ")
                        .append(p.getProgressPercent())
                        .append("% (")
                        .append(p.getStatus())
                        .append(")\n");
            }

            int avgProgress = totalProgress / projects.size();
            summary.append("Average progress: ").append(avgProgress).append("%");
            return summary.toString();
        } catch (SQLException ex) {
            return "ERROR: Could not fetch live project status from database: " + ex.getMessage();
        }
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid port number. Using default port " + DEFAULT_PORT + ".");
            }
        }

        HomeownerSupportServer server = new HomeownerSupportServer(port);
        try {
            server.start();
        } catch (IOException ex) {
            System.out.println("Server failed to start: " + ex.getMessage());
        }
    }
}
