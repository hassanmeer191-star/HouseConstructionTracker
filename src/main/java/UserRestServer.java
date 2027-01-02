import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

// REST API for admin account management.
//
// Admin Dashboard calls this API for account work:
//   GET    /users       list all accounts
//   POST   /users       create a new account
//   PUT    /users/{id}  activate or deactivate an account
//   DELETE /users/{id}  delete an account
//
// GET answer line:  id|name|email|role|status
// POST body:        name|email|password|role
// PUT body:         true   or   false
public class UserRestServer {
    private static boolean started = false;
    // Start API once in background thread.
    public static void startInBackground() {
        if (started) {
            return;
        }
        started = true;

        Thread thread = new Thread(() -> {
            try {
                startServer();
            } catch (Exception ex) {
                System.out.println("Users API could not start: "+ ex.getMessage());
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    // Run this main alone to test only the API.
    public static void main(String[] args) throws Exception {
        startServer();
        System.out.println("Users REST API running at "+ "http://localhost:8080/users");
    }

    private static void startServer() throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0);
        server.createContext("/users", new UsersHandler());
        server.setExecutor(null);
        server.start();
    }

    // Receives every /users request.
    static class UsersHandler implements HttpHandler {

        private final AdminDAO dao = new AdminDAO();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            try {
                if (method.equals("GET")) {
                    getUsers(exchange);
                } else if (method.equals("POST")) {
                    createUser(exchange);
                } else if (method.equals("PUT")) {
                    updateUser(exchange, path);
                } else if (method.equals("DELETE")) {
                    deleteUser(exchange, path);
                } else {
                    sendText(exchange, 404, "Not found");
                }
            } catch (Exception ex) {
                sendText(exchange, 500, ex.getMessage());
            }
        }

        // GET /users
        // Called when Manage Users menu opens.
        private void getUsers(HttpExchange exchange) throws Exception {
            ArrayList<String[]> users = dao.getAllUsers();
            StringBuilder answer = new StringBuilder();

            for (String[] user : users) {
                answer.append(user[0]).append("|")
                        .append(user[1]).append("|")
                        .append(user[2]).append("|")
                        .append(user[3]).append("|")
                        .append(user[4]).append("\n");
            }
            sendText(exchange, 200, answer.toString());
        }

        // POST /users
        // Called when admin clicks Create User.
        // Body: name|email|password|role
        private void createUser(HttpExchange exchange)
                throws Exception {

            String body = readBody(exchange);
            String[] parts = body.split("\\|", -1);

            if (parts.length != 4) {
                sendText(exchange, 400, "Missing fields");
                return;
            }

            // Same old method, password is hashed automatically.
            new UserAccountDAO().createUser(
                    parts[0], parts[1], parts[2], parts[3]);

            sendText(exchange, 201, "Account created");
        }

        // PUT /users/{id}
        // Called for Activate / Deactivate.
        // Body: true or false
        private void updateUser(HttpExchange exchange, String path)
                throws Exception {

            int userId = getId(path);
            boolean active = readBody(exchange).trim().equals("true");
            dao.setUserActive(userId, active);
            sendText(exchange, 200, "Account updated");
        }

        // DELETE /users/{id}
        // Called when admin clicks Delete Account.
        private void deleteUser(HttpExchange exchange, String path)
                throws Exception {

            dao.deleteUser(getId(path));
            sendText(exchange, 200, "Account deleted");
        }

        // Take id from /users/5
        private int getId(String path) {
            return Integer.parseInt(
                    path.substring("/users/".length()));
        }

        private String readBody(HttpExchange exchange)
                throws IOException {
            return new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);
        }

        private void sendText(HttpExchange exchange, int status,
                String text) throws IOException {

            if (text == null) {
                text = "";
            }
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, data.length);
            OutputStream output = exchange.getResponseBody();
            output.write(data);
            output.close();
        }
    }
}
