import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class Main {
    private static DataManager dataManager = new DataManager();
    private static Map<String, Integer> sessions = new HashMap<>(); // sessionId -> userId
    private static Map<Integer, String> userSessions = new HashMap<>(); // userId -> sessionId
    
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        // Static file serving
        server.createContext("/", new StaticFileHandler());
        
        // API endpoints
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/logout", new LogoutHandler());
        server.createContext("/api/checkin", new CheckInHandler());
        server.createContext("/api/checkout", new CheckOutHandler());
        server.createContext("/api/breakin", new BreakInHandler());
        server.createContext("/api/breakout", new BreakOutHandler());
        server.createContext("/api/attendance", new AttendanceStatusHandler());
        server.createContext("/api/leave", new LeaveHandler());
        server.createContext("/api/leave-approval", new LeaveApprovalHandler());
        server.createContext("/api/break-request", new BreakRequestHandler());
        server.createContext("/api/break-approval", new BreakApprovalHandler());
        server.createContext("/api/users", new UsersHandler());
        server.createContext("/api/user-management", new UserManagementHandler());
        server.createContext("/api/reports", new ReportsHandler());
        server.createContext("/api/chat", new ChatHandler());
        server.createContext("/api/userinfo", new UserInfoHandler());
        
        server.setExecutor(null);
        server.start();
        System.out.println("HRMS Server started on http://localhost:8080");
        System.out.println("Default credentials:");
        System.out.println("Admin: admin / admin123");
        System.out.println("TL: tl / tl123");
        System.out.println("User: user / user123");
    }
    
    private static String generateSessionId() {
        return UUID.randomUUID().toString();
    }
    
    private static Integer getUserIdFromSession(String sessionId) {
        return sessions.get(sessionId);
    }
    
    private static String getSessionId(HttpExchange exchange) {
        String cookies = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookies != null) {
            for (String cookie : cookies.split(";")) {
                cookie = cookie.trim();
                if (cookie.startsWith("sessionId=")) {
                    return cookie.substring("sessionId=".length());
                }
            }
        }
        return null;
    }
    
    private static void setSessionCookie(HttpExchange exchange, String sessionId) {
        exchange.getResponseHeaders().add("Set-Cookie", "sessionId=" + sessionId + "; Path=/");
    }
    
    private static void sendResponse(HttpExchange exchange, String response, int code) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, response.length());
        OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }
    
    private static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        StringBuilder sb = new StringBuilder();
        int b;
        while ((b = is.read()) != -1) {
            sb.append((char) b);
        }
        return sb.toString();
    }
    
    private static Map<String, String> parseFormData(String body) {
        Map<String, String> params = new HashMap<>();
        if (body != null && !body.isEmpty()) {
            String[] pairs = body.split("&");
            for (String pair : pairs) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) {
                    try {
                        params.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
                    } catch (Exception e) {
                        params.put(kv[0], kv[1]);
                    }
                }
            }
        }
        return params;
    }
    
    // Static file handler
    static class StaticFileHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";
            
            File file = new File("web" + path);
            if (!file.exists() || file.isDirectory()) {
                sendResponse(exchange, "404 Not Found", 404);
                return;
            }
            
            String contentType = "text/html";
            if (path.endsWith(".css")) contentType = "text/css";
            else if (path.endsWith(".js")) contentType = "application/javascript";
            else if (path.endsWith(".json")) contentType = "application/json";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());
            Files.copy(file.toPath(), exchange.getResponseBody());
            exchange.getResponseBody().close();
        }
    }
    
    // Login handler
    static class LoginHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equals("POST")) {
                sendResponse(exchange, "{\"success\":false}", 405);
                return;
            }
            
            String body = readRequestBody(exchange);
            Map<String, String> params = parseFormData(body);
            String username = params.get("username");
            String password = params.get("password");
            
            Map<String, Object> user = dataManager.authenticateUser(username, password);
            if (user != null) {
                String sessionId = generateSessionId();
                int userId = ((Number) user.get("id")).intValue();
                sessions.put(sessionId, userId);
                userSessions.put(userId, sessionId);
                dataManager.updateUserStatus(userId, "online");
                
                setSessionCookie(exchange, sessionId);
                sendResponse(exchange, "{\"success\":true,\"role\":\"" + user.get("role") + "\"}", 200);
            } else {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Invalid credentials\"}", 200);
            }
        }
    }
    
    // Logout handler
    static class LogoutHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            if (sessionId != null) {
                Integer userId = sessions.get(sessionId);
                if (userId != null) {
                    dataManager.updateUserStatus(userId, "offline");
                    sessions.remove(sessionId);
                    userSessions.remove(userId);
                }
            }
            sendResponse(exchange, "{\"success\":true}", 200);
        }
    }
    
    // Check In handler
    static class CheckInHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Not authenticated\"}", 200);
                return;
            }
            
            dataManager.checkIn(userId);
            sendResponse(exchange, "{\"success\":true,\"message\":\"Checked in successfully\"}", 200);
        }
    }
    
    // Check Out handler
    static class CheckOutHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Not authenticated\"}", 200);
                return;
            }
            
            dataManager.checkOut(userId);
            sendResponse(exchange, "{\"success\":true,\"message\":\"Checked out successfully\"}", 200);
        }
    }
    
    // Break In handler
    static class BreakInHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Not authenticated\"}", 200);
                return;
            }
            
            dataManager.breakIn(userId);
            sendResponse(exchange, "{\"success\":true,\"message\":\"Break started\"}", 200);
        }
    }
    
    // Break Out handler
    static class BreakOutHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Not authenticated\"}", 200);
                return;
            }
            
            dataManager.breakOut(userId);
            sendResponse(exchange, "{\"success\":true,\"message\":\"Break ended\"}", 200);
        }
    }
    
    // Attendance Status handler
    static class AttendanceStatusHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            Map<String, Object> att = dataManager.getTodayAttendance(userId);
            if (att != null) {
                String json = "{\"success\":true,\"checkIn\":\"" + (att.get("checkInTime") != null ? att.get("checkInTime") : "") +
                    "\",\"checkOut\":\"" + (att.get("checkOutTime") != null ? att.get("checkOutTime") : "") +
                    "\",\"breakIn\":\"" + (att.get("breakInTime") != null ? att.get("breakInTime") : "") +
                    "\",\"breakOut\":\"" + (att.get("breakOutTime") != null ? att.get("breakOutTime") : "") +
                    "\",\"workHours\":" + att.get("totalWorkHours") +
                    ",\"breakHours\":" + att.get("totalBreakHours") +
                    ",\"status\":\"" + att.get("status") + "\"}";
                sendResponse(exchange, json, 200);
            } else {
                sendResponse(exchange, "{\"success\":true,\"checkIn\":\"\",\"checkOut\":\"\",\"breakIn\":\"\",\"breakOut\":\"\",\"workHours\":0,\"breakHours\":0,\"status\":\"absent\"}", 200);
            }
        }
    }
    
    // Leave handler
    static class LeaveHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                String body = readRequestBody(exchange);
                Map<String, String> params = parseFormData(body);
                
                Map<String, Object> leave = new HashMap<>();
                leave.put("userId", userId);
                leave.put("leaveType", params.get("leaveType"));
                leave.put("startDate", params.get("startDate"));
                leave.put("endDate", params.get("endDate"));
                leave.put("reason", params.get("reason"));
                dataManager.addLeaveRequest(leave);
                sendResponse(exchange, "{\"success\":true,\"message\":\"Leave request submitted\"}", 200);
            } else {
                List<Map<String, Object>> leaves = dataManager.getLeaveRequestsByUser(userId);
                String json = dataManager.toJsonArray(leaves);
                sendResponse(exchange, "{\"success\":true,\"requests\":" + json + "}", 200);
            }
        }
    }
    
    // Leave Approval handler
    static class LeaveApprovalHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            List<Map<String, Object>> users = dataManager.loadUsers();
            Map<String, Object> currentUser = null;
            for (Map<String, Object> u : users) {
                if (((Number) u.get("id")).intValue() == userId) {
                    currentUser = u;
                    break;
                }
            }
            String role = currentUser != null ? (String) currentUser.get("role") : "";
            
            if (!role.equals("tl") && !role.equals("admin")) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Unauthorized\"}", 200);
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                String body = readRequestBody(exchange);
                Map<String, String> params = parseFormData(body);
                int leaveId = Integer.parseInt(params.get("requestId"));
                String action = params.get("action");
                
                if (action.equals("approve")) {
                    dataManager.approveLeave(leaveId, userId);
                } else {
                    dataManager.rejectLeave(leaveId, userId);
                }
                sendResponse(exchange, "{\"success\":true,\"message\":\"Request " + action + "d\"}", 200);
            } else {
                List<Map<String, Object>> leaves = dataManager.getPendingLeaves();
                for (Map<String, Object> leave : leaves) {
                    int uid = ((Number) leave.get("userId")).intValue();
                    for (Map<String, Object> u : users) {
                        if (((Number) u.get("id")).intValue() == uid) {
                            leave.put("userName", u.get("fullName"));
                            break;
                        }
                    }
                }
                String json = dataManager.toJsonArray(leaves);
                sendResponse(exchange, "{\"success\":true,\"requests\":" + json + "}", 200);
            }
        }
    }
    
    // Break Request handler
    static class BreakRequestHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            String body = readRequestBody(exchange);
            Map<String, String> params = parseFormData(body);
            
            Map<String, Object> breakReq = new HashMap<>();
            breakReq.put("userId", userId);
            breakReq.put("requestType", params.get("requestType"));
            breakReq.put("requestTime", new SimpleDateFormat("HH:mm:ss").format(new Date()));
            dataManager.addBreakRequest(breakReq);
            sendResponse(exchange, "{\"success\":true,\"message\":\"Break request submitted\"}", 200);
        }
    }
    
    // Break Approval handler
    static class BreakApprovalHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            List<Map<String, Object>> users = dataManager.loadUsers();
            Map<String, Object> currentUser = null;
            for (Map<String, Object> u : users) {
                if (((Number) u.get("id")).intValue() == userId) {
                    currentUser = u;
                    break;
                }
            }
            String role = currentUser != null ? (String) currentUser.get("role") : "";
            
            if (!role.equals("tl") && !role.equals("admin")) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Unauthorized\"}", 200);
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                String body = readRequestBody(exchange);
                Map<String, String> params = parseFormData(body);
                int breakId = Integer.parseInt(params.get("requestId"));
                String action = params.get("action");
                
                if (action.equals("approve")) {
                    dataManager.approveBreakRequest(breakId, userId);
                    // Execute the break action
                    List<Map<String, Object>> breaks = dataManager.loadBreakRequests();
                    for (Map<String, Object> br : breaks) {
                        if (((Number) br.get("id")).intValue() == breakId) {
                            int uid = ((Number) br.get("userId")).intValue();
                            String type = (String) br.get("requestType");
                            if (type.equals("break_in")) {
                                dataManager.breakIn(uid);
                            } else {
                                dataManager.breakOut(uid);
                            }
                            break;
                        }
                    }
                } else {
                    dataManager.rejectBreakRequest(breakId, userId);
                }
                sendResponse(exchange, "{\"success\":true,\"message\":\"Request " + action + "d\"}", 200);
            } else {
                List<Map<String, Object>> breaks = dataManager.getPendingBreakRequests();
                for (Map<String, Object> br : breaks) {
                    int uid = ((Number) br.get("userId")).intValue();
                    for (Map<String, Object> u : users) {
                        if (((Number) u.get("id")).intValue() == uid) {
                            br.put("userName", u.get("fullName"));
                            break;
                        }
                    }
                }
                String json = dataManager.toJsonArray(breaks);
                sendResponse(exchange, "{\"success\":true,\"requests\":" + json + "}", 200);
            }
        }
    }
    
    // Users handler
    static class UsersHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            List<Map<String, Object>> users = dataManager.loadUsers();
            for (Map<String, Object> user : users) {
                user.remove("password");
            }
            String json = dataManager.toJsonArray(users);
            sendResponse(exchange, "{\"success\":true,\"users\":" + json + "}", 200);
        }
    }
    
    // User Management handler
    static class UserManagementHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            List<Map<String, Object>> users = dataManager.loadUsers();
            Map<String, Object> currentUser = null;
            for (Map<String, Object> u : users) {
                if (((Number) u.get("id")).intValue() == userId) {
                    currentUser = u;
                    break;
                }
            }
            String role = currentUser != null ? (String) currentUser.get("role") : "";
            
            if (!role.equals("admin")) {
                sendResponse(exchange, "{\"success\":false,\"message\":\"Unauthorized\"}", 200);
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                String body = readRequestBody(exchange);
                Map<String, String> params = parseFormData(body);
                String action = params.get("action");
                
                if (action.equals("add")) {
                    Map<String, Object> newUser = new HashMap<>();
                    newUser.put("username", params.get("username"));
                    newUser.put("password", params.get("password"));
                    newUser.put("role", params.get("role"));
                    newUser.put("fullName", params.get("fullName"));
                    newUser.put("email", params.get("email"));
                    boolean success = dataManager.addUser(newUser);
                    sendResponse(exchange, "{\"success\":" + success + ",\"message\":\"" + (success ? "User added" : "Failed") + "\"}", 200);
                } else if (action.equals("delete")) {
                    int uid = Integer.parseInt(params.get("userId"));
                    dataManager.deleteUser(uid);
                    sendResponse(exchange, "{\"success\":true,\"message\":\"User deleted\"}", 200);
                }
            } else {
                for (Map<String, Object> u : users) {
                    u.remove("password");
                }
                String json = dataManager.toJsonArray(users);
                sendResponse(exchange, "{\"success\":true,\"users\":" + json + "}", 200);
            }
        }
    }
    
    // Reports handler
    static class ReportsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            String query = exchange.getRequestURI().getQuery();
            Map<String, String> params = new HashMap<>();
            if (query != null) {
                for (String pair : query.split("&")) {
                    String[] kv = pair.split("=", 2);
                    if (kv.length == 2) {
                        try {
                            params.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
                        } catch (Exception e) {
                            params.put(kv[0], kv[1]);
                        }
                    }
                }
            }
            
            String type = params.get("type");
            if (type == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            if (type.equals("day")) {
                String date = params.get("date");
                List<Map<String, Object>> att = dataManager.getAttendanceByDateRange(userId, date, date);
                if (att.isEmpty()) {
                    sendResponse(exchange, "{\"success\":true,\"date\":\"" + date + "\",\"present\":false,\"workHours\":0,\"breakHours\":0}", 200);
                } else {
                    Map<String, Object> a = att.get(0);
                    String json = "{\"success\":true,\"date\":\"" + date + "\",\"present\":true," +
                        "\"checkIn\":\"" + (a.get("checkInTime") != null ? a.get("checkInTime") : "") + "\"," +
                        "\"checkOut\":\"" + (a.get("checkOutTime") != null ? a.get("checkOutTime") : "") + "\"," +
                        "\"workHours\":" + a.get("totalWorkHours") + ",\"breakHours\":" + a.get("totalBreakHours") + "}";
                    sendResponse(exchange, json, 200);
                }
            } else if (type.equals("month")) {
                String month = params.get("month");
                String startDate = month + "-01";
                String endDate = month + "-31";
                List<Map<String, Object>> att = dataManager.getAttendanceByDateRange(userId, startDate, endDate);
                int present = 0, absent = 0;
                double totalWork = 0, totalBreak = 0;
                for (Map<String, Object> a : att) {
                    if ("present".equals(a.get("status"))) {
                        present++;
                        totalWork += ((Number) a.get("totalWorkHours")).doubleValue();
                        totalBreak += ((Number) a.get("totalBreakHours")).doubleValue();
                    } else {
                        absent++;
                    }
                }
                double avg = present > 0 ? totalWork / present : 0;
                String json = "{\"success\":true,\"month\":\"" + month + "\",\"presentDays\":" + present +
                    ",\"absentDays\":" + absent + ",\"totalWorkHours\":" + totalWork +
                    ",\"totalBreakHours\":" + totalBreak + ",\"avgWorkHours\":" + avg + "}";
                sendResponse(exchange, json, 200);
            } else if (type.equals("overall")) {
                List<Map<String, Object>> att = dataManager.loadAttendance();
                int present = 0, absent = 0;
                double totalWork = 0, totalBreak = 0;
                for (Map<String, Object> a : att) {
                    if (((Number) a.get("userId")).intValue() == userId) {
                        if ("present".equals(a.get("status"))) {
                            present++;
                            totalWork += ((Number) a.get("totalWorkHours")).doubleValue();
                            totalBreak += ((Number) a.get("totalBreakHours")).doubleValue();
                        } else {
                            absent++;
                        }
                    }
                }
                int total = present + absent;
                double percentage = total > 0 ? (present * 100.0 / total) : 0;
                String json = "{\"success\":true,\"presentDays\":" + present + ",\"absentDays\":" + absent +
                    ",\"totalWorkHours\":" + totalWork + ",\"totalBreakHours\":" + totalBreak +
                    ",\"attendancePercentage\":" + percentage + "}";
                sendResponse(exchange, json, 200);
            }
        }
    }
    
    // Chat handler
    static class ChatHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            if (exchange.getRequestMethod().equals("POST")) {
                String body = readRequestBody(exchange);
                Map<String, String> params = parseFormData(body);
                int toUserId = Integer.parseInt(params.get("toUserId"));
                String message = params.get("message");
                dataManager.addMessage(userId, toUserId, message);
                sendResponse(exchange, "{\"success\":true,\"message\":\"Sent\"}", 200);
            } else {
                String query = exchange.getRequestURI().getQuery();
                int toUserId = Integer.parseInt(query.split("=")[1]);
                List<Map<String, Object>> messages = dataManager.getMessages(userId, toUserId);
                String json = dataManager.toJsonArray(messages);
                sendResponse(exchange, "{\"success\":true,\"messages\":" + json + "}", 200);
            }
        }
    }
    
    // User Info handler
    static class UserInfoHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionId(exchange);
            Integer userId = getUserIdFromSession(sessionId);
            if (userId == null) {
                sendResponse(exchange, "{\"success\":false}", 200);
                return;
            }
            
            List<Map<String, Object>> users = dataManager.loadUsers();
            for (Map<String, Object> user : users) {
                if (((Number) user.get("id")).intValue() == userId) {
                    String json = "{\"success\":true,\"userId\":" + userId + ",\"username\":\"" +
                        user.get("username") + "\",\"fullName\":\"" + user.get("fullName") +
                        "\",\"role\":\"" + user.get("role") + "\"}";
                    sendResponse(exchange, json, 200);
                    return;
                }
            }
            sendResponse(exchange, "{\"success\":false}", 200);
        }
    }
}

