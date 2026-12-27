import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Scanner;

public class HomeownerSupportClient {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 8000;

    private final String host;
    private final int port;

    public HomeownerSupportClient() {
        this("localhost", HomeownerSupportServer.DEFAULT_PORT);
    }

    public HomeownerSupportClient(String host, int port) {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("Server host cannot be empty.");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }
        this.host = host.trim();
        this.port = port;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String askFaq(String question) throws IOException {
        if (question == null || question.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter or select a question.");
        }
        return sendRequest("FAQ:" + question.trim());
    }

    public String requestStatus(int homeownerId) throws IOException {
        if (homeownerId <= 0) {
            throw new IllegalArgumentException("Homeowner ID must be positive.");
        }
        return sendRequest("STATUS:" + homeownerId);
    }

    public String sendRequest(String request) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);

            try (DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                 DataInputStream in = new DataInputStream(socket.getInputStream())) {

                out.writeUTF(request);
                out.flush();

                String reply = in.readUTF();

                out.writeUTF("EXIT");
                out.flush();

                return reply;
            }
        } catch (ConnectException ex) {
            throw new IOException("Connection refused at " + host + ":" + port
                    + ". Make sure HomeownerSupportServer is running.", ex);
        } catch (UnknownHostException ex) {
            throw new IOException("Unknown server host: " + host, ex);
        } catch (SocketTimeoutException ex) {
            throw new IOException("Timed out waiting for response from " + host + ":" + port + ".", ex);
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = HomeownerSupportServer.DEFAULT_PORT;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid port. Using default port " + HomeownerSupportServer.DEFAULT_PORT + ".");
            }
        }

        HomeownerSupportClient client = new HomeownerSupportClient(host, port);
        System.out.println("Homeowner Support Console Client -> " + host + ":" + port);
        System.out.println("Commands: type any FAQ question, 'status <id>', or 'exit'.");

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("\n> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine().trim();
                if (line.equalsIgnoreCase("exit")) {
                    break;
                }
                if (line.isEmpty()) {
                    continue;
                }

                try {
                    String response;
                    if (line.toLowerCase().startsWith("status ")) {
                        int id = Integer.parseInt(line.substring(7).trim());
                        response = client.requestStatus(id);
                    } else {
                        response = client.askFaq(line);
                    }
                    System.out.println("Server:\n" + response);
                } catch (Exception ex) {
                    System.out.println("Error: " + ex.getMessage());
                }
            }
        }
    }
}
